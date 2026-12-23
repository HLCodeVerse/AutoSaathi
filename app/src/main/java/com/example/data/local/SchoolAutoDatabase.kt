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
    version = 3,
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

        /**
         * Explicit forward-only migrations array. Never uses fallbackToDestructiveMigration.
         */
        val ALL_MIGRATIONS: Array<Migration> = arrayOf(
            MIGRATION_1_2,
            MIGRATION_2_3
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
                                INSERT OR IGNORE INTO plan_config
                                (id, monthlyPricePaise, trialDays, graceDays, ownerUpiId, ownerName, updatedAt)
                                VALUES (1, 9900, 3, 3, '', 'AutoSaathi', 0)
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
