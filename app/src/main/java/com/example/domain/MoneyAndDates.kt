package com.example.domain

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

object MoneyAndDates {
    private val indiaLocale = Locale("en", "IN")
    private val monthFormatter = DateTimeFormatter.ofPattern("yyyy-MM")
    private val displayMonthFormatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)
    private val displayDateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
    private val timeFormatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)

    private val odiaMonths = listOf(
        "ଜାନୁଆରୀ", "ଫେବୃଆରୀ", "ମାର୍ଚ୍ଚ", "ଏପ୍ରିଲ", "ମେ", "ଜୁନ୍",
        "ଜୁଲାଇ", "ଅଗଷ୍ଟ", "ସେପ୍ଟେମ୍ବର", "ଅକ୍ଟୋବର", "ନଭେମ୍ବର", "ଡିସେମ୍ବର"
    )
    private val odiaWeekdays = listOf(
        "ସୋମବାର", "ମଙ୍ଗଳବାର", "ବୁଧବାର", "ଗୁରୁବାର", "ଶୁକ୍ରବାର", "ଶନିବାର", "ରବିବାର"
    )

    private val hindiMonths = listOf(
        "जनवरी", "फ़रवरी", "मार्च", "अप्रैल", "मई", "जून",
        "जुलाई", "अगस्त", "सितंबर", "अक्टूबर", "नवंबर", "दिसंबर"
    )
    private val hindiWeekdays = listOf(
        "सोमवार", "मंगलवार", "बुधवार", "गुरुवार", "शुक्रवार", "शनिवार", "रविवार"
    )

    private val englishMonths = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )
    private val englishWeekdays = listOf(
        "Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"
    )

    fun newId(): String = UUID.randomUUID().toString()

    fun nowMs(): Long = System.currentTimeMillis()

    fun todayIso(): String = LocalDate.now().toString()

    fun currentMonthIso(): String = YearMonth.now().format(monthFormatter)

    /** Auto-selects morning trip before 12:30 PM and return trip after. */
    fun recommendedTripNow(): TripType {
        val now = LocalTime.now()
        return if (now.hour < 12 || (now.hour == 12 && now.minute < 30)) {
            TripType.MORNING
        } else {
            TripType.RETURN
        }
    }

    /** Returns 0 = morning, 1 = afternoon, 2 = evening */
    fun greetingBucketNow(): Int {
        val h = LocalTime.now().hour
        return when {
            h < 12 -> 0
            h < 17 -> 1
            else -> 2
        }
    }

    fun formatMonthLabel(monthIso: String): String = runCatching {
        YearMonth.parse(monthIso, monthFormatter).format(displayMonthFormatter)
    }.getOrDefault(monthIso)

    fun formatMonthLabel(monthIso: String, language: AppLanguage): String = runCatching {
        val ym = YearMonth.parse(monthIso, monthFormatter)
        val names = when (language) {
            AppLanguage.ODIA -> odiaMonths
            AppLanguage.HINDI -> hindiMonths
            AppLanguage.ENGLISH -> englishMonths
        }
        "${names[ym.monthValue - 1]} ${ym.year}"
    }.getOrDefault(monthIso)

    fun formatDateLabel(dateIso: String): String = runCatching {
        LocalDate.parse(dateIso).format(displayDateFormatter)
    }.getOrDefault(dateIso)

    fun formatDateLabel(dateIso: String, language: AppLanguage): String = runCatching {
        val d = LocalDate.parse(dateIso)
        val months = when (language) {
            AppLanguage.ODIA -> odiaMonths
            AppLanguage.HINDI -> hindiMonths
            AppLanguage.ENGLISH -> englishMonths
        }
        "${d.dayOfMonth} ${months[d.monthValue - 1]} ${d.year}"
    }.getOrDefault(dateIso)

    fun formatCompactHeaderDate(dateIso: String, language: AppLanguage): String = runCatching {
        val d = LocalDate.parse(dateIso)
        val days = when (language) {
            AppLanguage.ODIA -> odiaWeekdays
            AppLanguage.HINDI -> hindiWeekdays
            AppLanguage.ENGLISH -> englishWeekdays
        }
        val months = when (language) {
            AppLanguage.ODIA -> odiaMonths
            AppLanguage.HINDI -> hindiMonths
            AppLanguage.ENGLISH -> englishMonths
        }
        "${days[d.dayOfWeek.value - 1]}, ${d.dayOfMonth} ${months[d.monthValue - 1]}"
    }.getOrDefault(dateIso)

    fun formatTimestamp(epochMs: Long): String = runCatching {
        val zdt = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
        "${zdt.format(displayDateFormatter)}, ${zdt.format(timeFormatter)}"
    }.getOrDefault("")

    fun formatPaise(paise: Long, showPlus: Boolean = false): String {
        val negative = paise < 0
        val absPaise = abs(paise)
        val rupees = absPaise / 100
        val rem = absPaise % 100
        val fmt = NumberFormat.getNumberInstance(indiaLocale).apply {
            maximumFractionDigits = 0
        }
        val sign = when {
            negative -> "-"
            showPlus && paise > 0 -> "+"
            else -> ""
        }
        return if (rem == 0L) {
            "$sign₹${fmt.format(rupees)}"
        } else {
            val remStr = rem.toString().padStart(2, '0')
            "$sign₹${fmt.format(rupees)}.$remStr"
        }
    }

    fun rupeesInputToPaise(input: String): Long? {
        val cleaned = input.trim().replace(",", "").replace("₹", "")
        if (cleaned.isEmpty()) return null
        val value = cleaned.toBigDecimalOrNull() ?: return null
        if (value.signum() < 0) return null
        return value.multiply(java.math.BigDecimal(100)).toLong()
    }

    fun paiseToPlainRupees(paise: Long): String {
        val absPaise = abs(paise)
        val rupees = absPaise / 100
        val rem = absPaise % 100
        return if (rem == 0L) rupees.toString() else "$rupees.${rem.toString().padStart(2, '0')}"
    }

    fun normalizeIndianPhone10(raw: String): String? {
        val digits = raw.filter { it.isDigit() }
        val ten = when {
            digits.length == 10 -> digits
            digits.length == 12 && digits.startsWith("91") -> digits.substring(2)
            digits.length == 11 && digits.startsWith("0") -> digits.substring(1)
            else -> return null
        }
        return if (ten.firstOrNull() in '6'..'9') ten else null
    }

    fun toWhatsApp91(raw: String): String? {
        val ten = normalizeIndianPhone10(raw) ?: return null
        return "91$ten"
    }

    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.contains("@") && trimmed.contains(".") && trimmed.length >= 5 && !trimmed.contains(" ")
    }

    fun isValidUpiId(upi: String): Boolean {
        val trimmed = upi.trim()
        if (trimmed.isEmpty()) return true
        return Regex("^[a-zA-Z0-9._\\-]{2,256}@[a-zA-Z]{2,64}$").matches(trimmed)
    }

    fun isValidDateIso(dateIso: String): Boolean = runCatching {
        LocalDate.parse(dateIso)
        true
    }.getOrDefault(false)

    fun isValidMonthIso(monthIso: String): Boolean = runCatching {
        YearMonth.parse(monthIso, monthFormatter)
        true
    }.getOrDefault(false)

    fun previousMonthIso(monthIso: String): String =
        YearMonth.parse(monthIso, monthFormatter).minusMonths(1).format(monthFormatter)

    fun nextMonthIso(monthIso: String): String =
        YearMonth.parse(monthIso, monthFormatter).plusMonths(1).format(monthFormatter)
}
