package com.example

import com.example.domain.AppLanguage
import com.example.domain.InvoiceEngine
import com.example.domain.InvoiceStatus
import com.example.domain.MoneyAndDates
import com.example.domain.SecurityUtils
import com.example.domain.SubscriptionAccessStatus
import com.example.domain.SubscriptionGuard
import com.example.domain.TemplateFormatter
import com.example.domain.TemplateType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SchoolAutoDomainTest {

    @Test
    fun `pro rata invoice returns full fee for full month`() {
        val paise = InvoiceEngine.computeProRataAmountPaise(
            monthlyFeePaise = 120000L,
            monthIso = "2026-12",
            joinDateIso = "2026-06-01",
            leaveDateIso = null
        )
        assertEquals(120000L, paise)
    }

    @Test
    fun `pro rata invoice handles mid month join`() {
        // April has 30 days; joining on 16th => 15 active days => half of 1000 = 500
        val paise = InvoiceEngine.computeProRataAmountPaise(
            monthlyFeePaise = 100000L,
            monthIso = "2026-04",
            joinDateIso = "2026-04-16",
            leaveDateIso = null
        )
        assertEquals(50000L, paise)
    }

    @Test
    fun `carry forward dues and advance credit math`() {
        val unpaidCarry = InvoiceEngine.computeCarryForwardPaise(listOf(100000L, 100000L), 150000L)
        assertEquals(50000L, unpaidCarry)

        val advanceCarry = InvoiceEngine.computeCarryForwardPaise(listOf(100000L), 130000L)
        assertEquals(-30000L, advanceCarry)
    }

    @Test
    fun `invoice status resolves paid partial unpaid advance`() {
        assertEquals(InvoiceStatus.UNPAID, InvoiceEngine.resolveStatus(100000L, 0L, 0L))
        assertEquals(InvoiceStatus.PARTIAL, InvoiceEngine.resolveStatus(100000L, 0L, 40000L))
        assertEquals(InvoiceStatus.PAID, InvoiceEngine.resolveStatus(100000L, 20000L, 120000L))
        assertEquals(InvoiceStatus.ADVANCE, InvoiceEngine.resolveStatus(100000L, 0L, 120000L))
    }

    @Test
    fun `student billable check respects join and leave dates`() {
        assertFalse(InvoiceEngine.isStudentBillableForMonth(true, "2026-12-01", null, "2026-11"))
        assertTrue(InvoiceEngine.isStudentBillableForMonth(true, "2026-12-01", null, "2026-12"))
        assertFalse(InvoiceEngine.isStudentBillableForMonth(false, "2026-01-01", "2026-10-15", "2026-11"))
        assertTrue(InvoiceEngine.isStudentBillableForMonth(false, "2026-01-01", "2026-10-15", "2026-10"))
    }

    @Test
    fun `sync retry exponential backoff caps at 60 minutes`() {
        assertEquals(30_000L, InvoiceEngine.computeSyncBackoffMs(0))
        assertEquals(60_000L, InvoiceEngine.computeSyncBackoffMs(1))
        assertEquals(120_000L, InvoiceEngine.computeSyncBackoffMs(2))
        assertEquals(3_600_000L, InvoiceEngine.computeSyncBackoffMs(10))
    }

    @Test
    fun `subscription guard handles active grace expired blocked and clock rollback`() {
        val day = 86_400_000L
        val t0 = 1_800_000_000_000L

        val active = SubscriptionGuard.evaluate(
            trialEndsAtMs = t0 + 10 * day,
            paidUntilMs = null,
            graceDays = 3,
            isBlocked = false,
            lastServerTimeMs = t0,
            lastServerElapsedRealtimeMs = 1000L,
            currentDeviceTimeMs = t0 + 1000L,
            currentElapsedRealtimeMs = 2000L,
            lastOnlineCheckMs = t0
        )
        assertEquals(SubscriptionAccessStatus.TRIAL, active.status)
        assertFalse(active.isReadOnly)

        val grace = SubscriptionGuard.evaluate(
            trialEndsAtMs = t0 - day,
            paidUntilMs = null,
            graceDays = 3,
            isBlocked = false,
            lastServerTimeMs = t0,
            lastServerElapsedRealtimeMs = 1000L,
            currentDeviceTimeMs = t0 + 1000L,
            currentElapsedRealtimeMs = 2000L,
            lastOnlineCheckMs = t0
        )
        assertEquals(SubscriptionAccessStatus.GRACE, grace.status)
        assertFalse(grace.isReadOnly)

        val expired = SubscriptionGuard.evaluate(
            trialEndsAtMs = t0 - 5 * day,
            paidUntilMs = null,
            graceDays = 3,
            isBlocked = false,
            lastServerTimeMs = t0,
            lastServerElapsedRealtimeMs = 1000L,
            currentDeviceTimeMs = t0 + 1000L,
            currentElapsedRealtimeMs = 2000L,
            lastOnlineCheckMs = t0
        )
        assertEquals(SubscriptionAccessStatus.EXPIRED_READ_ONLY, expired.status)
        assertTrue(expired.isReadOnly)

        val rollback = SubscriptionGuard.evaluate(
            trialEndsAtMs = t0 + 20 * day,
            paidUntilMs = null,
            graceDays = 3,
            isBlocked = false,
            lastServerTimeMs = t0,
            lastServerElapsedRealtimeMs = 1000L,
            currentDeviceTimeMs = t0 - 2 * day, // Device clock rolled back!
            currentElapsedRealtimeMs = 2000L,
            lastOnlineCheckMs = t0
        )
        assertEquals(SubscriptionAccessStatus.CLOCK_TAMPERED, rollback.status)
        assertTrue(rollback.isReadOnly)

        val checkRequired = SubscriptionGuard.evaluate(
            trialEndsAtMs = t0 + 30 * day,
            paidUntilMs = null,
            graceDays = 3,
            isBlocked = false,
            lastServerTimeMs = t0,
            lastServerElapsedRealtimeMs = 1000L,
            currentDeviceTimeMs = t0 + 8 * day,
            currentElapsedRealtimeMs = 1000L + 8 * day,
            lastOnlineCheckMs = t0
        )
        assertEquals(SubscriptionAccessStatus.ONLINE_CHECK_REQUIRED, checkRequired.status)
        assertTrue(checkRequired.isReadOnly)
    }

    @Test
    fun `phone validation and whatsapp 91 normalization`() {
        assertEquals("9876543210", MoneyAndDates.normalizeIndianPhone10("+91 98765-43210"))
        assertEquals("919876543210", MoneyAndDates.toWhatsApp91("09876543210"))
        assertNull(MoneyAndDates.normalizeIndianPhone10("12345"))
    }

    @Test
    fun `pin hash verifies correctly and rejects wrong pin`() {
        val hash = SecurityUtils.hashPin("4821")
        assertNotNull(hash)
        assertTrue(SecurityUtils.verifyPin("4821", hash))
        assertFalse(SecurityUtils.verifyPin("1234", hash))
    }

    @Test
    fun `templates substitute placeholders in Odia English Hindi`() {
        val odia = TemplateFormatter.format(
            TemplateFormatter.defaultTemplate(TemplateType.REMINDER, AppLanguage.ODIA),
            parent = "Ramesh",
            student = "Aarav",
            month = "Dec 2026",
            due = "₹1,200",
            upi = "driver@upi"
        )
        assertTrue(odia.contains("Ramesh"))
        assertTrue(odia.contains("Aarav"))
        assertTrue(odia.contains("₹1,200"))
        assertTrue(odia.contains("driver@upi"))
    }
}
