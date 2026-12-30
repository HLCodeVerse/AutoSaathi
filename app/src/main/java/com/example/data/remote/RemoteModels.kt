package com.example.data.remote

import com.example.data.local.AttendanceEntity
import com.example.data.local.DriverEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.FeeInvoiceEntity
import com.example.data.local.GuardianEntity
import com.example.data.local.HolidayEntity
import com.example.data.local.MessageLogEntity
import com.example.data.local.MessageTemplateEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.PlanConfigEntity
import com.example.data.local.SchoolEntity
import com.example.data.local.StudentEntity
import com.example.data.local.SubscriptionEntity
import com.example.data.local.SubscriptionPaymentEntity
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
data class RemoteDriver(
    val id: String,
    val name: String = "",
    val phone: String = "",
    @SerialName("vehicle_no") val vehicleNo: String = "",
    @SerialName("upi_id") val upiId: String = "",
    val language: String = "or",
    @SerialName("created_at") val createdAt: Long = 0L,
    @SerialName("updated_at") val updatedAt: Long = 0L,
    @SerialName("deleted_at") val deletedAt: Long? = null,
    val version: Int = 1,
    @SerialName("sync_cursor") val syncCursor: Long? = null,
    @SerialName("is_approved") val isApproved: Boolean = true
)

/**
 * Write payload containing only guaranteed core columns in `autosaathi.drivers`.
 * Intentionally omits `sync_cursor` (server-managed by trigger/sequence) and newer
 * optional columns so upserts never fail with 23502 or PGRST204 before migration.
 */
@Serializable
data class RemoteDriverUpsert(
    val id: String,
    val name: String = "",
    val phone: String = "",
    @SerialName("vehicle_no") val vehicleNo: String = "",
    @SerialName("upi_id") val upiId: String = "",
    val language: String = "or",
    @SerialName("created_at") val createdAt: Long = 0L,
    @SerialName("updated_at") val updatedAt: Long = 0L,
    @SerialName("deleted_at") val deletedAt: Long? = null,
    val version: Int = 1
)

@Serializable
data class PhoneEligibilityRpcParams(
    @SerialName("p_phone") val phone: String
)

@Serializable
data class PhoneEligibilityRpcResponse(
    val exists: Boolean = false,
    @SerialName("is_approved") val isApproved: Boolean = true,
    @SerialName("is_blocked") val isBlocked: Boolean = false,
    @SerialName("is_deleted") val isDeleted: Boolean = false
)

@Serializable
data class RemoteSchool(
    val id: String,
    @SerialName("driver_id") val driverId: String,
    val name: String,
    val address: String = "",
    @SerialName("created_at") val createdAt: Long = 0L,
    @SerialName("updated_at") val updatedAt: Long = 0L,
    @SerialName("deleted_at") val deletedAt: Long? = null,
    val version: Int = 1,
    @SerialName("sync_cursor") val syncCursor: Long? = null
)

@Serializable
data class RemoteStudent(
    val id: String,
    @SerialName("driver_id") val driverId: String,
    val name: String,
    @SerialName("student_class") val studentClass: String = "",
    @SerialName("school_id") val schoolId: String? = null,
    @SerialName("photo_path") val photoPath: String? = null,
    @SerialName("pickup_point") val pickupPoint: String = "",
    @SerialName("drop_point") val dropPoint: String = "",
    @SerialName("route_order") val routeOrder: Int = 1,
    @SerialName("monthly_fee_paise") val monthlyFeePaise: Long = 0L,
    @SerialName("due_day") val dueDay: Int = 5,
    @SerialName("join_date") val joinDate: String,
    @SerialName("leave_date") val leaveDate: String? = null,
    val active: Boolean = true,
    val notes: String = "",
    @SerialName("created_at") val createdAt: Long = 0L,
    @SerialName("updated_at") val updatedAt: Long = 0L,
    @SerialName("deleted_at") val deletedAt: Long? = null,
    val version: Int = 1,
    @SerialName("sync_cursor") val syncCursor: Long? = null,
    @SerialName("billing_cycle") val billingCycle: String = "calendar"
)

@Serializable
data class RemoteGuardian(
    val id: String,
    @SerialName("driver_id") val driverId: String,
    @SerialName("student_id") val studentId: String,
    val name: String,
    val relation: String = "Parent",
    val phone: String,
    @SerialName("whatsapp_number") val whatsappNumber: String = "",
    @SerialName("is_primary") val isPrimary: Boolean = true,
    @SerialName("created_at") val createdAt: Long = 0L,
    @SerialName("updated_at") val updatedAt: Long = 0L,
    @SerialName("deleted_at") val deletedAt: Long? = null,
    val version: Int = 1,
    @SerialName("sync_cursor") val syncCursor: Long? = null
)

@Serializable
data class RemoteAttendance(
    val id: String,
    @SerialName("driver_id") val driverId: String,
    @SerialName("student_id") val studentId: String,
    val date: String,
    val trip: String,
    val status: String,
    @SerialName("marked_at") val markedAt: Long,
    @SerialName("created_at") val createdAt: Long = 0L,
    @SerialName("updated_at") val updatedAt: Long = 0L,
    @SerialName("deleted_at") val deletedAt: Long? = null,
    val version: Int = 1,
    @SerialName("sync_cursor") val syncCursor: Long? = null
)

@Serializable
data class RemoteHoliday(
    val id: String,
    @SerialName("driver_id") val driverId: String,
    val date: String,
    val reason: String = "",
    @SerialName("school_id") val schoolId: String? = null,
    @SerialName("created_at") val createdAt: Long = 0L,
    @SerialName("updated_at") val updatedAt: Long = 0L,
    @SerialName("deleted_at") val deletedAt: Long? = null,
    val version: Int = 1,
    @SerialName("sync_cursor") val syncCursor: Long? = null
)

@Serializable
data class RemoteInvoice(
    val id: String,
    @SerialName("driver_id") val driverId: String,
    @SerialName("student_id") val studentId: String,
    val month: String,
    @SerialName("amount_paise") val amountPaise: Long,
    @SerialName("discount_paise") val discountPaise: Long = 0L,
    val note: String = "",
    @SerialName("created_at") val createdAt: Long = 0L,
    @SerialName("updated_at") val updatedAt: Long = 0L,
    @SerialName("deleted_at") val deletedAt: Long? = null,
    val version: Int = 1,
    @SerialName("sync_cursor") val syncCursor: Long? = null,
    @SerialName("period_start") val periodStart: String? = null,
    @SerialName("period_end") val periodEnd: String? = null,
    @SerialName("due_date") val dueDate: String? = null
)

@Serializable
data class RemotePayment(
    val id: String,
    @SerialName("driver_id") val driverId: String,
    @SerialName("invoice_id") val invoiceId: String,
    @SerialName("amount_paise") val amountPaise: Long,
    val mode: String,
    @SerialName("paid_on") val paidOn: String,
    @SerialName("receipt_no") val receiptNo: String,
    val note: String = "",
    @SerialName("created_at") val createdAt: Long = 0L,
    @SerialName("updated_at") val updatedAt: Long = 0L,
    @SerialName("deleted_at") val deletedAt: Long? = null,
    val version: Int = 1,
    @SerialName("sync_cursor") val syncCursor: Long? = null
)

@Serializable
data class RemoteExpense(
    val id: String,
    @SerialName("driver_id") val driverId: String,
    val date: String,
    val category: String,
    @SerialName("amount_paise") val amountPaise: Long,
    val note: String = "",
    @SerialName("created_at") val createdAt: Long = 0L,
    @SerialName("updated_at") val updatedAt: Long = 0L,
    @SerialName("deleted_at") val deletedAt: Long? = null,
    val version: Int = 1,
    @SerialName("sync_cursor") val syncCursor: Long? = null
)

@Serializable
data class RemoteMessageLog(
    val id: String,
    @SerialName("driver_id") val driverId: String,
    @SerialName("student_id") val studentId: String,
    val type: String,
    val channel: String,
    val text: String,
    @SerialName("opened_at") val openedAt: Long,
    @SerialName("created_at") val createdAt: Long = 0L,
    @SerialName("updated_at") val updatedAt: Long = 0L,
    @SerialName("deleted_at") val deletedAt: Long? = null,
    val version: Int = 1,
    @SerialName("sync_cursor") val syncCursor: Long? = null
)

@Serializable
data class RemoteTemplate(
    val id: String,
    @SerialName("driver_id") val driverId: String,
    val type: String,
    val language: String,
    val body: String,
    @SerialName("created_at") val createdAt: Long = 0L,
    @SerialName("updated_at") val updatedAt: Long = 0L,
    @SerialName("deleted_at") val deletedAt: Long? = null,
    val version: Int = 1,
    @SerialName("sync_cursor") val syncCursor: Long? = null
)

@Serializable
data class RemotePlanConfig(
    val id: Int = 1,
    @SerialName("monthly_price_paise") val monthlyPricePaise: Long = 9900L,
    @SerialName("trial_days") val trialDays: Int = 3,
    @SerialName("grace_days") val graceDays: Int = 3,
    @SerialName("owner_upi_id") val ownerUpiId: String = "",
    @SerialName("owner_name") val ownerName: String = "AutoSaathi",
    @SerialName("owner_email") val ownerEmail: String = "",
    @SerialName("owner_phone") val ownerPhone: String = "",
    @SerialName("support_whatsapp") val supportWhatsapp: String = "",
    @SerialName("support_hours") val supportHours: String = "",
    @SerialName("payment_instructions") val paymentInstructions: String = "",
    @SerialName("upi_qr_note") val upiQrNote: String = "AutoSaathi Subscription",
    @SerialName("gst_percent") val gstPercent: Double = 0.0,
    @SerialName("bank_account_name") val bankAccountName: String = "",
    @SerialName("bank_account_no") val bankAccountNo: String = "",
    @SerialName("bank_ifsc") val bankIfsc: String = "",
    @SerialName("announcement_text") val announcementText: String = "",
    @SerialName("announcement_active") val announcementActive: Boolean = false,
    @SerialName("min_app_version_code") val minAppVersionCode: Int = 1,
    @SerialName("maintenance_mode") val maintenanceMode: Boolean = false,
    @SerialName("maintenance_message") val maintenanceMessage: String = "",
    @SerialName("privacy_policy_url") val privacyPolicyUrl: String = "",
    @SerialName("terms_url") val termsUrl: String = "",
    @SerialName("referral_bonus_days") val referralBonusDays: Int = 0,
    @SerialName("payment_api_url") val paymentApiUrl: String = ""
)

@Serializable
data class RemoteSubscription(
    @SerialName("driver_id") val driverId: String,
    @SerialName("trial_ends_at") val trialEndsAt: String? = null,
    @SerialName("paid_until") val paidUntil: String? = null,
    @SerialName("is_blocked") val isBlocked: Boolean = false,
    @SerialName("plan_code") val planCode: String = "premium"
)

@Serializable
data class RemoteSubscriptionPlan(
    val code: String,
    val name: String,
    val description: String = "",
    @SerialName("price_paise") val pricePaise: Long = 9900L,
    @SerialName("duration_days") val durationDays: Int = 30,
    val badge: String = "",
    @SerialName("max_students") val maxStudents: Int = 0,
    @SerialName("allow_ai") val allowAi: Boolean = true,
    @SerialName("allow_route_map") val allowRouteMap: Boolean = true,
    @SerialName("allow_reports") val allowReports: Boolean = true,
    @SerialName("allow_qr_share") val allowQrShare: Boolean = true,
    @SerialName("allow_cloud_sync") val allowCloudSync: Boolean = true,
    @SerialName("allow_backup") val allowBackup: Boolean = true,
    val features: List<String> = emptyList(),
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("sort_order") val sortOrder: Int = 0
)

@Serializable
data class RemoteSubscriptionPayment(
    val id: String,
    @SerialName("driver_id") val driverId: String,
    @SerialName("amount_paise") val amountPaise: Long,
    @SerialName("plan_months") val planMonths: Int = 1,
    val utr: String,
    val status: String = "pending",
    @SerialName("submitted_at") val submittedAt: String? = null,
    @SerialName("reviewed_at") val reviewedAt: String? = null,
    @SerialName("plan_code") val planCode: String = "premium",
    @SerialName("receipt_url") val receiptUrl: String? = null
)

@Serializable
data class RemoteSubscriptionPaymentInsert(
    val id: String,
    @SerialName("driver_id") val driverId: String,
    @SerialName("amount_paise") val amountPaise: Long,
    @SerialName("plan_months") val planMonths: Int = 1,
    val utr: String,
    val status: String = "pending",
    @SerialName("plan_code") val planCode: String = "premium",
    @SerialName("receipt_url") val receiptUrl: String? = null
)

@Serializable
data class RemoteAiModel(
    @SerialName("model_id") val modelId: String,
    @SerialName("display_name") val displayName: String,
    @SerialName("is_default") val isDefault: Boolean = false,
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("sort_order") val sortOrder: Int = 10
)

@Serializable
data class RemoteSchoolClass(
    val name: String,
    @SerialName("sort_order") val sortOrder: Int = 10,
    @SerialName("is_active") val isActive: Boolean = true
)

@Serializable
data class RemotePickupLocation(
    val name: String,
    val area: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerialName("is_active") val isActive: Boolean = true
)

private fun parseIsoToMs(iso: String?): Long? {
    val raw = iso?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    raw.toLongOrNull()?.let { num ->
        return if (num in 1_000_000_000L..99_999_999_999L) num * 1000L else num
    }
    runCatching { return Instant.parse(raw).toEpochMilli() }
    val normalized = raw
        .replace(' ', 'T')
        .let { s ->
            when {
                s.endsWith("+00") -> "${s}:00"
                s.endsWith("-00") -> "${s}:00"
                Regex("[+-]\\d{2}$").containsMatchIn(s) -> "$s:00"
                else -> s
            }
        }
    runCatching { return java.time.OffsetDateTime.parse(normalized).toInstant().toEpochMilli() }
    runCatching {
        return java.time.LocalDate.parse(normalized.take(10))
            .atTime(23, 59, 59)
            .toInstant(java.time.ZoneOffset.UTC)
            .toEpochMilli()
    }
    return null
}

// --- Mappers ---
fun DriverEntity.toRemote() = RemoteDriver(id, name, phone, vehicleNo, upiId, language, createdAt, updatedAt, deletedAt, version)
fun DriverEntity.toRemoteUpsert() = RemoteDriverUpsert(id, name, phone, vehicleNo, upiId, language, createdAt, updatedAt, deletedAt, version)
fun RemoteDriver.toRemoteUpsert() = RemoteDriverUpsert(id, name, phone, vehicleNo, upiId, language, createdAt, updatedAt, deletedAt, version)
fun RemoteDriver.toEntity() = DriverEntity(id, name, phone, vehicleNo, upiId, language, createdAt, updatedAt, deletedAt, version)

fun SchoolEntity.toRemote() = RemoteSchool(id, driverId, name, address, createdAt, updatedAt, deletedAt, version)
fun RemoteSchool.toEntity() = SchoolEntity(id, driverId, name, address, createdAt, updatedAt, deletedAt, version)

fun StudentEntity.toRemote() = RemoteStudent(id, driverId, name, studentClass, schoolId, photoPath, pickupPoint, dropPoint, routeOrder, monthlyFeePaise, dueDay, joinDate, leaveDate, active, notes, createdAt, updatedAt, deletedAt, version, null, billingCycle)
fun RemoteStudent.toEntity() = StudentEntity(id, driverId, name, studentClass, schoolId, photoPath, pickupPoint, dropPoint, routeOrder, monthlyFeePaise, dueDay, joinDate, leaveDate, active, notes, createdAt, updatedAt, deletedAt, version, billingCycle.ifBlank { "calendar" })

fun GuardianEntity.toRemote() = RemoteGuardian(id, driverId, studentId, name, relation, phone, whatsappNumber, isPrimary, createdAt, updatedAt, deletedAt, version)
fun RemoteGuardian.toEntity() = GuardianEntity(id, driverId, studentId, name, relation, phone, whatsappNumber, isPrimary, createdAt, updatedAt, deletedAt, version)

fun AttendanceEntity.toRemote() = RemoteAttendance(id, driverId, studentId, date, trip, status, markedAt, createdAt, updatedAt, deletedAt, version)
fun RemoteAttendance.toEntity() = AttendanceEntity(id, driverId, studentId, date, trip, status, markedAt, createdAt, updatedAt, deletedAt, version)

fun HolidayEntity.toRemote() = RemoteHoliday(id, driverId, date, reason, schoolId, createdAt, updatedAt, deletedAt, version)
fun RemoteHoliday.toEntity() = HolidayEntity(id, driverId, date, reason, schoolId, createdAt, updatedAt, deletedAt, version)

fun FeeInvoiceEntity.toRemote() = RemoteInvoice(id, driverId, studentId, month, amountPaise, discountPaise, note, createdAt, updatedAt, deletedAt, version, null, periodStart, periodEnd, dueDate)
fun RemoteInvoice.toEntity() = FeeInvoiceEntity(id, driverId, studentId, month, amountPaise, discountPaise, note, createdAt, updatedAt, deletedAt, version, periodStart, periodEnd, dueDate)

fun PaymentEntity.toRemote() = RemotePayment(id, driverId, invoiceId, amountPaise, mode, paidOn, receiptNo, note, createdAt, updatedAt, deletedAt, version)
fun RemotePayment.toEntity() = PaymentEntity(id, driverId, invoiceId, amountPaise, mode, paidOn, receiptNo, note, createdAt, updatedAt, deletedAt, version)

fun ExpenseEntity.toRemote() = RemoteExpense(id, driverId, date, category, amountPaise, note, createdAt, updatedAt, deletedAt, version)
fun RemoteExpense.toEntity() = ExpenseEntity(id, driverId, date, category, amountPaise, note, createdAt, updatedAt, deletedAt, version)

fun MessageLogEntity.toRemote() = RemoteMessageLog(id, driverId, studentId, type, channel, text, openedAt, createdAt, updatedAt, deletedAt, version)
fun RemoteMessageLog.toEntity() = MessageLogEntity(id, driverId, studentId, type, channel, text, openedAt, createdAt, updatedAt, deletedAt, version)

fun MessageTemplateEntity.toRemote() = RemoteTemplate(id, driverId, type, language, body, createdAt, updatedAt, deletedAt, version)
fun RemoteTemplate.toEntity() = MessageTemplateEntity(id, driverId, type, language, body, createdAt, updatedAt, deletedAt, version)

fun RemotePlanConfig.toEntity() = PlanConfigEntity(
    id = id,
    monthlyPricePaise = monthlyPricePaise,
    trialDays = trialDays,
    graceDays = graceDays,
    ownerUpiId = ownerUpiId.trim(),
    ownerName = ownerName.trim().ifBlank { "AutoSaathi" },
    ownerEmail = ownerEmail.trim(),
    ownerPhone = ownerPhone.trim(),
    supportWhatsapp = supportWhatsapp.trim(),
    supportHours = supportHours.trim(),
    paymentInstructions = paymentInstructions.trim(),
    upiQrNote = upiQrNote.trim().ifBlank { "AutoSaathi Subscription" },
    gstPercent = gstPercent.coerceAtLeast(0.0),
    bankAccountName = bankAccountName.trim(),
    bankAccountNo = bankAccountNo.trim(),
    bankIfsc = bankIfsc.trim().uppercase(),
    announcementText = announcementText.trim(),
    announcementActive = announcementActive,
    minAppVersionCode = minAppVersionCode.coerceAtLeast(1),
    maintenanceMode = maintenanceMode,
    maintenanceMessage = maintenanceMessage.trim(),
    privacyPolicyUrl = privacyPolicyUrl.trim(),
    termsUrl = termsUrl.trim(),
    referralBonusDays = referralBonusDays.coerceAtLeast(0),
    updatedAt = System.currentTimeMillis()
)
fun RemoteSubscription.toEntity() = SubscriptionEntity(driverId, parseIsoToMs(trialEndsAt), parseIsoToMs(paidUntil), isBlocked, System.currentTimeMillis())
fun RemoteSubscriptionPlan.toConfig() = com.example.data.local.SubscriptionPlanConfig(
    code = code,
    name = name,
    description = description,
    pricePaise = pricePaise,
    durationDays = durationDays,
    badge = badge,
    maxStudents = maxStudents,
    allowAi = allowAi,
    allowRouteMap = allowRouteMap,
    allowReports = allowReports,
    allowQrShare = allowQrShare,
    allowCloudSync = allowCloudSync,
    allowBackup = allowBackup,
    features = features,
    isActive = isActive,
    sortOrder = sortOrder
)
fun RemoteSubscriptionPayment.toEntity() = SubscriptionPaymentEntity(
    id = id,
    driverId = driverId,
    amountPaise = amountPaise,
    planMonths = planMonths,
    utr = utr,
    status = status,
    submittedAtMs = parseIsoToMs(submittedAt) ?: System.currentTimeMillis(),
    reviewedAtMs = parseIsoToMs(reviewedAt),
    planCode = planCode.ifBlank { "premium" },
    receiptUrl = receiptUrl
)
