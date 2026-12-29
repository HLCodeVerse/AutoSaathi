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
        assertEquals(LocalDate.of(2026, 12, 15), decCycle.dueDate)
        assertEquals(15, decCycle.dueDay)
        assertEquals("15 Dec – 14 Jan", decCycle.label)

        // Join day 31 uses each month's actual length (clamped to Feb 28 in non-leap year 2027)
        val janLateJoin = InvoiceEngine.computeBillingCycle(
            monthIso = "2027-01",
            joinDateIso = "2026-01-31",
            mode = BillingCycleMode.REGISTRATION_DATE
        )
        assertEquals(LocalDate.of(2027, 1, 31), janLateJoin.startDate)
        assertEquals(LocalDate.of(2027, 2, 27), janLateJoin.endDate)
        assertEquals(LocalDate.of(2027, 1, 31), janLateJoin.dueDate)
        assertEquals(31, janLateJoin.dueDay)

        val febLateJoin = InvoiceEngine.computeBillingCycle(
            monthIso = "2027-02",
            joinDateIso = "2026-01-31",
            mode = BillingCycleMode.REGISTRATION_DATE
        )
        assertEquals(LocalDate.of(2027, 2, 28), febLateJoin.startDate)
        assertEquals(LocalDate.of(2027, 3, 30), febLateJoin.endDate)
        assertEquals(LocalDate.of(2027, 2, 28), febLateJoin.dueDate)
        assertEquals(28, febLateJoin.dueDay)
    }

    @Test
    fun dueAmountForRegistrationDateBillsFullCycleForStartedPeriods() {
        val full = InvoiceEngine.computeDueAmountForModePaise(
            monthlyFeePaise = 100_000L,
            monthIso = "2026-12",
            joinDateIso = "2026-12-15",
            leaveDateIso = null,
            mode = BillingCycleMode.REGISTRATION_DATE
        )
        assertEquals(100_000L, full)

        // Leaving during a started cycle still bills the full cycle (no per-day proration)
        val leftMidCycle = InvoiceEngine.computeDueAmountForModePaise(
            monthlyFeePaise = 93_000L,
            monthIso = "2026-12",
            joinDateIso = "2026-12-15",
            leaveDateIso = "2026-12-24",
            mode = BillingCycleMode.REGISTRATION_DATE
        )
        assertEquals(93_000L, leftMidCycle)

        // Leaving before the cycle starts produces 0 (no future invoices)
        val leftBeforeCycle = InvoiceEngine.computeDueAmountForModePaise(
            monthlyFeePaise = 93_000L,
            monthIso = "2027-01",
            joinDateIso = "2026-12-15",
            leaveDateIso = "2026-12-24",
            mode = BillingCycleMode.REGISTRATION_DATE
        )
        assertEquals(0L, leftBeforeCycle)
    }

    @Test
    fun calendarMonthAlwaysBillsFullFeeForStartedMonth() {
        // Student joining on Dec 26 with ₹500/month must be billed ₹500 (50000 paise)
        val decJoin = InvoiceEngine.computeDueAmountForModePaise(
            monthlyFeePaise = 50_000L,
            monthIso = "2026-12",
            joinDateIso = "2026-12-26",
            leaveDateIso = null,
            mode = BillingCycleMode.CALENDAR_MONTH
        )
        assertEquals(50_000L, decJoin)

        // Leaving during December still bills full monthly fee (no proration)
        val decLeaveMidMonth = InvoiceEngine.computeDueAmountForModePaise(
            monthlyFeePaise = 93_000L,
            monthIso = "2026-12",
            joinDateIso = "2026-12-01",
            leaveDateIso = "2026-12-10",
            mode = BillingCycleMode.CALENDAR_MONTH
        )
        assertEquals(93_000L, decLeaveMidMonth)

        // Leaving before January produces 0
        val janAfterLeave = InvoiceEngine.computeDueAmountForModePaise(
            monthlyFeePaise = 93_000L,
            monthIso = "2027-01",
            joinDateIso = "2026-12-01",
            leaveDateIso = "2026-12-10",
            mode = BillingCycleMode.CALENDAR_MONTH
        )
        assertEquals(0L, janAfterLeave)
    }

    @Test
    fun overdueCheckUsesDueDateAndPositiveBalance() {
        val today = LocalDate.of(2026, 12, 10)
        assertTrue(InvoiceEngine.isInvoiceOverdue(totalDuePaise = 50_000L, dueDateIso = "2026-12-05", today = today))
        assertFalse(InvoiceEngine.isInvoiceOverdue(totalDuePaise = 50_000L, dueDateIso = "2026-12-10", today = today))
        assertFalse(InvoiceEngine.isInvoiceOverdue(totalDuePaise = 50_000L, dueDateIso = "2026-12-15", today = today))
        assertFalse(InvoiceEngine.isInvoiceOverdue(totalDuePaise = 0L, dueDateIso = "2026-12-05", today = today))
        assertFalse(InvoiceEngine.isInvoiceOverdue(totalDuePaise = 50_000L, dueDateIso = null, today = today))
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

    @Test
    fun subscriptionBillingComputesGstAndMonthlyEquivalentAccurately() {
        val noGst = com.example.domain.SubscriptionBilling.calculateBreakdown(
            basePricePaise = 19900L,
            gstPercent = 0.0,
            durationDays = 30,
            referralBonusDays = 0
        )
        assertEquals(19900L, noGst.basePaise)
        assertEquals(0L, noGst.gstPaise)
        assertEquals(19900L, noGst.totalPaise)
        assertFalse(noGst.hasGst)

        val gst18 = com.example.domain.SubscriptionBilling.calculateBreakdown(
            basePricePaise = 10000L,
            gstPercent = 18.0,
            durationDays = 30,
            referralBonusDays = 7
        )
        assertEquals(1800L, gst18.gstPaise)
        assertEquals(11800L, gst18.totalPaise)
        assertEquals("18%", gst18.gstLabel)
        assertEquals(7, gst18.referralBonusDays)
        assertTrue(gst18.hasGst)

        val gstHalf = com.example.domain.SubscriptionBilling.calculateBreakdown(
            basePricePaise = 9900L,
            gstPercent = 12.5,
            durationDays = 90
        )
        assertEquals(1238L, gstHalf.gstPaise)
        assertEquals(11138L, gstHalf.totalPaise)
        assertEquals("12.5%", gstHalf.gstLabel)
        assertEquals(3712L, gstHalf.monthlyEquivalentPaise)

        // Clamps invalid out-of-range GST values safely
        val clamped = com.example.domain.SubscriptionBilling.calculateBreakdown(
            basePricePaise = 5000L,
            gstPercent = -5.0,
            durationDays = 0
        )
        assertEquals(0L, clamped.gstPaise)
        assertEquals(5000L, clamped.totalPaise)
        assertEquals(1, clamped.durationDays)
    }

    @Test
    fun gatewayErrorSanitizerExtractsMessageAndHidesGatewayBranding() {
        val rawJson = """{"error":{"code":"BAD_REQUEST_ERROR","description":"Payment cancelled by user on Razorpay checkout"}}"""
        val sanitized = com.example.data.remote.ReferralWalletService.sanitizeGatewayErrorText(rawJson)
        assertFalse(sanitized.contains("razorpay", ignoreCase = true))
        assertTrue(sanitized.contains("cancelled by user", ignoreCase = true))

        val mappedConfigErr = com.example.data.remote.ReferralWalletService.mapEdgePayError(
            rawCode = "RAZORPAY_NOT_CONFIGURED",
            rawMessage = "Razorpay keys missing"
        )
        assertFalse(mappedConfigErr.contains("razorpay", ignoreCase = true))
        assertTrue(mappedConfigErr.contains("Online payments", ignoreCase = true))
    }
}
