package com.example.data.local

import com.example.data.remote.SupabaseClientProvider
import com.example.data.remote.toEntity
import com.example.data.remote.toRemote
import com.example.domain.AppLanguage
import com.example.domain.AttendanceStatus
import com.example.domain.BackupAttendance
import com.example.domain.BackupExpense
import com.example.domain.BackupGuardian
import com.example.domain.BackupHoliday
import com.example.domain.BackupInvoice
import com.example.domain.BackupMessageLog
import com.example.domain.BackupPayload
import com.example.domain.BackupPayment
import com.example.domain.BackupSchool
import com.example.domain.BackupStudent
import com.example.domain.BackupTemplate
import com.example.domain.BillingCycleMode
import com.example.domain.ExpenseCategory
import com.example.domain.InvoiceEngine
import com.example.domain.MessageChannel
import com.example.domain.MoneyAndDates
import com.example.domain.PaymentMode
import com.example.domain.TemplateFormatter
import com.example.domain.TemplateType
import com.example.domain.TripType
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString

class SchoolAutoRepository(
    private val dao: SchoolAutoDao,
    private val prefs: AppPreferences
) {
    private val json = SupabaseClientProvider.json

    // --- Reactive Observations ---
    fun observeDriver(driverId: String): Flow<DriverEntity?> = dao.observeDriver(driverId)
    fun observeSchools(driverId: String): Flow<List<SchoolEntity>> = dao.observeSchools(driverId)
    fun observeStudents(driverId: String): Flow<List<StudentEntity>> = dao.observeStudents(driverId)
    fun observeStudent(studentId: String): Flow<StudentEntity?> = dao.observeStudent(studentId)
    fun observeAllGuardians(driverId: String): Flow<List<GuardianEntity>> = dao.observeAllGuardians(driverId)
    fun observeGuardiansForStudent(studentId: String): Flow<List<GuardianEntity>> = dao.observeGuardiansForStudent(studentId)
    fun observeAttendanceForTrip(driverId: String, date: String, trip: TripType): Flow<List<AttendanceEntity>> =
        dao.observeAttendanceForTrip(driverId, date, trip.code)
    fun observeAttendanceForDate(driverId: String, date: String): Flow<List<AttendanceEntity>> =
        dao.observeAttendanceForDate(driverId, date)
    fun observeAttendanceBetweenDates(driverId: String, startDate: String, endDate: String): Flow<List<AttendanceEntity>> =
        dao.observeAttendanceBetweenDates(driverId, startDate, endDate)
    fun observeStudentAttendanceForMonth(driverId: String, studentId: String, monthIso: String): Flow<List<AttendanceEntity>> =
        dao.observeStudentAttendanceForMonth(driverId, studentId, "$monthIso%")
    fun observeAllStudentAttendance(driverId: String, studentId: String): Flow<List<AttendanceEntity>> =
        dao.observeAllStudentAttendance(driverId, studentId)
    fun observeHolidays(driverId: String): Flow<List<HolidayEntity>> = dao.observeHolidays(driverId)
    fun observeAllInvoices(driverId: String): Flow<List<FeeInvoiceEntity>> = dao.observeAllInvoices(driverId)
    fun observeInvoicesForMonth(driverId: String, month: String): Flow<List<FeeInvoiceEntity>> =
        dao.observeInvoicesForMonth(driverId, month)
    fun observeInvoicesForStudent(driverId: String, studentId: String): Flow<List<FeeInvoiceEntity>> =
        dao.observeInvoicesForStudent(driverId, studentId)
    fun observeAllPayments(driverId: String): Flow<List<PaymentEntity>> = dao.observeAllPayments(driverId)
    fun observeExpenses(driverId: String): Flow<List<ExpenseEntity>> = dao.observeExpenses(driverId)
    fun observeMessageLogs(driverId: String): Flow<List<MessageLogEntity>> = dao.observeMessageLogs(driverId)
    fun observeTemplates(driverId: String): Flow<List<MessageTemplateEntity>> = dao.observeTemplates(driverId)
    fun observeOutboxCount(): Flow<Int> = dao.observeOutboxCount()
    fun observeUnresolvedConflicts(): Flow<List<SyncConflictEntity>> = dao.observeUnresolvedConflicts()
    fun observeUnresolvedConflictCount(): Flow<Int> = dao.observeUnresolvedConflictCount()
    fun observePlanConfig(): Flow<PlanConfigEntity?> = dao.observePlanConfig()
    fun observeSubscription(driverId: String): Flow<SubscriptionEntity?> = dao.observeSubscription(driverId)
    suspend fun getSubscription(driverId: String): SubscriptionEntity? = dao.getSubscription(driverId)
    fun observeSubscriptionPayments(driverId: String): Flow<List<SubscriptionPaymentEntity>> =
        dao.observeSubscriptionPayments(driverId)

    // --- Driver Profile ---
    suspend fun saveDriverProfile(
        driverId: String,
        name: String,
        phone: String,
        vehicleNo: String,
        upiId: String,
        language: AppLanguage
    ) {
        val now = MoneyAndDates.nowMs()
        val existing = dao.getDriver(driverId)
        val entity = DriverEntity(
            id = driverId,
            name = name.trim(),
            phone = phone.trim(),
            vehicleNo = vehicleNo.trim().uppercase(),
            upiId = upiId.trim(),
            language = language.code,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
            deletedAt = null,
            version = existing?.version ?: 1
        )
        val outbox = SyncOutboxEntity(
            entityType = "drivers",
            entityId = entity.id,
            operation = "upsert",
            payloadJson = json.encodeToString(entity.toRemote()),
            expectedVersion = existing?.version ?: 0,
            createdAtMs = now
        )
        dao.saveDriverWithOutbox(entity, outbox)
    }

    // --- Schools ---
    suspend fun saveSchool(driverId: String, name: String, address: String, existing: SchoolEntity? = null): SchoolEntity {
        val now = MoneyAndDates.nowMs()
        val entity = SchoolEntity(
            id = existing?.id ?: MoneyAndDates.newId(),
            driverId = driverId,
            name = name.trim(),
            address = address.trim(),
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
            deletedAt = null,
            version = existing?.version ?: 1
        )
        val outbox = SyncOutboxEntity(
            entityType = "schools",
            entityId = entity.id,
            operation = "upsert",
            payloadJson = json.encodeToString(entity.toRemote()),
            expectedVersion = existing?.version ?: 0,
            createdAtMs = now
        )
        dao.saveSchoolWithOutbox(entity, outbox)
        return entity
    }

    suspend fun deleteSchool(school: SchoolEntity) {
        val now = MoneyAndDates.nowMs()
        val softDeleted = school.copy(deletedAt = now, updatedAt = now)
        dao.saveSchoolWithOutbox(
            softDeleted,
            SyncOutboxEntity(
                entityType = "schools",
                entityId = school.id,
                operation = "delete",
                payloadJson = json.encodeToString(softDeleted.toRemote()),
                expectedVersion = school.version,
                createdAtMs = now
            )
        )
    }

    // --- Students & Guardians ---
    suspend fun saveStudentWithPrimaryGuardian(
        driverId: String,
        existingStudent: StudentEntity?,
        name: String,
        studentClass: String,
        schoolId: String?,
        photoPath: String?,
        pickupPoint: String,
        dropPoint: String,
        routeOrder: Int,
        monthlyFeePaise: Long,
        dueDay: Int,
        joinDate: String,
        leaveDate: String?,
        notes: String,
        guardianName: String,
        guardianRelation: String,
        guardianPhone: String,
        guardianWhatsapp: String,
        billingCycle: BillingCycleMode = BillingCycleMode.CALENDAR_MONTH
    ): StudentEntity {
        val now = MoneyAndDates.nowMs()
        val studentId = existingStudent?.id ?: MoneyAndDates.newId()
        val student = StudentEntity(
            id = studentId,
            driverId = driverId,
            name = name.trim(),
            studentClass = studentClass.trim(),
            schoolId = schoolId?.takeIf { it.isNotBlank() },
            photoPath = photoPath ?: existingStudent?.photoPath,
            pickupPoint = pickupPoint.trim(),
            dropPoint = dropPoint.trim(),
            routeOrder = routeOrder.coerceAtLeast(1),
            monthlyFeePaise = monthlyFeePaise.coerceAtLeast(0L),
            dueDay = dueDay.coerceIn(1, 28),
            joinDate = joinDate,
            leaveDate = leaveDate?.takeIf { it.isNotBlank() },
            active = existingStudent?.active ?: true,
            notes = notes.trim(),
            createdAt = existingStudent?.createdAt ?: now,
            updatedAt = now,
            deletedAt = null,
            version = existingStudent?.version ?: 1,
            billingCycle = billingCycle.code
        )
        val studentOutbox = SyncOutboxEntity(
            entityType = "students",
            entityId = student.id,
            operation = "upsert",
            payloadJson = json.encodeToString(student.toRemote()),
            expectedVersion = existingStudent?.version ?: 0,
            createdAtMs = now
        )

        val guardians = mutableListOf<GuardianEntity>()
        val guardianOutboxes = mutableListOf<SyncOutboxEntity>()
        if (guardianPhone.isNotBlank() || guardianName.isNotBlank()) {
            val existingPrimary = dao.getGuardiansForStudent(studentId).firstOrNull { it.isPrimary }
            val g = GuardianEntity(
                id = existingPrimary?.id ?: MoneyAndDates.newId(),
                driverId = driverId,
                studentId = studentId,
                name = guardianName.trim().ifBlank { "Parent" },
                relation = guardianRelation.trim().ifBlank { "Parent" },
                phone = guardianPhone.trim(),
                whatsappNumber = guardianWhatsapp.trim().ifBlank { guardianPhone.trim() },
                isPrimary = true,
                createdAt = existingPrimary?.createdAt ?: now,
                updatedAt = now,
                deletedAt = null,
                version = existingPrimary?.version ?: 1
            )
            guardians.add(g)
            guardianOutboxes.add(
                SyncOutboxEntity(
                    entityType = "guardians",
                    entityId = g.id,
                    operation = "upsert",
                    payloadJson = json.encodeToString(g.toRemote()),
                    expectedVersion = existingPrimary?.version ?: 0,
                    createdAtMs = now
                )
            )
        }

        dao.saveStudentWithOutbox(student, studentOutbox, guardians, guardianOutboxes)
        return student
    }

    suspend fun setStudentActive(student: StudentEntity, active: Boolean) {
        val now = MoneyAndDates.nowMs()
        val updated = student.copy(
            active = active,
            leaveDate = if (!active && student.leaveDate.isNullOrBlank()) MoneyAndDates.todayIso() else if (active) null else student.leaveDate,
            updatedAt = now
        )
        dao.saveStudentWithOutbox(
            updated,
            SyncOutboxEntity(
                entityType = "students",
                entityId = updated.id,
                operation = "upsert",
                payloadJson = json.encodeToString(updated.toRemote()),
                expectedVersion = student.version,
                createdAtMs = now
            ),
            emptyList(),
            emptyList()
        )
    }

    suspend fun softDeleteStudent(student: StudentEntity) {
        val now = MoneyAndDates.nowMs()
        val updated = student.copy(active = false, deletedAt = now, updatedAt = now)
        dao.saveStudentWithOutbox(
            updated,
            SyncOutboxEntity(
                entityType = "students",
                entityId = updated.id,
                operation = "delete",
                payloadJson = json.encodeToString(updated.toRemote()),
                expectedVersion = student.version,
                createdAtMs = now
            ),
            emptyList(),
            emptyList()
        )
    }

    suspend fun saveGuardian(
        driverId: String,
        studentId: String,
        name: String,
        relation: String,
        phone: String,
        whatsappNumber: String,
        isPrimary: Boolean = false,
        existing: GuardianEntity? = null
    ): GuardianEntity {
        val now = MoneyAndDates.nowMs()
        val cleanPhone = phone.trim()
        val entity = GuardianEntity(
            id = existing?.id ?: MoneyAndDates.newId(),
            driverId = driverId,
            studentId = studentId,
            name = name.trim().ifBlank { "Parent" },
            relation = relation.trim().ifBlank { "Parent" },
            phone = cleanPhone,
            whatsappNumber = whatsappNumber.trim().ifBlank { cleanPhone },
            isPrimary = isPrimary,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
            deletedAt = null,
            version = existing?.version ?: 1
        )
        dao.saveGuardianWithOutbox(
            entity,
            SyncOutboxEntity(
                entityType = "guardians",
                entityId = entity.id,
                operation = "upsert",
                payloadJson = json.encodeToString(entity.toRemote()),
                expectedVersion = existing?.version ?: 0,
                createdAtMs = now
            )
        )
        return entity
    }

    suspend fun softDeleteGuardian(guardian: GuardianEntity) {
        val now = MoneyAndDates.nowMs()
        val deleted = guardian.copy(deletedAt = now, updatedAt = now)
        dao.saveGuardianWithOutbox(
            deleted,
            SyncOutboxEntity(
                entityType = "guardians",
                entityId = deleted.id,
                operation = "delete",
                payloadJson = json.encodeToString(deleted.toRemote()),
                expectedVersion = guardian.version,
                createdAtMs = now
            )
        )
    }

    // --- Attendance ---
    suspend fun markAttendance(
        driverId: String,
        studentId: String,
        date: String,
        trip: TripType,
        status: AttendanceStatus
    ): AttendanceEntity? {
        val now = MoneyAndDates.nowMs()
        val existing = dao.getAttendanceRecord(studentId, date, trip.code)
        val record = AttendanceEntity(
            id = existing?.id ?: MoneyAndDates.newId(),
            driverId = driverId,
            studentId = studentId,
            date = date,
            trip = trip.code,
            status = status.code,
            markedAt = now,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
            deletedAt = null,
            version = existing?.version ?: 1
        )
        dao.saveAttendanceWithOutbox(
            record,
            SyncOutboxEntity(
                entityType = "attendance",
                entityId = record.id,
                operation = "upsert",
                payloadJson = json.encodeToString(record.toRemote()),
                expectedVersion = existing?.version ?: 0,
                createdAtMs = now
            )
        )
        return existing
    }

    suspend fun restoreAttendanceSnapshot(snapshot: AttendanceEntity?, driverId: String, studentId: String, date: String, trip: TripType) {
        val now = MoneyAndDates.nowMs()
        if (snapshot != null) {
            val restored = snapshot.copy(updatedAt = now)
            dao.saveAttendanceWithOutbox(
                restored,
                SyncOutboxEntity(
                    entityType = "attendance",
                    entityId = restored.id,
                    operation = "upsert",
                    payloadJson = json.encodeToString(restored.toRemote()),
                    expectedVersion = restored.version,
                    createdAtMs = now
                )
            )
        } else {
            val current = dao.getAttendanceRecord(studentId, date, trip.code) ?: return
            val deleted = current.copy(deletedAt = now, updatedAt = now)
            dao.saveAttendanceWithOutbox(
                deleted,
                SyncOutboxEntity(
                    entityType = "attendance",
                    entityId = deleted.id,
                    operation = "delete",
                    payloadJson = json.encodeToString(deleted.toRemote()),
                    expectedVersion = current.version,
                    createdAtMs = now
                )
            )
        }
    }

    suspend fun markAllPresent(driverId: String, studentIds: List<String>, date: String, trip: TripType): Int {
        if (studentIds.isEmpty()) return 0
        val now = MoneyAndDates.nowMs()
        val records = mutableListOf<AttendanceEntity>()
        val outboxes = mutableListOf<SyncOutboxEntity>()
        studentIds.forEach { sid ->
            val existing = dao.getAttendanceRecord(sid, date, trip.code)
            val rec = AttendanceEntity(
                id = existing?.id ?: MoneyAndDates.newId(),
                driverId = driverId,
                studentId = sid,
                date = date,
                trip = trip.code,
                status = AttendanceStatus.PRESENT.code,
                markedAt = now,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
                deletedAt = null,
                version = existing?.version ?: 1
            )
            records.add(rec)
            outboxes.add(
                SyncOutboxEntity(
                    entityType = "attendance",
                    entityId = rec.id,
                    operation = "upsert",
                    payloadJson = json.encodeToString(rec.toRemote()),
                    expectedVersion = existing?.version ?: 0,
                    createdAtMs = now
                )
            )
        }
        dao.saveAttendanceBatchWithOutbox(records, outboxes)
        return records.size
    }

    // --- Holidays ---
    suspend fun addHoliday(driverId: String, date: String, reason: String, schoolId: String?) {
        val now = MoneyAndDates.nowMs()
        val entity = HolidayEntity(
            id = MoneyAndDates.newId(),
            driverId = driverId,
            date = date,
            reason = reason.trim(),
            schoolId = schoolId?.takeIf { it.isNotBlank() },
            createdAt = now,
            updatedAt = now,
            deletedAt = null,
            version = 1
        )
        dao.saveHolidayWithOutbox(
            entity,
            SyncOutboxEntity(
                entityType = "holidays",
                entityId = entity.id,
                operation = "upsert",
                payloadJson = json.encodeToString(entity.toRemote()),
                expectedVersion = 0,
                createdAtMs = now
            )
        )
    }

    suspend fun removeHoliday(holiday: HolidayEntity) {
        val now = MoneyAndDates.nowMs()
        val deleted = holiday.copy(deletedAt = now, updatedAt = now)
        dao.saveHolidayWithOutbox(
            deleted,
            SyncOutboxEntity(
                entityType = "holidays",
                entityId = deleted.id,
                operation = "delete",
                payloadJson = json.encodeToString(deleted.toRemote()),
                expectedVersion = holiday.version,
                createdAtMs = now
            )
        )
    }

    // --- Invoices & Payments ---
    suspend fun generateMonthlyInvoices(
        driverId: String,
        monthIso: String,
        billingModeResolver: (String) -> BillingCycleMode = { BillingCycleMode.CALENDAR_MONTH }
    ): Int {
        val students = dao.getActiveAndInactiveStudents(driverId)
        val now = MoneyAndDates.nowMs()
        val newInvoices = mutableListOf<FeeInvoiceEntity>()
        val newOutboxes = mutableListOf<SyncOutboxEntity>()
        students.forEach { s ->
            if (!InvoiceEngine.isStudentBillableForMonth(s.active, s.joinDate, s.leaveDate, monthIso)) {
                return@forEach
            }
            val existing = dao.getInvoiceForStudentMonth(s.id, monthIso)
            if (existing != null) return@forEach // Idempotent: never duplicate
            val mode = billingModeResolver(s.id)
            val cycle = InvoiceEngine.computeBillingCycle(monthIso, s.joinDate, mode, s.dueDay)
            val amount = InvoiceEngine.computeDueAmountForModePaise(
                monthlyFeePaise = s.monthlyFeePaise,
                monthIso = monthIso,
                joinDateIso = s.joinDate,
                leaveDateIso = s.leaveDate,
                mode = mode
            )
            if (amount <= 0L) return@forEach
            val note = if (mode == BillingCycleMode.REGISTRATION_DATE) "Cycle ${cycle.label}" else ""
            val invoice = FeeInvoiceEntity(
                id = MoneyAndDates.newId(),
                driverId = driverId,
                studentId = s.id,
                month = monthIso,
                amountPaise = amount,
                discountPaise = 0L,
                note = note,
                createdAt = now,
                updatedAt = now,
                deletedAt = null,
                version = 1,
                periodStart = cycle.startDate.toString(),
                periodEnd = cycle.endDate.toString(),
                dueDate = cycle.dueDate.toString()
            )
            newInvoices.add(invoice)
            newOutboxes.add(
                SyncOutboxEntity(
                    entityType = "fee_invoices",
                    entityId = invoice.id,
                    operation = "upsert",
                    payloadJson = json.encodeToString(invoice.toRemote()),
                    expectedVersion = 0,
                    createdAtMs = now
                )
            )
        }
        if (newInvoices.isNotEmpty()) {
            dao.saveInvoicesBatchWithOutbox(newInvoices, newOutboxes)
        }
        return newInvoices.size
    }

    suspend fun updateInvoiceOverride(invoice: FeeInvoiceEntity, amountPaise: Long, discountPaise: Long, note: String) {
        val now = MoneyAndDates.nowMs()
        val updated = invoice.copy(
            amountPaise = amountPaise.coerceAtLeast(0L),
            discountPaise = discountPaise.coerceAtLeast(0L),
            note = note.trim(),
            updatedAt = now
        )
        dao.saveInvoiceWithOutbox(
            updated,
            SyncOutboxEntity(
                entityType = "fee_invoices",
                entityId = updated.id,
                operation = "upsert",
                payloadJson = json.encodeToString(updated.toRemote()),
                expectedVersion = invoice.version,
                createdAtMs = now
            )
        )
    }

    suspend fun softDeleteInvoice(invoice: FeeInvoiceEntity) {
        val now = MoneyAndDates.nowMs()
        val deleted = invoice.copy(deletedAt = now, updatedAt = now)
        dao.saveInvoiceWithOutbox(
            deleted,
            SyncOutboxEntity(
                entityType = "fee_invoices",
                entityId = deleted.id,
                operation = "delete",
                payloadJson = json.encodeToString(deleted.toRemote()),
                expectedVersion = invoice.version,
                createdAtMs = now
            )
        )
    }

    suspend fun recordPayment(
        driverId: String,
        invoiceId: String,
        monthIso: String,
        amountPaise: Long,
        mode: PaymentMode,
        paidOn: String,
        note: String,
        existingPayment: PaymentEntity? = null
    ): PaymentEntity {
        val now = MoneyAndDates.nowMs()
        val id = existingPayment?.id ?: MoneyAndDates.newId()
        val receiptNo = existingPayment?.receiptNo ?: run {
            val seq = dao.countPayments(driverId) + 1
            InvoiceEngine.generateReceiptNumber(monthIso, seq, id)
        }
        val payment = PaymentEntity(
            id = id,
            driverId = driverId,
            invoiceId = invoiceId,
            amountPaise = amountPaise.coerceAtLeast(1L),
            mode = mode.code,
            paidOn = paidOn,
            receiptNo = receiptNo,
            note = note.trim(),
            createdAt = existingPayment?.createdAt ?: now,
            updatedAt = now,
            deletedAt = null,
            version = existingPayment?.version ?: 1
        )
        dao.savePaymentWithOutbox(
            payment,
            SyncOutboxEntity(
                entityType = "payments",
                entityId = payment.id,
                operation = "upsert",
                payloadJson = json.encodeToString(payment.toRemote()),
                expectedVersion = existingPayment?.version ?: 0,
                createdAtMs = now
            )
        )
        return payment
    }

    suspend fun softDeletePayment(payment: PaymentEntity) {
        val now = MoneyAndDates.nowMs()
        val deleted = payment.copy(deletedAt = now, updatedAt = now)
        dao.savePaymentWithOutbox(
            deleted,
            SyncOutboxEntity(
                entityType = "payments",
                entityId = deleted.id,
                operation = "delete",
                payloadJson = json.encodeToString(deleted.toRemote()),
                expectedVersion = payment.version,
                createdAtMs = now
            )
        )
    }

    // --- Expenses ---
    suspend fun saveExpense(
        driverId: String,
        date: String,
        category: ExpenseCategory,
        amountPaise: Long,
        note: String,
        existing: ExpenseEntity? = null
    ) {
        val now = MoneyAndDates.nowMs()
        val entity = ExpenseEntity(
            id = existing?.id ?: MoneyAndDates.newId(),
            driverId = driverId,
            date = date,
            category = category.code,
            amountPaise = amountPaise.coerceAtLeast(0L),
            note = note.trim(),
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
            deletedAt = null,
            version = existing?.version ?: 1
        )
        dao.saveExpenseWithOutbox(
            entity,
            SyncOutboxEntity(
                entityType = "expenses",
                entityId = entity.id,
                operation = "upsert",
                payloadJson = json.encodeToString(entity.toRemote()),
                expectedVersion = existing?.version ?: 0,
                createdAtMs = now
            )
        )
    }

    suspend fun softDeleteExpense(expense: ExpenseEntity) {
        val now = MoneyAndDates.nowMs()
        val deleted = expense.copy(deletedAt = now, updatedAt = now)
        dao.saveExpenseWithOutbox(
            deleted,
            SyncOutboxEntity(
                entityType = "expenses",
                entityId = deleted.id,
                operation = "delete",
                payloadJson = json.encodeToString(deleted.toRemote()),
                expectedVersion = expense.version,
                createdAtMs = now
            )
        )
    }

    // --- Message Logs & Templates ---
    suspend fun logOpenedMessage(
        driverId: String,
        studentId: String,
        type: TemplateType,
        channel: MessageChannel,
        text: String
    ) {
        val now = MoneyAndDates.nowMs()
        val log = MessageLogEntity(
            id = MoneyAndDates.newId(),
            driverId = driverId,
            studentId = studentId,
            type = type.code,
            channel = channel.code,
            text = text,
            openedAt = now,
            createdAt = now,
            updatedAt = now,
            deletedAt = null,
            version = 1
        )
        dao.saveMessageLogWithOutbox(
            log,
            SyncOutboxEntity(
                entityType = "message_log",
                entityId = log.id,
                operation = "upsert",
                payloadJson = json.encodeToString(log.toRemote()),
                expectedVersion = 0,
                createdAtMs = now
            )
        )
    }

    suspend fun getTemplateText(driverId: String, type: TemplateType, language: AppLanguage): String {
        return dao.getTemplate(driverId, type.code, language.code)?.body
            ?.takeIf { it.isNotBlank() }
            ?: TemplateFormatter.defaultTemplate(type, language)
    }

    suspend fun saveTemplate(driverId: String, type: TemplateType, language: AppLanguage, body: String) {
        val now = MoneyAndDates.nowMs()
        val existing = dao.getTemplate(driverId, type.code, language.code)
        val entity = MessageTemplateEntity(
            id = existing?.id ?: MoneyAndDates.newId(),
            driverId = driverId,
            type = type.code,
            language = language.code,
            body = body.trim(),
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
            deletedAt = null,
            version = existing?.version ?: 1
        )
        dao.saveTemplateWithOutbox(
            entity,
            SyncOutboxEntity(
                entityType = "message_templates",
                entityId = entity.id,
                operation = "upsert",
                payloadJson = json.encodeToString(entity.toRemote()),
                expectedVersion = existing?.version ?: 0,
                createdAtMs = now
            )
        )
    }

    suspend fun softDeleteMessageLog(log: MessageLogEntity) {
        val now = MoneyAndDates.nowMs()
        val deleted = log.copy(deletedAt = now, updatedAt = now)
        dao.saveMessageLogWithOutbox(
            deleted,
            SyncOutboxEntity(
                entityType = "message_log",
                entityId = deleted.id,
                operation = "delete",
                payloadJson = json.encodeToString(deleted.toRemote()),
                expectedVersion = log.version,
                createdAtMs = now
            )
        )
    }

    suspend fun softDeleteTemplate(template: MessageTemplateEntity) {
        val now = MoneyAndDates.nowMs()
        val deleted = template.copy(deletedAt = now, updatedAt = now)
        dao.saveTemplateWithOutbox(
            deleted,
            SyncOutboxEntity(
                entityType = "message_templates",
                entityId = deleted.id,
                operation = "delete",
                payloadJson = json.encodeToString(deleted.toRemote()),
                expectedVersion = template.version,
                createdAtMs = now
            )
        )
    }

    // --- Conflicts Resolution ---
    suspend fun resolveConflictKeepServer(conflict: SyncConflictEntity) {
        runCatching {
            when (conflict.entityType) {
                "students" -> dao.upsertStudent(json.decodeFromString<com.example.data.remote.RemoteStudent>(conflict.serverJson).toEntity())
                "schools" -> dao.upsertSchool(json.decodeFromString<com.example.data.remote.RemoteSchool>(conflict.serverJson).toEntity())
                "guardians" -> dao.upsertGuardian(json.decodeFromString<com.example.data.remote.RemoteGuardian>(conflict.serverJson).toEntity())
                "attendance" -> dao.upsertAttendance(json.decodeFromString<com.example.data.remote.RemoteAttendance>(conflict.serverJson).toEntity())
                "holidays" -> dao.upsertHoliday(json.decodeFromString<com.example.data.remote.RemoteHoliday>(conflict.serverJson).toEntity())
                "fee_invoices" -> dao.upsertInvoice(json.decodeFromString<com.example.data.remote.RemoteInvoice>(conflict.serverJson).toEntity())
                "payments" -> dao.upsertPayment(json.decodeFromString<com.example.data.remote.RemotePayment>(conflict.serverJson).toEntity())
                "expenses" -> dao.upsertExpense(json.decodeFromString<com.example.data.remote.RemoteExpense>(conflict.serverJson).toEntity())
                "message_log" -> dao.upsertMessageLog(json.decodeFromString<com.example.data.remote.RemoteMessageLog>(conflict.serverJson).toEntity())
                "message_templates" -> dao.upsertTemplate(json.decodeFromString<com.example.data.remote.RemoteTemplate>(conflict.serverJson).toEntity())
            }
        }
        dao.deleteOutboxForEntity(conflict.entityType, conflict.entityId)
        dao.markConflictResolved(conflict.id)
    }

    suspend fun resolveConflictKeepLocal(conflict: SyncConflictEntity) {
        val now = MoneyAndDates.nowMs()
        val serverVersion = runCatching {
            val obj = json.parseToJsonElement(conflict.serverJson)
            obj.toString().let {
                Regex("\"version\"\\s*:\\s*(\\d+)").find(it)?.groupValues?.get(1)?.toIntOrNull() ?: 1
            }
        }.getOrDefault(1)
        dao.enqueueOutbox(
            SyncOutboxEntity(
                entityType = conflict.entityType,
                entityId = conflict.entityId,
                operation = "upsert",
                payloadJson = conflict.localJson,
                expectedVersion = serverVersion,
                nextAttemptAtMs = 0L,
                createdAtMs = now
            )
        )
        dao.markConflictResolved(conflict.id)
    }

    // --- Backup & Restore ---
    suspend fun exportBackupJson(driverId: String): String {
        val driver = dao.getDriver(driverId)
        val payload = BackupPayload(
            exportedAtMs = MoneyAndDates.nowMs(),
            driverId = driverId,
            driverName = driver?.name.orEmpty(),
            driverPhone = driver?.phone.orEmpty(),
            vehicleNo = driver?.vehicleNo.orEmpty(),
            upiId = driver?.upiId.orEmpty(),
            language = driver?.language ?: AppLanguage.ODIA.code,
            schools = dao.getAllSchoolsIncludingDeleted(driverId).map {
                BackupSchool(it.id, it.driverId, it.name, it.address, it.createdAt, it.updatedAt, it.deletedAt, it.version)
            },
            students = dao.getAllStudentsIncludingDeleted(driverId).map {
                BackupStudent(it.id, it.driverId, it.name, it.studentClass, it.schoolId, it.photoPath, it.pickupPoint, it.dropPoint, it.routeOrder, it.monthlyFeePaise, it.dueDay, it.joinDate, it.leaveDate, it.active, it.notes, it.createdAt, it.updatedAt, it.deletedAt, it.version, it.billingCycle)
            },
            guardians = dao.getAllGuardiansIncludingDeleted(driverId).map {
                BackupGuardian(it.id, it.driverId, it.studentId, it.name, it.relation, it.phone, it.whatsappNumber, it.isPrimary, it.createdAt, it.updatedAt, it.deletedAt, it.version)
            },
            attendance = dao.getAllAttendanceIncludingDeleted(driverId).map {
                BackupAttendance(it.id, it.driverId, it.studentId, it.date, it.trip, it.status, it.markedAt, it.createdAt, it.updatedAt, it.deletedAt, it.version)
            },
            holidays = dao.getAllHolidaysIncludingDeleted(driverId).map {
                BackupHoliday(it.id, it.driverId, it.date, it.reason, it.schoolId, it.createdAt, it.updatedAt, it.deletedAt, it.version)
            },
            invoices = dao.getAllInvoicesIncludingDeleted(driverId).map {
                BackupInvoice(it.id, it.driverId, it.studentId, it.month, it.amountPaise, it.discountPaise, it.note, it.createdAt, it.updatedAt, it.deletedAt, it.version, it.periodStart, it.periodEnd, it.dueDate)
            },
            payments = dao.getAllPaymentsIncludingDeleted(driverId).map {
                BackupPayment(it.id, it.driverId, it.invoiceId, it.amountPaise, it.mode, it.paidOn, it.receiptNo, it.note, it.createdAt, it.updatedAt, it.deletedAt, it.version)
            },
            expenses = dao.getAllExpensesIncludingDeleted(driverId).map {
                BackupExpense(it.id, it.driverId, it.date, it.category, it.amountPaise, it.note, it.createdAt, it.updatedAt, it.deletedAt, it.version)
            },
            messageLogs = dao.getAllMessageLogsIncludingDeleted(driverId).map {
                BackupMessageLog(it.id, it.driverId, it.studentId, it.type, it.channel, it.text, it.openedAt, it.createdAt, it.updatedAt, it.deletedAt, it.version)
            },
            templates = dao.getAllTemplatesIncludingDeleted(driverId).map {
                BackupTemplate(it.id, it.driverId, it.type, it.language, it.body, it.createdAt, it.updatedAt, it.deletedAt, it.version)
            }
        )
        return json.encodeToString(payload)
    }

    suspend fun importBackupJson(driverId: String, rawJson: String): Result<Int> = runCatching {
        val payload = json.decodeFromString<BackupPayload>(rawJson)
        val now = MoneyAndDates.nowMs()
        saveDriverProfile(
            driverId = driverId,
            name = payload.driverName,
            phone = payload.driverPhone,
            vehicleNo = payload.vehicleNo,
            upiId = payload.upiId,
            language = AppLanguage.fromCode(payload.language)
        )
        val schools = payload.schools.map { SchoolEntity(it.id, driverId, it.name, it.address, it.createdAt, it.updatedAt, it.deletedAt, it.version) }
        val students = payload.students.map { StudentEntity(it.id, driverId, it.name, it.studentClass, it.schoolId, it.photoPath, it.pickupPoint, it.dropPoint, it.routeOrder, it.monthlyFeePaise, it.dueDay, it.joinDate, it.leaveDate, it.active, it.notes, it.createdAt, it.updatedAt, it.deletedAt, it.version, it.billingCycle.ifBlank { "calendar" }) }
        val guardians = payload.guardians.map { GuardianEntity(it.id, driverId, it.studentId, it.name, it.relation, it.phone, it.whatsappNumber, it.isPrimary, it.createdAt, it.updatedAt, it.deletedAt, it.version) }
        val attendance = payload.attendance.map { AttendanceEntity(it.id, driverId, it.studentId, it.date, it.trip, it.status, it.markedAt, it.createdAt, it.updatedAt, it.deletedAt, it.version) }
        val holidays = payload.holidays.map { HolidayEntity(it.id, driverId, it.date, it.reason, it.schoolId, it.createdAt, it.updatedAt, it.deletedAt, it.version) }
        val invoices = payload.invoices.map { FeeInvoiceEntity(it.id, driverId, it.studentId, it.month, it.amountPaise, it.discountPaise, it.note, it.createdAt, it.updatedAt, it.deletedAt, it.version, it.periodStart, it.periodEnd, it.dueDate) }
        val payments = payload.payments.map { PaymentEntity(it.id, driverId, it.invoiceId, it.amountPaise, it.mode, it.paidOn, it.receiptNo, it.note, it.createdAt, it.updatedAt, it.deletedAt, it.version) }
        val expenses = payload.expenses.map { ExpenseEntity(it.id, driverId, it.date, it.category, it.amountPaise, it.note, it.createdAt, it.updatedAt, it.deletedAt, it.version) }
        val messageLogs = payload.messageLogs.map { MessageLogEntity(it.id, driverId, it.studentId, it.type, it.channel, it.text, it.openedAt, it.createdAt, it.updatedAt, it.deletedAt, it.version) }
        val templates = payload.templates.map { MessageTemplateEntity(it.id, driverId, it.type, it.language, it.body, it.createdAt, it.updatedAt, it.deletedAt, it.version) }

        dao.upsertSchools(schools)
        dao.upsertStudents(students)
        dao.upsertGuardians(guardians)
        dao.upsertAttendanceList(attendance)
        dao.upsertHolidays(holidays)
        dao.upsertInvoices(invoices)
        dao.upsertPayments(payments)
        dao.upsertExpenses(expenses)
        dao.upsertMessageLogs(messageLogs)
        dao.upsertTemplates(templates)

        // Enqueue ALL restored rows (parent-first) so Supabase receives the complete restore on sync
        schools.forEach { dao.enqueueOutbox(SyncOutboxEntity(entityType = "schools", entityId = it.id, operation = if (it.deletedAt != null) "delete" else "upsert", payloadJson = json.encodeToString(it.toRemote()), expectedVersion = 0, createdAtMs = now)) }
        students.forEach { dao.enqueueOutbox(SyncOutboxEntity(entityType = "students", entityId = it.id, operation = if (it.deletedAt != null) "delete" else "upsert", payloadJson = json.encodeToString(it.toRemote()), expectedVersion = 0, createdAtMs = now)) }
        guardians.forEach { dao.enqueueOutbox(SyncOutboxEntity(entityType = "guardians", entityId = it.id, operation = if (it.deletedAt != null) "delete" else "upsert", payloadJson = json.encodeToString(it.toRemote()), expectedVersion = 0, createdAtMs = now)) }
        attendance.forEach { dao.enqueueOutbox(SyncOutboxEntity(entityType = "attendance", entityId = it.id, operation = if (it.deletedAt != null) "delete" else "upsert", payloadJson = json.encodeToString(it.toRemote()), expectedVersion = 0, createdAtMs = now)) }
        holidays.forEach { dao.enqueueOutbox(SyncOutboxEntity(entityType = "holidays", entityId = it.id, operation = if (it.deletedAt != null) "delete" else "upsert", payloadJson = json.encodeToString(it.toRemote()), expectedVersion = 0, createdAtMs = now)) }
        invoices.forEach { dao.enqueueOutbox(SyncOutboxEntity(entityType = "fee_invoices", entityId = it.id, operation = if (it.deletedAt != null) "delete" else "upsert", payloadJson = json.encodeToString(it.toRemote()), expectedVersion = 0, createdAtMs = now)) }
        payments.forEach { dao.enqueueOutbox(SyncOutboxEntity(entityType = "payments", entityId = it.id, operation = if (it.deletedAt != null) "delete" else "upsert", payloadJson = json.encodeToString(it.toRemote()), expectedVersion = 0, createdAtMs = now)) }
        expenses.forEach { dao.enqueueOutbox(SyncOutboxEntity(entityType = "expenses", entityId = it.id, operation = if (it.deletedAt != null) "delete" else "upsert", payloadJson = json.encodeToString(it.toRemote()), expectedVersion = 0, createdAtMs = now)) }
        messageLogs.forEach { dao.enqueueOutbox(SyncOutboxEntity(entityType = "message_log", entityId = it.id, operation = if (it.deletedAt != null) "delete" else "upsert", payloadJson = json.encodeToString(it.toRemote()), expectedVersion = 0, createdAtMs = now)) }
        templates.forEach { dao.enqueueOutbox(SyncOutboxEntity(entityType = "message_templates", entityId = it.id, operation = if (it.deletedAt != null) "delete" else "upsert", payloadJson = json.encodeToString(it.toRemote()), expectedVersion = 0, createdAtMs = now)) }

        schools.size + students.size + guardians.size + attendance.size + holidays.size +
            invoices.size + payments.size + expenses.size + messageLogs.size + templates.size
    }

    suspend fun clearAllDriverData(driverId: String) {
        dao.clearDriverData(driverId)
        prefs.clearSession()
    }
}
