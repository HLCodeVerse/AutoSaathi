package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface SchoolAutoDao {

    // --- Driver ---
    @Query("SELECT * FROM drivers WHERE id = :driverId AND deletedAt IS NULL LIMIT 1")
    fun observeDriver(driverId: String): Flow<DriverEntity?>

    @Query("SELECT * FROM drivers WHERE id = :driverId LIMIT 1")
    suspend fun getDriver(driverId: String): DriverEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDriver(driver: DriverEntity)

    // --- Schools ---
    @Query("SELECT * FROM schools WHERE driverId = :driverId AND deletedAt IS NULL ORDER BY name ASC")
    fun observeSchools(driverId: String): Flow<List<SchoolEntity>>

    @Query("SELECT * FROM schools WHERE driverId = :driverId ORDER BY name ASC")
    suspend fun getAllSchoolsIncludingDeleted(driverId: String): List<SchoolEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchool(school: SchoolEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchools(schools: List<SchoolEntity>)

    // --- Students ---
    @Query("SELECT * FROM students WHERE driverId = :driverId AND deletedAt IS NULL ORDER BY routeOrder ASC, name ASC")
    fun observeStudents(driverId: String): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students WHERE id = :studentId AND deletedAt IS NULL LIMIT 1")
    fun observeStudent(studentId: String): Flow<StudentEntity?>

    @Query("SELECT * FROM students WHERE id = :studentId LIMIT 1")
    suspend fun getStudentById(studentId: String): StudentEntity?

    @Query("SELECT COUNT(*) FROM students WHERE id = :studentId")
    suspend fun studentExists(studentId: String): Int

    @Query("SELECT * FROM students WHERE driverId = :driverId AND deletedAt IS NULL ORDER BY routeOrder ASC, name ASC")
    suspend fun getActiveAndInactiveStudents(driverId: String): List<StudentEntity>

    @Query("SELECT * FROM students WHERE driverId = :driverId ORDER BY routeOrder ASC, name ASC")
    suspend fun getAllStudentsIncludingDeleted(driverId: String): List<StudentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudent(student: StudentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudents(students: List<StudentEntity>)

    // --- Guardians ---
    @Query("SELECT * FROM guardians WHERE driverId = :driverId AND deletedAt IS NULL")
    fun observeAllGuardians(driverId: String): Flow<List<GuardianEntity>>

    @Query("SELECT * FROM guardians WHERE studentId = :studentId AND deletedAt IS NULL ORDER BY isPrimary DESC, name ASC")
    fun observeGuardiansForStudent(studentId: String): Flow<List<GuardianEntity>>

    @Query("SELECT * FROM guardians WHERE studentId = :studentId AND deletedAt IS NULL ORDER BY isPrimary DESC")
    suspend fun getGuardiansForStudent(studentId: String): List<GuardianEntity>

    @Query("SELECT * FROM guardians WHERE driverId = :driverId")
    suspend fun getAllGuardiansIncludingDeleted(driverId: String): List<GuardianEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGuardian(guardian: GuardianEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGuardians(guardians: List<GuardianEntity>)

    @Query("DELETE FROM guardians WHERE id = :id")
    suspend fun deleteGuardianById(id: String)

    // --- Attendance ---
    @Query("SELECT * FROM attendance WHERE driverId = :driverId AND date = :date AND trip = :trip AND deletedAt IS NULL")
    fun observeAttendanceForTrip(driverId: String, date: String, trip: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE driverId = :driverId AND date = :date AND deletedAt IS NULL")
    fun observeAttendanceForDate(driverId: String, date: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE driverId = :driverId AND date >= :startDate AND date <= :endDate AND deletedAt IS NULL ORDER BY date ASC")
    fun observeAttendanceBetweenDates(driverId: String, startDate: String, endDate: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE driverId = :driverId AND studentId = :studentId AND date LIKE :monthPrefix AND deletedAt IS NULL ORDER BY date ASC")
    fun observeStudentAttendanceForMonth(driverId: String, studentId: String, monthPrefix: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE driverId = :driverId AND studentId = :studentId AND deletedAt IS NULL ORDER BY date DESC, trip ASC")
    fun observeAllStudentAttendance(driverId: String, studentId: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE driverId = :driverId AND date LIKE :monthPrefix AND deletedAt IS NULL")
    suspend fun getAttendanceForMonth(driverId: String, monthPrefix: String): List<AttendanceEntity>

    @Query("SELECT * FROM attendance WHERE studentId = :studentId AND date = :date AND trip = :trip LIMIT 1")
    suspend fun getAttendanceRecord(studentId: String, date: String, trip: String): AttendanceEntity?

    @Query("SELECT * FROM attendance WHERE id = :id LIMIT 1")
    suspend fun getAttendanceById(id: String): AttendanceEntity?

    @Query("SELECT * FROM attendance WHERE driverId = :driverId")
    suspend fun getAllAttendanceIncludingDeleted(driverId: String): List<AttendanceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendance(record: AttendanceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendanceList(records: List<AttendanceEntity>)

    @Query("DELETE FROM attendance WHERE id = :id")
    suspend fun deleteAttendanceById(id: String)

    // --- Holidays ---
    @Query("SELECT * FROM holidays WHERE driverId = :driverId AND deletedAt IS NULL ORDER BY date DESC")
    fun observeHolidays(driverId: String): Flow<List<HolidayEntity>>

    @Query("SELECT * FROM holidays WHERE driverId = :driverId AND date = :date AND deletedAt IS NULL")
    suspend fun getHolidaysForDate(driverId: String, date: String): List<HolidayEntity>

    @Query("SELECT * FROM holidays WHERE driverId = :driverId")
    suspend fun getAllHolidaysIncludingDeleted(driverId: String): List<HolidayEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHoliday(holiday: HolidayEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHolidays(holidays: List<HolidayEntity>)

    // --- Fee Invoices ---
    @Query("SELECT * FROM fee_invoices WHERE driverId = :driverId AND deletedAt IS NULL ORDER BY month DESC")
    fun observeAllInvoices(driverId: String): Flow<List<FeeInvoiceEntity>>

    @Query("SELECT * FROM fee_invoices WHERE driverId = :driverId AND month = :month AND deletedAt IS NULL")
    fun observeInvoicesForMonth(driverId: String, month: String): Flow<List<FeeInvoiceEntity>>

    @Query("SELECT * FROM fee_invoices WHERE driverId = :driverId AND studentId = :studentId AND deletedAt IS NULL ORDER BY month DESC")
    fun observeInvoicesForStudent(driverId: String, studentId: String): Flow<List<FeeInvoiceEntity>>

    @Query("SELECT * FROM fee_invoices WHERE studentId = :studentId AND month = :month AND deletedAt IS NULL LIMIT 1")
    suspend fun getInvoiceForStudentMonth(studentId: String, month: String): FeeInvoiceEntity?

    @Query("SELECT * FROM fee_invoices WHERE id = :id LIMIT 1")
    suspend fun getInvoiceById(id: String): FeeInvoiceEntity?

    @Query("SELECT * FROM fee_invoices WHERE driverId = :driverId AND deletedAt IS NULL")
    suspend fun getAllInvoices(driverId: String): List<FeeInvoiceEntity>

    @Query("SELECT * FROM fee_invoices WHERE driverId = :driverId")
    suspend fun getAllInvoicesIncludingDeleted(driverId: String): List<FeeInvoiceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInvoice(invoice: FeeInvoiceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInvoices(invoices: List<FeeInvoiceEntity>)

    // --- Payments ---
    @Query("SELECT * FROM payments WHERE driverId = :driverId AND deletedAt IS NULL ORDER BY paidOn DESC, createdAt DESC")
    fun observeAllPayments(driverId: String): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE id = :id LIMIT 1")
    suspend fun getPaymentById(id: String): PaymentEntity?

    @Query("SELECT * FROM payments WHERE driverId = :driverId AND deletedAt IS NULL")
    suspend fun getAllPayments(driverId: String): List<PaymentEntity>

    @Query("SELECT * FROM payments WHERE driverId = :driverId")
    suspend fun getAllPaymentsIncludingDeleted(driverId: String): List<PaymentEntity>

    @Query("SELECT COUNT(*) FROM payments WHERE driverId = :driverId")
    suspend fun countPayments(driverId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayment(payment: PaymentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayments(payments: List<PaymentEntity>)

    // --- Expenses ---
    @Query("SELECT * FROM expenses WHERE driverId = :driverId AND deletedAt IS NULL ORDER BY date DESC, createdAt DESC")
    fun observeExpenses(driverId: String): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    suspend fun getExpenseById(id: String): ExpenseEntity?

    @Query("SELECT * FROM expenses WHERE driverId = :driverId")
    suspend fun getAllExpensesIncludingDeleted(driverId: String): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpense(expense: ExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpenses(expenses: List<ExpenseEntity>)

    // --- Message Logs ---
    @Query("SELECT * FROM message_log WHERE driverId = :driverId AND deletedAt IS NULL ORDER BY openedAt DESC")
    fun observeMessageLogs(driverId: String): Flow<List<MessageLogEntity>>

    @Query("SELECT * FROM message_log WHERE driverId = :driverId")
    suspend fun getAllMessageLogsIncludingDeleted(driverId: String): List<MessageLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessageLog(log: MessageLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessageLogs(logs: List<MessageLogEntity>)

    // --- Templates ---
    @Query("SELECT * FROM message_templates WHERE driverId = :driverId AND deletedAt IS NULL")
    fun observeTemplates(driverId: String): Flow<List<MessageTemplateEntity>>

    @Query("SELECT * FROM message_templates WHERE driverId = :driverId AND type = :type AND language = :language AND deletedAt IS NULL LIMIT 1")
    suspend fun getTemplate(driverId: String, type: String, language: String): MessageTemplateEntity?

    @Query("SELECT * FROM message_templates WHERE driverId = :driverId")
    suspend fun getAllTemplatesIncludingDeleted(driverId: String): List<MessageTemplateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplate(template: MessageTemplateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplates(templates: List<MessageTemplateEntity>)

    // --- Sync Outbox ---
    @Query("SELECT * FROM sync_outbox ORDER BY localId ASC")
    suspend fun getAllOutboxItems(): List<SyncOutboxEntity>

    @Query("SELECT * FROM sync_outbox WHERE nextAttemptAtMs <= :nowMs ORDER BY localId ASC LIMIT :limit")
    suspend fun getReadyOutboxItems(nowMs: Long, limit: Int = 50): List<SyncOutboxEntity>

    @Query("SELECT COUNT(*) FROM sync_outbox")
    fun observeOutboxCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sync_outbox")
    suspend fun countOutbox(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueueOutbox(item: SyncOutboxEntity): Long

    @Query("DELETE FROM sync_outbox WHERE localId = :localId")
    suspend fun deleteOutboxItem(localId: Long)

    @Query("DELETE FROM sync_outbox WHERE entityType = :entityType AND entityId = :entityId")
    suspend fun deleteOutboxForEntity(entityType: String, entityId: String)

    @Query("DELETE FROM message_log WHERE id = :id")
    suspend fun deleteMessageLogById(id: String)

    @Query("SELECT COUNT(*) FROM sync_outbox WHERE entityType = 'students' AND entityId = :studentId")
    suspend fun countStudentOutbox(studentId: String): Int

    @Query("UPDATE sync_outbox SET nextAttemptAtMs = 0, retryCount = 0, lastError = NULL WHERE entityType = 'students' AND entityId = :studentId")
    suspend fun resetStudentOutboxBackoff(studentId: String)

    @Query("UPDATE sync_outbox SET retryCount = :retryCount, nextAttemptAtMs = :nextAttemptAtMs, lastError = :lastError WHERE localId = :localId")
    suspend fun updateOutboxRetry(localId: Long, retryCount: Int, nextAttemptAtMs: Long, lastError: String?)

    // --- Sync Conflicts ---
    @Query("SELECT * FROM sync_conflicts WHERE resolved = 0 ORDER BY detectedAtMs DESC")
    fun observeUnresolvedConflicts(): Flow<List<SyncConflictEntity>>

    @Query("SELECT COUNT(*) FROM sync_conflicts WHERE resolved = 0")
    fun observeUnresolvedConflictCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConflict(conflict: SyncConflictEntity)

    @Query("UPDATE sync_conflicts SET resolved = 1 WHERE id = :id")
    suspend fun markConflictResolved(id: String)

    // --- Subscription ---
    @Query("SELECT * FROM plan_config WHERE id = 1 LIMIT 1")
    fun observePlanConfig(): Flow<PlanConfigEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlanConfig(config: PlanConfigEntity)

    @Query("SELECT * FROM subscriptions WHERE driverId = :driverId LIMIT 1")
    fun observeSubscription(driverId: String): Flow<SubscriptionEntity?>

    @Query("SELECT * FROM subscriptions WHERE driverId = :driverId LIMIT 1")
    suspend fun getSubscription(driverId: String): SubscriptionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubscription(sub: SubscriptionEntity)

    @Query("SELECT * FROM subscription_payments WHERE driverId = :driverId ORDER BY submittedAtMs DESC")
    fun observeSubscriptionPayments(driverId: String): Flow<List<SubscriptionPaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubscriptionPayment(payment: SubscriptionPaymentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubscriptionPayments(payments: List<SubscriptionPaymentEntity>)

    // --- Atomic Outbox-Paired Writes ---
    @Transaction
    suspend fun saveDriverWithOutbox(driver: DriverEntity, outbox: SyncOutboxEntity) {
        upsertDriver(driver)
        enqueueOutbox(outbox)
    }

    @Transaction
    suspend fun saveSchoolWithOutbox(school: SchoolEntity, outbox: SyncOutboxEntity) {
        upsertSchool(school)
        enqueueOutbox(outbox)
    }

    @Transaction
    suspend fun saveStudentWithOutbox(
        student: StudentEntity,
        studentOutbox: SyncOutboxEntity,
        guardians: List<GuardianEntity>,
        guardianOutboxes: List<SyncOutboxEntity>
    ) {
        upsertStudent(student)
        enqueueOutbox(studentOutbox)
        if (guardians.isNotEmpty()) upsertGuardians(guardians)
        guardianOutboxes.forEach { enqueueOutbox(it) }
    }

    @Transaction
    suspend fun saveGuardianWithOutbox(guardian: GuardianEntity, outbox: SyncOutboxEntity) {
        upsertGuardians(listOf(guardian))
        enqueueOutbox(outbox)
    }

    @Transaction
    suspend fun saveAttendanceWithOutbox(record: AttendanceEntity, outbox: SyncOutboxEntity) {
        upsertAttendance(record)
        enqueueOutbox(outbox)
    }

    @Transaction
    suspend fun saveAttendanceBatchWithOutbox(records: List<AttendanceEntity>, outboxes: List<SyncOutboxEntity>) {
        upsertAttendanceList(records)
        outboxes.forEach { enqueueOutbox(it) }
    }

    @Transaction
    suspend fun saveHolidayWithOutbox(holiday: HolidayEntity, outbox: SyncOutboxEntity) {
        upsertHoliday(holiday)
        enqueueOutbox(outbox)
    }

    @Transaction
    suspend fun saveInvoiceWithOutbox(invoice: FeeInvoiceEntity, outbox: SyncOutboxEntity) {
        upsertInvoice(invoice)
        enqueueOutbox(outbox)
    }

    @Transaction
    suspend fun saveInvoicesBatchWithOutbox(invoices: List<FeeInvoiceEntity>, outboxes: List<SyncOutboxEntity>) {
        upsertInvoices(invoices)
        outboxes.forEach { enqueueOutbox(it) }
    }

    @Transaction
    suspend fun savePaymentWithOutbox(payment: PaymentEntity, outbox: SyncOutboxEntity) {
        upsertPayment(payment)
        enqueueOutbox(outbox)
    }

    @Transaction
    suspend fun saveExpenseWithOutbox(expense: ExpenseEntity, outbox: SyncOutboxEntity) {
        upsertExpense(expense)
        enqueueOutbox(outbox)
    }

    @Transaction
    suspend fun saveMessageLogWithOutbox(log: MessageLogEntity, outbox: SyncOutboxEntity) {
        upsertMessageLog(log)
        enqueueOutbox(outbox)
    }

    @Transaction
    suspend fun saveTemplateWithOutbox(template: MessageTemplateEntity, outbox: SyncOutboxEntity) {
        upsertTemplate(template)
        enqueueOutbox(outbox)
    }

    // --- Wipe Local Data (Delete Account Data / Logout switch) ---
    @Transaction
    suspend fun clearDriverData(driverId: String) {
        clearPayments(driverId)
        clearInvoices(driverId)
        clearAttendance(driverId)
        clearHolidays(driverId)
        clearGuardians(driverId)
        clearStudents(driverId)
        clearSchools(driverId)
        clearExpenses(driverId)
        clearMessageLogs(driverId)
        clearTemplates(driverId)
        clearDriverRow(driverId)
        clearOutbox()
        clearConflicts()
        clearSubscription(driverId)
        clearSubscriptionPayments(driverId)
    }

    @Query("DELETE FROM payments WHERE driverId = :driverId")
    suspend fun clearPayments(driverId: String)
    @Query("DELETE FROM fee_invoices WHERE driverId = :driverId")
    suspend fun clearInvoices(driverId: String)
    @Query("DELETE FROM attendance WHERE driverId = :driverId")
    suspend fun clearAttendance(driverId: String)
    @Query("DELETE FROM holidays WHERE driverId = :driverId")
    suspend fun clearHolidays(driverId: String)
    @Query("DELETE FROM guardians WHERE driverId = :driverId")
    suspend fun clearGuardians(driverId: String)
    @Query("DELETE FROM students WHERE driverId = :driverId")
    suspend fun clearStudents(driverId: String)
    @Query("DELETE FROM schools WHERE driverId = :driverId")
    suspend fun clearSchools(driverId: String)
    @Query("DELETE FROM expenses WHERE driverId = :driverId")
    suspend fun clearExpenses(driverId: String)
    @Query("DELETE FROM message_log WHERE driverId = :driverId")
    suspend fun clearMessageLogs(driverId: String)
    @Query("DELETE FROM message_templates WHERE driverId = :driverId")
    suspend fun clearTemplates(driverId: String)
    @Query("DELETE FROM drivers WHERE id = :driverId")
    suspend fun clearDriverRow(driverId: String)
    @Query("DELETE FROM sync_outbox")
    suspend fun clearOutbox()
    @Query("DELETE FROM sync_conflicts")
    suspend fun clearConflicts()
    @Query("DELETE FROM subscriptions WHERE driverId = :driverId")
    suspend fun clearSubscription(driverId: String)
    @Query("DELETE FROM subscription_payments WHERE driverId = :driverId")
    suspend fun clearSubscriptionPayments(driverId: String)
}
