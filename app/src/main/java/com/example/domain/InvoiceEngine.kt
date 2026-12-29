package com.example.domain

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.roundToLong

data class BillingCycleInfo(
    val mode: BillingCycleMode,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val dueDate: LocalDate,
    val dueDay: Int,
    val label: String
)

object InvoiceEngine {
    private val monthFmt = DateTimeFormatter.ofPattern("yyyy-MM")
    private val shortDateFmt = DateTimeFormatter.ofPattern("dd MMM")

    /**
     * Resolves the exact billing window for a student and target month:
     * - [BillingCycleMode.CALENDAR_MONTH]: 1st to month-end (28/29/30/31); due on `due_day` clamped to month length.
     * - [BillingCycleMode.REGISTRATION_DATE]: anchor day from [joinDateIso] (for 29–31, uses the month's last day when shorter)
     *   through the day before next month's anchor; due on `period_start`.
     */
    fun computeBillingCycle(
        monthIso: String,
        joinDateIso: String,
        mode: BillingCycleMode,
        fallbackDueDay: Int = 5
    ): BillingCycleInfo {
        val ym = runCatching { YearMonth.parse(monthIso, monthFmt) }.getOrNull() ?: YearMonth.now()
        val monthStart = ym.atDay(1)
        val monthEnd = ym.atEndOfMonth()

        if (mode == BillingCycleMode.CALENDAR_MONTH) {
            val dueDay = fallbackDueDay.coerceIn(1, ym.lengthOfMonth())
            val dueDate = ym.atDay(dueDay)
            return BillingCycleInfo(
                mode = mode,
                startDate = monthStart,
                endDate = monthEnd,
                dueDate = dueDate,
                dueDay = dueDay,
                label = "${monthStart.format(shortDateFmt)} – ${monthEnd.format(shortDateFmt)}"
            )
        }

        val joinDate = runCatching { LocalDate.parse(joinDateIso) }.getOrNull() ?: monthStart
        val anchorDay = joinDate.dayOfMonth.coerceIn(1, 31)
        val start = ym.atDay(anchorDay.coerceAtMost(ym.lengthOfMonth()))
        val nextYm = ym.plusMonths(1)
        val nextAnchor = nextYm.atDay(anchorDay.coerceAtMost(nextYm.lengthOfMonth()))
        val end = nextAnchor.minusDays(1)
        return BillingCycleInfo(
            mode = mode,
            startDate = start,
            endDate = end,
            dueDate = start,
            dueDay = start.dayOfMonth,
            label = "${start.format(shortDateFmt)} – ${end.format(shortDateFmt)}"
        )
    }

    /**
     * Strict full-period billing rules (no per-day calculation; attendance never affects fee):
     * - Calendar or Registration date cycle bills the full [monthlyFeePaise] for every started period.
     * - Student leaving during a started cycle still owes that cycle in full; no later invoices are generated.
     */
    fun computeDueAmountForModePaise(
        monthlyFeePaise: Long,
        monthIso: String,
        joinDateIso: String,
        leaveDateIso: String?,
        mode: BillingCycleMode
    ): Long {
        if (monthlyFeePaise <= 0L) return 0L
        val leaveDate = leaveDateIso?.takeIf { it.isNotBlank() }?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        }
        val cycle = computeBillingCycle(monthIso, joinDateIso, mode)
        val joinDate = runCatching { LocalDate.parse(joinDateIso) }.getOrNull() ?: cycle.startDate
        if (leaveDate != null && leaveDate.isBefore(cycle.startDate)) return 0L
        if (joinDate.isAfter(cycle.endDate)) return 0L
        return monthlyFeePaise
    }

    /**
     * Resolves whether an invoice with given dueDate and balance is overdue as of [today].
     */
    fun isInvoiceOverdue(
        totalDuePaise: Long,
        dueDateIso: String?,
        today: LocalDate = LocalDate.now()
    ): Boolean {
        if (totalDuePaise <= 0L) return false
        val dueDate = dueDateIso?.takeIf { it.isNotBlank() }?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        } ?: return false
        return today.isAfter(dueDate)
    }

    /**
     * Computes pro-rata monthly fee in integer paise when a student joins or leaves mid-month.
     * If the student is active for the full month, returns [monthlyFeePaise] unchanged.
     */
    fun computeProRataAmountPaise(
        monthlyFeePaise: Long,
        monthIso: String,
        joinDateIso: String,
        leaveDateIso: String?
    ): Long {
        if (monthlyFeePaise <= 0L) return 0L
        val ym = runCatching { YearMonth.parse(monthIso, monthFmt) }.getOrNull() ?: return monthlyFeePaise
        val monthStart = ym.atDay(1)
        val monthEnd = ym.atEndOfMonth()
        val totalDays = ym.lengthOfMonth()

        val joinDate = runCatching { LocalDate.parse(joinDateIso) }.getOrNull() ?: monthStart
        val leaveDate = leaveDateIso?.takeIf { it.isNotBlank() }?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        }

        val effectiveStart = if (joinDate.isAfter(monthStart)) joinDate else monthStart
        val effectiveEnd = if (leaveDate != null && leaveDate.isBefore(monthEnd)) leaveDate else monthEnd

        if (effectiveEnd.isBefore(effectiveStart)) return 0L
        if (effectiveStart == monthStart && effectiveEnd == monthEnd) return monthlyFeePaise

        val activeDays = (effectiveEnd.toEpochDay() - effectiveStart.toEpochDay() + 1).toInt()
        val rawPaise = (monthlyFeePaise.toDouble() * activeDays / totalDays.toDouble()).roundToLong()
        // Round to nearest 100 paise (₹1) for cash friendliness
        return ((rawPaise + 50L) / 100L) * 100L
    }

    /**
     * Computes carry-forward balance in paise BEFORE [targetMonthIso].
     * Positive = previous dues unpaid. Negative = advance credit from prior overpayments.
     */
    fun computeCarryForwardPaise(
        priorInvoiceNetAmounts: List<Long>,
        priorPaymentsSumPaise: Long
    ): Long {
        val totalPriorCharges = priorInvoiceNetAmounts.sum()
        return totalPriorCharges - priorPaymentsSumPaise
    }

    /**
     * Computes invoice status from total due (current net + carry-forward - paid this month)
     * and payments made against the invoice.
     */
    fun resolveStatus(
        netAmountPaise: Long,
        carryForwardPaise: Long,
        paidAgainstInvoicePaise: Long
    ): InvoiceStatus {
        val totalObligation = netAmountPaise + carryForwardPaise
        val balance = totalObligation - paidAgainstInvoicePaise
        return when {
            balance < 0L -> InvoiceStatus.ADVANCE
            balance == 0L -> InvoiceStatus.PAID
            paidAgainstInvoicePaise > 0L -> InvoiceStatus.PARTIAL
            else -> InvoiceStatus.UNPAID
        }
    }

    /**
     * Generates a human-friendly unique receipt number: SA-YYYYMM-XXXX
     */
    fun generateReceiptNumber(monthIso: String, sequenceNumber: Int, uuidSuffix: String): String {
        val compactMonth = monthIso.replace("-", "")
        val seq = sequenceNumber.coerceAtLeast(1).toString().padStart(4, '0')
        val tag = uuidSuffix.take(2).uppercase()
        return "SA-$compactMonth-$seq$tag"
    }

    /**
     * Checks whether a student should have an invoice generated for [monthIso].
     */
    fun isStudentBillableForMonth(
        active: Boolean,
        joinDateIso: String,
        leaveDateIso: String?,
        monthIso: String
    ): Boolean {
        val ym = runCatching { YearMonth.parse(monthIso, monthFmt) }.getOrNull() ?: return false
        val monthStart = ym.atDay(1)
        val monthEnd = ym.atEndOfMonth()

        val joinDate = runCatching { LocalDate.parse(joinDateIso) }.getOrNull()
        if (joinDate != null && joinDate.isAfter(monthEnd)) return false

        val leaveDate = leaveDateIso?.takeIf { it.isNotBlank() }?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        }
        if (leaveDate != null && leaveDate.isBefore(monthStart)) return false

        if (!active && leaveDate == null) return false
        return true
    }

    /**
     * Computes exponential backoff delay (ms) for sync retries, capped at 60 minutes.
     */
    fun computeSyncBackoffMs(attempt: Int): Long {
        val clamped = attempt.coerceIn(0, 10)
        val seconds = 30L * (1L shl clamped)
        val cappedSeconds = seconds.coerceAtMost(3600L)
        return cappedSeconds * 1000L
    }
}
