package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        DriverEntity::class,
        SchoolEntity::class,
        StudentEntity::class,
        GuardianEntity::class,
        AttendanceEntity::class,
        HolidayEntity::class,
        FeeInvoiceEntity::class,
        PaymentEntity::class,
        ExpenseEntity::class,
        MessageLogEntity::class,
        MessageTemplateEntity::class,
        SyncOutboxEntity::class,
        SyncConflictEntity::class,
        PlanConfigEntity::class,
        SubscriptionEntity::class,
        SubscriptionPaymentEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class SchoolAutoDatabase : RoomDatabase() {
    abstract fun dao(): SchoolAutoDao

    companion object {
        const val DB_NAME = "schoolauto.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE subscription_payments ADD COLUMN planMonths INTEGER NOT NULL DEFAULT 1"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE subscription_payments ADD COLUMN planCode TEXT NOT NULL DEFAULT 'premium'"
                )
                db.execSQL(
                    "ALTER TABLE subscription_payments ADD COLUMN receiptUrl TEXT"
                )
                db.execSQL(
                    "ALTER TABLE subscription_payments ADD COLUMN localReceiptPath TEXT"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE plan_config ADD COLUMN ownerEmail TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE plan_config ADD COLUMN ownerPhone TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE plan_config ADD COLUMN supportWhatsapp TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE plan_config ADD COLUMN supportHours TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE plan_config ADD COLUMN paymentInstructions TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE plan_config ADD COLUMN upiQrNote TEXT NOT NULL DEFAULT 'AutoSaathi Subscription'")
                db.execSQL("ALTER TABLE plan_config ADD COLUMN gstPercent REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE plan_config ADD COLUMN bankAccountName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE plan_config ADD COLUMN bankAccountNo TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE plan_config ADD COLUMN bankIfsc TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE plan_config ADD COLUMN announcementText TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE plan_config ADD COLUMN announcementActive INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE plan_config ADD COLUMN minAppVersionCode INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE plan_config ADD COLUMN maintenanceMode INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE plan_config ADD COLUMN maintenanceMessage TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE plan_config ADD COLUMN privacyPolicyUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE plan_config ADD COLUMN termsUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE plan_config ADD COLUMN referralBonusDays INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE students ADD COLUMN billingCycle TEXT NOT NULL DEFAULT 'calendar'")
                db.execSQL("ALTER TABLE fee_invoices ADD COLUMN periodStart TEXT")
                db.execSQL("ALTER TABLE fee_invoices ADD COLUMN periodEnd TEXT")
                db.execSQL("ALTER TABLE fee_invoices ADD COLUMN dueDate TEXT")

                // Backfill existing calendar invoices with period start, period end, and due date
                db.execSQL(
                    """
                    UPDATE fee_invoices
                    SET periodStart = month || '-01',
                        periodEnd = date(month || '-01', '+1 month', '-1 day'),
                        dueDate = printf('%s-%02d', month,
                            COALESCE(
                                (SELECT MIN(s.dueDay, CAST(strftime('%d', date(fee_invoices.month || '-01', '+1 month', '-1 day')) AS INTEGER))
                                 FROM students s WHERE s.id = fee_invoices.studentId),
                                5
                            )
                        )
                    WHERE periodStart IS NULL
                    """.trimIndent()
                )

                // Replace global receiptNo unique index with per-driver unique (driverId, receiptNo)
                db.execSQL("DROP INDEX IF EXISTS index_payments_receiptNo")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_payments_driverId_receiptNo ON payments (driverId, receiptNo)")
            }
        }

        /**
         * Explicit forward-only migrations array. Never uses fallbackToDestructiveMigration.
         */
        val ALL_MIGRATIONS: Array<Migration> = arrayOf(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5
        )

        @Volatile
        private var instance: SchoolAutoDatabase? = null

        fun getInstance(context: Context): SchoolAutoDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SchoolAutoDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            // Seed default plan_config row only (no fake student/payment data)
                            db.execSQL(
                                """
                                INSERT OR IGNORE INTO plan_config (
                                    id, monthlyPricePaise, trialDays, graceDays, ownerUpiId, ownerName,
                                    ownerEmail, ownerPhone, supportWhatsapp, supportHours,
                                    paymentInstructions, upiQrNote, gstPercent,
                                    bankAccountName, bankAccountNo, bankIfsc,
                                    announcementText, announcementActive,
                                    minAppVersionCode, maintenanceMode, maintenanceMessage,
                                    privacyPolicyUrl, termsUrl, referralBonusDays, updatedAt
                                ) VALUES (
                                    1, 9900, 3, 3, '', 'AutoSaathi',
                                    '', '', '', '',
                                    '', 'AutoSaathi Subscription', 0.0,
                                    '', '', '',
                                    '', 0,
                                    1, 0, '',
                                    '', '', 0, 0
                                )
                                """.trimIndent()
                            )
                        }
                    })
                    .build()
                    .also { instance = it }
            }
        }
    }
}
