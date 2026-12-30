package com.example.domain

import kotlinx.serialization.Serializable

enum class AppLanguage(val code: String, val nativeName: String) {
    ODIA("or", "ଓଡ଼ିଆ"),
    ENGLISH("en", "English"),
    HINDI("hi", "हिन्दी");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ODIA
    }
}

enum class ThemeMode(val code: String) {
    LIGHT("light"),
    DARK("dark"),
    SYSTEM("system");

    companion object {
        fun fromCode(code: String?): ThemeMode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: LIGHT
    }
}

enum class AppThemeStyle(val code: String, val label: String) {
    CLASSIC_AUTO("classic_auto", "Forest & Auto"),
    AUTO_YELLOW("auto_yellow", "Auto Yellow"),
    EMERALD_MINT("emerald_mint", "Emerald Mint"),
    ROYAL_INDIGO("royal_indigo", "Royal Indigo"),
    SUNSET_SAFFRON("sunset_saffron", "Sunset Saffron");

    companion object {
        fun fromCode(code: String?): AppThemeStyle =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: CLASSIC_AUTO
    }
}

enum class CardStyle(val code: String, val label: String) {
    SOFT_ROUNDED("soft_rounded", "Soft Rounded"),
    CRISP_OUTLINED("crisp_outlined", "Crisp Outlined"),
    ELEVATED_MODERN("elevated_modern", "Elevated");

    companion object {
        fun fromCode(code: String?): CardStyle =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SOFT_ROUNDED
    }
}

enum class TripType(val code: String) {
    MORNING("morning"),
    RETURN("return");

    companion object {
        fun fromCode(code: String?): TripType =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: MORNING
    }
}

enum class AttendanceStatus(val code: String) {
    PRESENT("present"),
    ABSENT("absent"),
    LEAVE("leave");

    companion object {
        fun fromCode(code: String?): AttendanceStatus? =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) }
    }
}

enum class PaymentMode(val code: String) {
    CASH("cash"),
    UPI("UPI");

    companion object {
        fun fromCode(code: String?): PaymentMode =
            if (code.equals("UPI", ignoreCase = true)) UPI else CASH
    }
}

enum class ExpenseCategory(val code: String) {
    FUEL("fuel"),
    REPAIR("repair"),
    INSURANCE("insurance"),
    PERMIT("permit"),
    OTHER("other");

    companion object {
        fun fromCode(code: String?): ExpenseCategory =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: OTHER
    }
}

enum class InvoiceStatus {
    PAID,
    PARTIAL,
    UNPAID,
    ADVANCE
}

enum class BillingCycleMode(val code: String) {
    CALENDAR_MONTH("calendar"),
    REGISTRATION_DATE("joining");

    companion object {
        fun fromCode(code: String?): BillingCycleMode = when {
            code.equals("joining", ignoreCase = true) -> REGISTRATION_DATE
            code.equals("registration_date", ignoreCase = true) -> REGISTRATION_DATE
            else -> CALENDAR_MONTH
        }
    }
}

enum class TemplateType(val code: String) {
    REMINDER("reminder"),
    RECEIPT("receipt"),
    ABSENCE("absence"),
    HOLIDAY("holiday");

    companion object {
        fun fromCode(code: String?): TemplateType =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: REMINDER
    }
}

enum class MessageChannel(val code: String) {
    WHATSAPP("whatsapp"),
    SMS("sms")
}

enum class SubscriptionAccessStatus {
    TRIAL,
    ACTIVE,
    GRACE,
    EXPIRED_READ_ONLY,
    BLOCKED,
    CLOCK_TAMPERED,
    ONLINE_CHECK_REQUIRED
}

data class SubscriptionEvaluation(
    val status: SubscriptionAccessStatus,
    val isReadOnly: Boolean,
    val daysRemaining: Long,
    val expiryEpochMs: Long?,
    val isTrial: Boolean,
    val expiresSoon: Boolean
)

data class InvoiceLedgerRow(
    val invoiceId: String,
    val studentId: String,
    val studentName: String,
    val studentClass: String,
    val schoolName: String,
    val month: String,
    val baseAmountPaise: Long,
    val discountPaise: Long,
    val netAmountPaise: Long,
    val carryForwardPaise: Long,
    val paidThisMonthPaise: Long,
    val totalDuePaise: Long,
    val status: InvoiceStatus,
    val primaryParentName: String,
    val primaryParentPhone: String,
    val primaryWhatsapp: String,
    val lastRemindedAtMs: Long?,
    val dueDay: Int,
    val billingMode: BillingCycleMode = BillingCycleMode.CALENDAR_MONTH,
    val billingCycleLabel: String = "",
    val periodStart: String = "",
    val periodEnd: String = "",
    val dueDate: String = "",
    val isOverdue: Boolean = false
)

data class SyncStatusState(
    val isSyncing: Boolean = false,
    val pendingCount: Int = 0,
    val conflictCount: Int = 0,
    val lastSyncedAtMs: Long? = null,
    val lastError: String? = null,
    val isOnline: Boolean = true
)

@Serializable
data class BackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtMs: Long,
    val driverId: String,
    val driverName: String,
    val driverPhone: String,
    val vehicleNo: String,
    val upiId: String,
    val language: String,
    val schools: List<BackupSchool> = emptyList(),
    val students: List<BackupStudent> = emptyList(),
    val guardians: List<BackupGuardian> = emptyList(),
    val attendance: List<BackupAttendance> = emptyList(),
    val holidays: List<BackupHoliday> = emptyList(),
    val invoices: List<BackupInvoice> = emptyList(),
    val payments: List<BackupPayment> = emptyList(),
    val expenses: List<BackupExpense> = emptyList(),
    val messageLogs: List<BackupMessageLog> = emptyList(),
    val templates: List<BackupTemplate> = emptyList()
)

@Serializable
data class BackupSchool(
    val id: String, val driverId: String, val name: String, val address: String,
    val createdAt: Long, val updatedAt: Long, val deletedAt: Long?, val version: Int
)

@Serializable
data class BackupStudent(
    val id: String, val driverId: String, val name: String, val studentClass: String,
    val schoolId: String?, val photoPath: String?, val pickupPoint: String, val dropPoint: String,
    val routeOrder: Int, val monthlyFeePaise: Long, val dueDay: Int, val joinDate: String,
    val leaveDate: String?, val active: Boolean, val notes: String,
    val createdAt: Long, val updatedAt: Long, val deletedAt: Long?, val version: Int,
    val billingCycle: String = "calendar"
)

@Serializable
data class BackupGuardian(
    val id: String, val driverId: String, val studentId: String, val name: String,
    val relation: String, val phone: String, val whatsappNumber: String, val isPrimary: Boolean,
    val createdAt: Long, val updatedAt: Long, val deletedAt: Long?, val version: Int
)

@Serializable
data class BackupAttendance(
    val id: String, val driverId: String, val studentId: String, val date: String,
    val trip: String, val status: String, val markedAt: Long,
    val createdAt: Long, val updatedAt: Long, val deletedAt: Long?, val version: Int
)

@Serializable
data class BackupHoliday(
    val id: String, val driverId: String, val date: String, val reason: String,
    val schoolId: String?, val createdAt: Long, val updatedAt: Long, val deletedAt: Long?, val version: Int
)

@Serializable
data class BackupInvoice(
    val id: String, val driverId: String, val studentId: String, val month: String,
    val amountPaise: Long, val discountPaise: Long, val note: String,
    val createdAt: Long, val updatedAt: Long, val deletedAt: Long?, val version: Int,
    val periodStart: String? = null, val periodEnd: String? = null, val dueDate: String? = null
)

@Serializable
data class BackupPayment(
    val id: String, val driverId: String, val invoiceId: String, val amountPaise: Long,
    val mode: String, val paidOn: String, val receiptNo: String, val note: String,
    val createdAt: Long, val updatedAt: Long, val deletedAt: Long?, val version: Int
)

@Serializable
data class BackupExpense(
    val id: String, val driverId: String, val date: String, val category: String,
    val amountPaise: Long, val note: String,
    val createdAt: Long, val updatedAt: Long, val deletedAt: Long?, val version: Int
)

@Serializable
data class BackupMessageLog(
    val id: String, val driverId: String, val studentId: String, val type: String,
    val channel: String, val text: String, val openedAt: Long,
    val createdAt: Long, val updatedAt: Long, val deletedAt: Long?, val version: Int
)

@Serializable
data class BackupTemplate(
    val id: String, val driverId: String, val type: String, val language: String, val body: String,
    val createdAt: Long, val updatedAt: Long, val deletedAt: Long?, val version: Int
)
