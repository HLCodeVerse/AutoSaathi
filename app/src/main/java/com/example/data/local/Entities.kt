package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "drivers")
data class DriverEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    val vehicleNo: String,
    val upiId: String,
    val language: String = "or",
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val version: Int = 1
)

@Entity(
    tableName = "schools",
    indices = [Index("driverId")]
)
data class SchoolEntity(
    @PrimaryKey val id: String,
    val driverId: String,
    val name: String,
    val address: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val version: Int = 1
)

@Entity(
    tableName = "students",
    indices = [Index("driverId"), Index("schoolId"), Index("routeOrder")]
)
data class StudentEntity(
    @PrimaryKey val id: String,
    val driverId: String,
    val name: String,
    val studentClass: String,
    val schoolId: String? = null,
    val photoPath: String? = null,
    val pickupPoint: String = "",
    val dropPoint: String = "",
    val routeOrder: Int = 1,
    val monthlyFeePaise: Long = 0L,
    val dueDay: Int = 5,
    val joinDate: String,
    val leaveDate: String? = null,
    val active: Boolean = true,
    val notes: String = "",
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val version: Int = 1,
    val billingCycle: String = "calendar" // "calendar" | "joining"
)

@Entity(
    tableName = "guardians",
    indices = [Index("driverId"), Index("studentId")]
)
data class GuardianEntity(
    @PrimaryKey val id: String,
    val driverId: String,
    val studentId: String,
    val name: String,
    val relation: String = "Parent",
    val phone: String,
    val whatsappNumber: String = "",
    val isPrimary: Boolean = true,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val version: Int = 1
)

@Entity(
    tableName = "attendance",
    indices = [
        Index(value = ["studentId", "date", "trip"], unique = true),
        Index("driverId"),
        Index("date")
    ]
)
data class AttendanceEntity(
    @PrimaryKey val id: String,
    val driverId: String,
    val studentId: String,
    val date: String,
    val trip: String, // "morning" | "return"
    val status: String, // "present" | "absent" | "leave"
    val markedAt: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val version: Int = 1
)

@Entity(
    tableName = "holidays",
    indices = [Index("driverId"), Index("date")]
)
data class HolidayEntity(
    @PrimaryKey val id: String,
    val driverId: String,
    val date: String,
    val reason: String,
    val schoolId: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val version: Int = 1
)

@Entity(
    tableName = "fee_invoices",
    indices = [
        Index(value = ["studentId", "month"], unique = true),
        Index("driverId"),
        Index("month")
    ]
)
data class FeeInvoiceEntity(
    @PrimaryKey val id: String,
    val driverId: String,
    val studentId: String,
    val month: String, // "YYYY-MM"
    val amountPaise: Long,
    val discountPaise: Long = 0L,
    val note: String = "",
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val version: Int = 1,
    val periodStart: String? = null,
    val periodEnd: String? = null,
    val dueDate: String? = null
)

@Entity(
    tableName = "payments",
    indices = [
        Index(value = ["driverId", "receiptNo"], unique = true),
        Index("driverId"),
        Index("invoiceId")
    ]
)
data class PaymentEntity(
    @PrimaryKey val id: String,
    val driverId: String,
    val invoiceId: String,
    val amountPaise: Long,
    val mode: String, // "cash" | "UPI"
    val paidOn: String, // "YYYY-MM-DD"
    val receiptNo: String,
    val note: String = "",
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val version: Int = 1
)

@Entity(
    tableName = "expenses",
    indices = [Index("driverId"), Index("date")]
)
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val driverId: String,
    val date: String,
    val category: String, // fuel|repair|insurance|permit|other
    val amountPaise: Long,
    val note: String = "",
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val version: Int = 1
)

@Entity(
    tableName = "message_log",
    indices = [Index("driverId"), Index("studentId"), Index("openedAt")]
)
data class MessageLogEntity(
    @PrimaryKey val id: String,
    val driverId: String,
    val studentId: String,
    val type: String, // reminder|receipt|absence|holiday
    val channel: String, // whatsapp|sms
    val text: String,
    val openedAt: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val version: Int = 1
)

@Entity(
    tableName = "message_templates",
    indices = [
        Index(value = ["driverId", "type", "language"], unique = true)
    ]
)
data class MessageTemplateEntity(
    @PrimaryKey val id: String,
    val driverId: String,
    val type: String,
    val language: String,
    val body: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val version: Int = 1
)

@Entity(
    tableName = "sync_outbox",
    indices = [Index("nextAttemptAtMs"), Index("entityType")]
)
data class SyncOutboxEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0,
    val entityType: String,
    val entityId: String,
    val operation: String, // "upsert" | "delete"
    val payloadJson: String,
    val expectedVersion: Int,
    val retryCount: Int = 0,
    val nextAttemptAtMs: Long = 0L,
    val lastError: String? = null,
    val createdAtMs: Long
)

@Entity(
    tableName = "sync_conflicts",
    indices = [Index("resolved")]
)
data class SyncConflictEntity(
    @PrimaryKey val id: String,
    val entityType: String,
    val entityId: String,
    val title: String,
    val localSummary: String,
    val serverSummary: String,
    val localJson: String,
    val serverJson: String,
    val detectedAtMs: Long,
    val resolved: Boolean = false
)

@Entity(tableName = "plan_config")
data class PlanConfigEntity(
    @PrimaryKey val id: Int = 1,
    val monthlyPricePaise: Long = 9900L,
    val trialDays: Int = 3,
    val graceDays: Int = 3,
    val ownerUpiId: String = "",
    val ownerName: String = "AutoSaathi",
    val ownerEmail: String = "",
    val ownerPhone: String = "",
    val supportWhatsapp: String = "",
    val supportHours: String = "",
    val paymentInstructions: String = "",
    val upiQrNote: String = "AutoSaathi Subscription",
    val gstPercent: Double = 0.0,
    val bankAccountName: String = "",
    val bankAccountNo: String = "",
    val bankIfsc: String = "",
    val announcementText: String = "",
    val announcementActive: Boolean = false,
    val minAppVersionCode: Int = 1,
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "",
    val privacyPolicyUrl: String = "",
    val termsUrl: String = "",
    val referralBonusDays: Int = 0,
    val updatedAt: Long = 0L
)

@Entity(tableName = "subscriptions")
data class SubscriptionEntity(
    @PrimaryKey val driverId: String,
    val trialEndsAtMs: Long? = null,
    val paidUntilMs: Long? = null,
    val isBlocked: Boolean = false,
    val updatedAt: Long = 0L
)

@Entity(
    tableName = "subscription_payments",
    indices = [Index(value = ["utr"], unique = true), Index("driverId")]
)
data class SubscriptionPaymentEntity(
    @PrimaryKey val id: String,
    val driverId: String,
    val amountPaise: Long,
    val planMonths: Int = 1,
    val utr: String,
    val status: String, // "pending" | "approved" | "rejected"
    val submittedAtMs: Long,
    val reviewedAtMs: Long? = null,
    val planCode: String = "premium",
    val receiptUrl: String? = null,
    val localReceiptPath: String? = null
)
