package com.example

import com.example.data.local.SubscriptionPlanConfig
import com.example.domain.BillingCycleMode
import com.example.domain.InvoiceEngine
import com.example.domain.PlanFeatureGate
import com.example.domain.SubscriptionAccessStatus
import com.example.domain.SubscriptionEvaluation
import com.example.domain.SubscriptionGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BillingAndPlanGateTest {

    @Test
    fun calendarMonthCycleUsesFirstAndLastDay() {
        val cycle = InvoiceEngine.computeBillingCycle(
            monthIso = "2026-12",
            joinDateIso = "2026-12-15",
            mode = BillingCycleMode.CALENDAR_MONTH,
            fallbackDueDay = 5
        )
        assertEquals(BillingCycleMode.CALENDAR_MONTH, cycle.mode)
        assertEquals(LocalDate.of(2026, 12, 1), cycle.startDate)
        assertEquals(LocalDate.of(2026, 12, 31), cycle.endDate)
        assertEquals(5, cycle.dueDay)
        assertEquals("01 Dec – 31 Dec", cycle.label)
    }

    @Test
    fun registrationDateCycleFollowsJoinAnniversaryAndHandlesFebruary() {
        val decCycle = InvoiceEngine.computeBillingCycle(
            monthIso = "2026-12",
            joinDateIso = "2026-12-15",
            mode = BillingCycleMode.REGISTRATION_DATE
        )
        assertEquals(LocalDate.of(2026, 12, 15), decCycle.startDate)
        assertEquals(LocalDate.of(2027, 1, 14), decCycle.endDate)
        assertEquals(15, decCycle.dueDay)
        assertEquals("15 Dec – 14 Jan", decCycle.label)

        // Anchor clamped safely to 28 so Feb rollover never overflows
        val janLateJoin = InvoiceEngine.computeBillingCycle(
            monthIso = "2027-01",
            joinDateIso = "2026-01-31",
            mode = BillingCycleMode.REGISTRATION_DATE
        )
        assertEquals(LocalDate.of(2027, 1, 28), janLateJoin.startDate)
        assertEquals(LocalDate.of(2027, 2, 27), janLateJoin.endDate)
        assertEquals(28, janLateJoin.dueDay)
    }

    @Test
    fun dueAmountForRegistrationDateBillsFullCycleUnlessLeftMidCycle() {
        val full = InvoiceEngine.computeDueAmountForModePaise(
            monthlyFeePaise = 100_000L,
            monthIso = "2026-12",
            joinDateIso = "2026-12-15",
            leaveDateIso = null,
            mode = BillingCycleMode.REGISTRATION_DATE
        )
        assertEquals(100_000L, full)

        // Active for first 10 days of a 31-day cycle (15 Dec -> 24 Dec)
        val leftEarly = InvoiceEngine.computeDueAmountForModePaise(
            monthlyFeePaise = 93_000L,
            monthIso = "2026-12",
            joinDateIso = "2026-12-15",
            leaveDateIso = "2026-12-24",
            mode = BillingCycleMode.REGISTRATION_DATE
        )
        assertEquals(30_000L, leftEarly)
    }

    @Test
    fun planFeatureGateGrantsFullAccessOnActiveTrial() {
        val trial = SubscriptionEvaluation(
            status = SubscriptionAccessStatus.TRIAL,
            isReadOnly = false,
            daysRemaining = 3,
            expiryEpochMs = null,
            isTrial = true,
            expiresSoon = true
        )
        val ent = PlanFeatureGate.resolve(trial, "basic", SubscriptionPlanConfig.defaults())
        assertTrue(ent.isTrialFullAccess)
        assertTrue(ent.allowAi)
        assertTrue(ent.allowRouteMap)
        assertTrue(ent.allowBackup)
        assertTrue(ent.canAddStudent(100))
    }

    @Test
    fun planFeatureGateRestrictsBasicAndUnlocksPremium() {
        val activePaid = SubscriptionEvaluation(
            status = SubscriptionAccessStatus.ACTIVE,
            isReadOnly = false,
            daysRemaining = 25,
            expiryEpochMs = null,
            isTrial = false,
            expiresSoon = false
        )
        val plans = SubscriptionPlanConfig.defaults()

        val basic = PlanFeatureGate.resolve(activePaid, "basic", plans)
        assertFalse(basic.isTrialFullAccess)
        assertEquals("basic", basic.planCode)
        assertFalse(basic.allowAi)
        assertFalse(basic.allowRouteMap)
        assertFalse(basic.allowBackup)
        assertTrue(basic.canAddStudent(24))
        assertFalse(basic.canAddStudent(25))

        val premium = PlanFeatureGate.resolve(activePaid, "premium", plans)
        assertEquals("premium", premium.planCode)
        assertTrue(premium.allowAi)
        assertTrue(premium.allowRouteMap)
        assertTrue(premium.allowBackup)
        assertTrue(premium.canAddStudent(500))

        // Unknown plan falls back safely to Premium defaults
        val unknown = PlanFeatureGate.resolve(activePaid, "nonexistent_plan", plans)
        assertEquals("premium", unknown.planCode)
    }

    @Test
    fun approvedMembershipNeverShowsTrialEvenWhenTrialEndsAfterPaidUntil() {
        val nowMs = 1_760_000_000_000L
        val dayMs = 86_400_000L

        // Case 1: paid_until is populated but shorter than trial_ends_at
        val evalPaid = SubscriptionGuard.evaluate(
            trialEndsAtMs = nowMs + 14 * dayMs,
            paidUntilMs = nowMs + 7 * dayMs,
            lastServerTimeMs = nowMs,
            lastServerElapsedRealtimeMs = 1000L,
            currentDeviceTimeMs = nowMs,
            currentElapsedRealtimeMs = 1000L,
            lastOnlineCheckMs = nowMs,
            hasApprovedPayment = false
        )
        assertEquals(SubscriptionAccessStatus.ACTIVE, evalPaid.status)
        assertFalse(evalPaid.isTrial)

        // Case 2: approved payment exists even if paid_until has not propagated yet
        val evalApproved = SubscriptionGuard.evaluate(
            trialEndsAtMs = nowMs + 10 * dayMs,
            paidUntilMs = null,
            lastServerTimeMs = nowMs,
            lastServerElapsedRealtimeMs = 1000L,
            currentDeviceTimeMs = nowMs,
            currentElapsedRealtimeMs = 1000L,
            lastOnlineCheckMs = nowMs,
            hasApprovedPayment = true
        )
        assertEquals(SubscriptionAccessStatus.ACTIVE, evalApproved.status)
        assertFalse(evalApproved.isTrial)
    }
}
