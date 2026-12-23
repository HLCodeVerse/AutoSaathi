package com.example.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.SystemClock
import com.example.config.SupabaseConfig
import com.example.data.local.AiModelConfigItem
import com.example.data.local.AppPreferences
import com.example.data.local.DriverEntity
import com.example.data.local.PickupLocationOption
import com.example.data.local.SchoolAutoDao
import com.example.data.local.SubscriptionPaymentEntity
import com.example.data.local.SyncConflictEntity
import com.example.data.local.SyncOutboxEntity
import com.example.domain.InvoiceEngine
import com.example.domain.MoneyAndDates
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.intOrNull

class SyncRepository(
    private val context: Context,
    private val dao: SchoolAutoDao,
    private val prefs: AppPreferences
) {
    private val client get() = SupabaseClientProvider.client
    private val json = SupabaseClientProvider.json

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun ensureActiveSession(): Boolean {
        return runCatching {
            SupabaseClientProvider.restoreSavedSessionIfPresent()
            val session = client.auth.currentSessionOrNull() ?: return@runCatching false
            val nowSec = System.currentTimeMillis() / 1000L
            val expSec = session.expiresAt.epochSeconds
            if (expSec <= nowSec + 60L && isNetworkAvailable()) {
                val refreshed = runCatching { client.auth.refreshCurrentSession(); true }.getOrDefault(false)
                if (!refreshed && expSec <= nowSec) {
                    return@runCatching false
                }
            }
            val activeSession = client.auth.currentSessionOrNull() ?: return@runCatching false
            if (activeSession.accessToken.isBlank()) return@runCatching false
            val uid = client.auth.currentUserOrNull()?.id ?: activeSession.user?.id
            if (uid.isNullOrBlank()) return@runCatching false
            if (prefs.current().driverId == null) {
                prefs.setSession(uid, activeSession.user?.email.orEmpty())
            }
            true
        }.getOrDefault(false)
    }

    suspend fun signIn(emailInput: String, passwordInput: String): Result<String> = runCatching {
        val cleanEmail = emailInput.trim()
        client.auth.signInWith(Email) {
            email = cleanEmail
            password = passwordInput
        }
        val userId = client.auth.currentUserOrNull()?.id
            ?: error("Could not read authenticated user ID")
        prefs.setSession(userId, cleanEmail)
        val existing = dao.getDriver(userId)
        if (existing == null) {
            val now = MoneyAndDates.nowMs()
            val lang = prefs.current().language.code
            dao.upsertDriver(
                DriverEntity(
                    id = userId,
                    name = "",
                    phone = "",
                    vehicleNo = "",
                    upiId = "",
                    language = lang,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
        // Trigger initial restore/sync if online
        runCatching { syncAll(userId) }
        userId
    }

    suspend fun signUp(nameInput: String, emailInput: String, passwordInput: String): Result<String> = runCatching {
        val cleanEmail = emailInput.trim()
        client.auth.signUpWith(Email) {
            email = cleanEmail
            password = passwordInput
            data = kotlinx.serialization.json.buildJsonObject {
                put("name", kotlinx.serialization.json.JsonPrimitive(nameInput.trim()))
            }
        }
        val userId = client.auth.currentUserOrNull()?.id
            ?: error("Account created! Please verify your email if required, then sign in.")
        prefs.setSession(userId, cleanEmail)
        val now = MoneyAndDates.nowMs()
        val lang = prefs.current().language.code
        dao.upsertDriver(
            DriverEntity(
                id = userId,
                name = nameInput.trim(),
                phone = "",
                vehicleNo = "",
                upiId = "",
                language = lang,
                createdAt = now,
                updatedAt = now
            )
        )
        runCatching { refreshSubscriptionAndServerTime(userId) }
        userId
    }

    suspend fun updatePassword(newPassword: String): Result<Unit> = runCatching {
        val clean = newPassword
        require(clean.length >= 6) { "Password must be at least 6 characters" }
        if (!ensureActiveSession()) {
            error("Session expired — please sign in again to change your password.")
        }
        client.auth.updateUser {
            password = clean
        }
    }

    suspend fun signOut(clearLocal: Boolean = false) {
        val driverId = prefs.current().driverId
        runCatching { client.auth.signOut() }
        if (clearLocal && driverId != null) {
            dao.clearDriverData(driverId)
        }
        prefs.clearSession()
    }

    suspend fun submitSubscriptionUtr(
        driverId: String,
        amountPaise: Long,
        utr: String,
        planMonths: Int = 1
    ): Result<Unit> = runCatching {
        if (!ensureActiveSession()) {
            error("Session expired — please sign in again to submit payment.")
        }
        val cleanUtr = utr.trim().uppercase()
        require(cleanUtr.length >= 6) { "Enter a valid UTR reference number" }
        val safeMonths = if (planMonths in listOf(1, 3, 12)) planMonths else 1
        val id = MoneyAndDates.newId()
        val remote = RemoteSubscriptionPaymentInsert(
            id = id,
            driverId = driverId,
            amountPaise = amountPaise,
            planMonths = safeMonths,
            utr = cleanUtr,
            status = "pending"
        )
        client.from("subscription_payments").insert(remote)
        dao.upsertSubscriptionPayment(
            SubscriptionPaymentEntity(
                id = id,
                driverId = driverId,
                amountPaise = amountPaise,
                planMonths = safeMonths,
                utr = cleanUtr,
                status = "pending",
                submittedAtMs = MoneyAndDates.nowMs()
            )
        )
    }

    suspend fun refreshSubscriptionAndServerTime(driverId: String) {
        // Server time check (explicitly targeting isolated autosaathi schema)
        val serverTimeMs = runCatching {
            client.postgrest.rpc("get_server_time_ms") {
                schema = SupabaseConfig.SUPABASE_SCHEMA
            }.decodeAs<Long>()
        }.getOrNull() ?: MoneyAndDates.nowMs()
        prefs.recordServerClock(serverTimeMs, SystemClock.elapsedRealtime())

        // Plan config
        runCatching {
            val plans = client.from("plan_config").select {
                filter { eq("id", 1) }
            }.decodeList<RemotePlanConfig>()
            plans.firstOrNull()?.let { dao.upsertPlanConfig(it.toEntity()) }
        }

        // Driver subscription & payment history require an authenticated session
        if (client.auth.currentSessionOrNull() != null) {
            runCatching {
                val subs = client.from("subscriptions").select {
                    filter { eq("driver_id", driverId) }
                }.decodeList<RemoteSubscription>()
                subs.firstOrNull()?.let {
                    dao.upsertSubscription(it.toEntity())
                    if (it.planCode.isNotBlank()) prefs.setActivePlanCode(it.planCode)
                }
            }

            runCatching {
                val pays = client.from("subscription_payments").select {
                    filter { eq("driver_id", driverId) }
                }.decodeList<RemoteSubscriptionPayment>()
                if (pays.isNotEmpty()) {
                    dao.upsertSubscriptionPayments(pays.map { it.toEntity() })
                }
            }
        }

        // Admin-managed AI models, school classes & nearby pickup locations (non-fatal)
        refreshAdminConfig()
    }

    suspend fun refreshAdminConfig() {
        runCatching {
            val models = client.from("ai_models").select {
                filter { eq("is_active", true) }
            }.decodeList<RemoteAiModel>()
                .sortedWith(compareByDescending<RemoteAiModel> { it.isDefault }.thenBy { it.sortOrder })
                .map { AiModelConfigItem(it.modelId, it.displayName, it.isDefault) }
            if (models.isNotEmpty()) prefs.saveAdminAiModels(models)
        }

        runCatching {
            val classes = client.from("school_classes").select {
                filter { eq("is_active", true) }
            }.decodeList<RemoteSchoolClass>()
                .sortedBy { it.sortOrder }
                .map { it.name.trim() }
                .filter { it.isNotEmpty() }
            if (classes.isNotEmpty()) prefs.saveAdminClasses(classes)
        }

        runCatching {
            val locs = client.from("pickup_locations").select {
                filter { eq("is_active", true) }
            }.decodeList<RemotePickupLocation>()
                .map { PickupLocationOption(it.name.trim(), it.area.trim(), it.latitude, it.longitude) }
                .filter { it.name.isNotEmpty() }
            if (locs.isNotEmpty()) prefs.saveAdminLocations(locs)
        }

        refreshSubscriptionPlansNow()
    }

    suspend fun refreshSubscriptionPlansNow(): Result<List<com.example.data.local.SubscriptionPlanConfig>> = runCatching {
        runCatching {
            val cfgRows = client.from("plan_config").select {
                filter { eq("id", 1) }
            }.decodeList<RemotePlanConfig>()
            cfgRows.firstOrNull()?.let { dao.upsertPlanConfig(it.toEntity()) }
        }
        val plans = client.from("subscription_plans").select {
            filter { eq("is_active", true) }
        }.decodeList<RemoteSubscriptionPlan>()
            .sortedBy { it.sortOrder }
            .map { it.toConfig() }
        if (plans.isNotEmpty()) {
            prefs.saveSubscriptionPlans(plans)
        }
        plans
    }

    /**
     * Full bi-directional sync:
     * 1) Push pending outbox items with optimistic version check (conflict detection)
     * 2) Pull deltas past server-issued sync_cursor
     * 3) Refresh server time + subscription state
     */
    suspend fun syncAll(driverId: String, silent: Boolean = false): Result<Unit> = runCatching {
        if (!isNetworkAvailable()) {
            // Silently stay offline — never pollute lastSyncError with an offline warning.
            prefs.setSyncStatus(cursor = null, syncedAtMs = null, error = null)
            return@runCatching
        }

        // Restore & refresh persisted Supabase session before any remote call
        val hasSession = ensureActiveSession()
        val authUid = client.auth.currentUserOrNull()?.id
            ?: client.auth.currentSessionOrNull()?.user?.id
        if (!hasSession || authUid.isNullOrBlank()) {
            prefs.setSyncStatus(
                cursor = null,
                syncedAtMs = null,
                error = if (silent) null else "Cloud session expired — sign in again to sync."
            )
            return@runCatching
        }

        val now = MoneyAndDates.nowMs()
        // 1. Push outbox (parents first to avoid FK/RLS errors on fresh accounts)
        val tableOrder = mapOf(
            "drivers" to 0,
            "schools" to 1,
            "students" to 2,
            "guardians" to 3,
            "attendance" to 4,
            "holidays" to 4,
            "fee_invoices" to 4,
            "payments" to 5,
            "expenses" to 4,
            "message_log" to 4,
            "message_templates" to 4
        )
        val ready = dao.getReadyOutboxItems(nowMs = now, limit = 100)
            .sortedBy { tableOrder[it.entityType] ?: 10 }
        var firstPushError: Exception? = null
        for (item in ready) {
            try {
                pushOutboxItem(item, authUid)
            } catch (e: Exception) {
                if (firstPushError == null) firstPushError = e
            }
        }
        if (firstPushError != null) throw firstPushError

        // 2. Pull deltas using server sync_cursor
        val oldCursor = prefs.current().syncCursor
        var maxCursor = oldCursor

        maxCursor = maxOf(maxCursor, pullDrivers(driverId, oldCursor))
        maxCursor = maxOf(maxCursor, pullSchools(driverId, oldCursor))
        maxCursor = maxOf(maxCursor, pullStudents(driverId, oldCursor))
        maxCursor = maxOf(maxCursor, pullGuardians(driverId, oldCursor))
        maxCursor = maxOf(maxCursor, pullAttendance(driverId, oldCursor))
        maxCursor = maxOf(maxCursor, pullHolidays(driverId, oldCursor))
        maxCursor = maxOf(maxCursor, pullInvoices(driverId, oldCursor))
        maxCursor = maxOf(maxCursor, pullPayments(driverId, oldCursor))
        maxCursor = maxOf(maxCursor, pullExpenses(driverId, oldCursor))
        maxCursor = maxOf(maxCursor, pullMessageLogs(driverId, oldCursor))
        maxCursor = maxOf(maxCursor, pullTemplates(driverId, oldCursor))

        // 3. Subscription & server clock
        refreshSubscriptionAndServerTime(driverId)

        prefs.setSyncStatus(
            cursor = maxCursor,
            syncedAtMs = MoneyAndDates.nowMs(),
            error = null
        )
    }.recoverCatching { err ->
        val friendly = formatSyncError(err)
        prefs.setSyncStatus(cursor = null, syncedAtMs = null, error = friendly)
        throw IllegalStateException(friendly, err)
    }

    private fun formatSyncError(err: Throwable): String {
        val raw = err.message.orEmpty()
        val lower = raw.lowercase()
        val schemaName = SupabaseConfig.SUPABASE_SCHEMA
        return when {
            lower.contains("pgrst106") || lower.contains("invalid schema") || lower.contains("must be one of the following") ->
                "Supabase schema '$schemaName' is not exposed yet. Run supabase_schema.sql and add '$schemaName' in Settings → Data API → Exposed schemas."
            lower.contains("pgrst205") || lower.contains("does not exist") || lower.contains("could not find the table") ->
                "Tables missing in '$schemaName' schema. Run supabase_schema.sql in Supabase SQL Editor."
            lower.contains("violates row-level security") ->
                "RLS policy blocked sync (${raw.lines().firstOrNull()?.take(110).orEmpty()}). Re-run supabase_schema.sql and confirm you are signed into the right driver account."
            lower.contains("to anon") ->
                "Supabase received an unauthenticated request (anon role). Please sign out and sign in again to refresh your session."
            lower.contains("permission denied for sequence") ->
                "Missing sequence permission on '$schemaName.sync_cursor_seq'. Run: GRANT USAGE, SELECT, UPDATE ON ALL SEQUENCES IN SCHEMA $schemaName TO authenticated, service_role;"
            lower.contains("permission denied") || lower.contains("42501") -> {
                val hint = raw.lines().firstOrNull()?.take(110)?.takeIf { it.isNotBlank() }
                if (hint != null) {
                    "Missing permissions on '$schemaName' ($hint). Run the GRANT statements in supabase_schema.sql for role authenticated."
                } else {
                    "Missing permissions on '$schemaName' schema. Re-run the GRANT statements in supabase_schema.sql."
                }
            }
            lower.contains("jwt") || lower.contains("401") || lower.contains("not authenticated") ->
                "Session expired — please sign in again to sync."
            lower.contains("unknownhost") || lower.contains("unable to resolve host") || lower.contains("offline") ->
                "Offline — changes saved locally"
            raw.isBlank() -> "Sync failed — tap Retry"
            else -> raw.lines().first().take(160)
        }
    }

    private suspend fun pushOutboxItem(item: SyncOutboxEntity, authUid: String) {
        try {
            // Skip stale queued items belonging to a different driver account to prevent false RLS 42501 errors.
            val payloadObj = runCatching { json.decodeFromString<JsonObject>(item.payloadJson) }.getOrNull()
            val ownerField = if (item.entityType == "drivers") "id" else "driver_id"
            val payloadOwner = payloadObj?.get(ownerField)?.jsonPrimitive?.content
            if (!payloadOwner.isNullOrBlank() && payloadOwner != authUid) {
                dao.deleteOutboxItem(item.localId)
                return
            }

            // Check server version first to prevent silently overwriting newer server data or payments
            if (item.expectedVersion > 0) {
                val existingJson = client.from(item.entityType).select {
                    filter { eq("id", item.entityId) }
                }.decodeList<JsonObject>().firstOrNull()
                if (existingJson != null) {
                    val serverVersion = existingJson["version"]?.jsonPrimitive?.intOrNull ?: 1
                    if (serverVersion > item.expectedVersion) {
                        dao.insertConflict(
                            SyncConflictEntity(
                                id = MoneyAndDates.newId(),
                                entityType = item.entityType,
                                entityId = item.entityId,
                                title = "${item.entityType.replaceFirstChar { it.uppercase() }} conflict",
                                localSummary = "Device edit (base v${item.expectedVersion})",
                                serverSummary = "Cloud record updated (v$serverVersion)",
                                localJson = item.payloadJson,
                                serverJson = existingJson.toString(),
                                detectedAtMs = MoneyAndDates.nowMs()
                            )
                        )
                        dao.deleteOutboxItem(item.localId)
                        return
                    }
                }
            }

            when (item.entityType) {
                "drivers" -> client.from("drivers").upsert(json.decodeFromString<RemoteDriver>(item.payloadJson))
                "schools" -> client.from("schools").upsert(json.decodeFromString<RemoteSchool>(item.payloadJson))
                "students" -> client.from("students").upsert(json.decodeFromString<RemoteStudent>(item.payloadJson))
                "guardians" -> client.from("guardians").upsert(json.decodeFromString<RemoteGuardian>(item.payloadJson))
                "attendance" -> client.from("attendance").upsert(json.decodeFromString<RemoteAttendance>(item.payloadJson))
                "holidays" -> client.from("holidays").upsert(json.decodeFromString<RemoteHoliday>(item.payloadJson))
                "fee_invoices" -> client.from("fee_invoices").upsert(json.decodeFromString<RemoteInvoice>(item.payloadJson))
                "payments" -> client.from("payments").upsert(json.decodeFromString<RemotePayment>(item.payloadJson))
                "expenses" -> client.from("expenses").upsert(json.decodeFromString<RemoteExpense>(item.payloadJson))
                "message_log" -> client.from("message_log").upsert(json.decodeFromString<RemoteMessageLog>(item.payloadJson))
                "message_templates" -> client.from("message_templates").upsert(json.decodeFromString<RemoteTemplate>(item.payloadJson))
            }
            dao.deleteOutboxItem(item.localId)
        } catch (e: Exception) {
            val nextRetry = item.retryCount + 1
            val delay = InvoiceEngine.computeSyncBackoffMs(nextRetry)
            dao.updateOutboxRetry(
                localId = item.localId,
                retryCount = nextRetry,
                nextAttemptAtMs = MoneyAndDates.nowMs() + delay,
                lastError = formatSyncError(e)
            )
            throw e
        }
    }

    private suspend fun pullDrivers(driverId: String, cursor: Long): Long {
        val rows = client.from("drivers").select {
            filter { eq("id", driverId); gt("sync_cursor", cursor) }
        }.decodeList<RemoteDriver>()
        rows.firstOrNull()?.let { dao.upsertDriver(it.toEntity()) }
        return rows.maxOfOrNull { it.syncCursor ?: 0L } ?: cursor
    }

    private suspend fun pullSchools(driverId: String, cursor: Long): Long {
        val rows = client.from("schools").select {
            filter { eq("driver_id", driverId); gt("sync_cursor", cursor) }
        }.decodeList<RemoteSchool>()
        if (rows.isNotEmpty()) dao.upsertSchools(rows.map { it.toEntity() })
        return rows.maxOfOrNull { it.syncCursor ?: 0L } ?: cursor
    }

    private suspend fun pullStudents(driverId: String, cursor: Long): Long {
        val rows = client.from("students").select {
            filter { eq("driver_id", driverId); gt("sync_cursor", cursor) }
        }.decodeList<RemoteStudent>()
        if (rows.isNotEmpty()) dao.upsertStudents(rows.map { it.toEntity() })
        return rows.maxOfOrNull { it.syncCursor ?: 0L } ?: cursor
    }

    private suspend fun pullGuardians(driverId: String, cursor: Long): Long {
        val rows = client.from("guardians").select {
            filter { eq("driver_id", driverId); gt("sync_cursor", cursor) }
        }.decodeList<RemoteGuardian>()
        if (rows.isNotEmpty()) dao.upsertGuardians(rows.map { it.toEntity() })
        return rows.maxOfOrNull { it.syncCursor ?: 0L } ?: cursor
    }

    private suspend fun pullAttendance(driverId: String, cursor: Long): Long {
        val rows = client.from("attendance").select {
            filter { eq("driver_id", driverId); gt("sync_cursor", cursor) }
        }.decodeList<RemoteAttendance>()
        if (rows.isNotEmpty()) dao.upsertAttendanceList(rows.map { it.toEntity() })
        return rows.maxOfOrNull { it.syncCursor ?: 0L } ?: cursor
    }

    private suspend fun pullHolidays(driverId: String, cursor: Long): Long {
        val rows = client.from("holidays").select {
            filter { eq("driver_id", driverId); gt("sync_cursor", cursor) }
        }.decodeList<RemoteHoliday>()
        if (rows.isNotEmpty()) dao.upsertHolidays(rows.map { it.toEntity() })
        return rows.maxOfOrNull { it.syncCursor ?: 0L } ?: cursor
    }

    private suspend fun pullInvoices(driverId: String, cursor: Long): Long {
        val rows = client.from("fee_invoices").select {
            filter { eq("driver_id", driverId); gt("sync_cursor", cursor) }
        }.decodeList<RemoteInvoice>()
        if (rows.isNotEmpty()) dao.upsertInvoices(rows.map { it.toEntity() })
        return rows.maxOfOrNull { it.syncCursor ?: 0L } ?: cursor
    }

    private suspend fun pullPayments(driverId: String, cursor: Long): Long {
        val rows = client.from("payments").select {
            filter { eq("driver_id", driverId); gt("sync_cursor", cursor) }
        }.decodeList<RemotePayment>()
        if (rows.isNotEmpty()) dao.upsertPayments(rows.map { it.toEntity() })
        return rows.maxOfOrNull { it.syncCursor ?: 0L } ?: cursor
    }

    private suspend fun pullExpenses(driverId: String, cursor: Long): Long {
        val rows = client.from("expenses").select {
            filter { eq("driver_id", driverId); gt("sync_cursor", cursor) }
        }.decodeList<RemoteExpense>()
        if (rows.isNotEmpty()) dao.upsertExpenses(rows.map { it.toEntity() })
        return rows.maxOfOrNull { it.syncCursor ?: 0L } ?: cursor
    }

    private suspend fun pullMessageLogs(driverId: String, cursor: Long): Long {
        val rows = client.from("message_log").select {
            filter { eq("driver_id", driverId); gt("sync_cursor", cursor) }
        }.decodeList<RemoteMessageLog>()
        if (rows.isNotEmpty()) dao.upsertMessageLogs(rows.map { it.toEntity() })
        return rows.maxOfOrNull { it.syncCursor ?: 0L } ?: cursor
    }

    private suspend fun pullTemplates(driverId: String, cursor: Long): Long {
        val rows = client.from("message_templates").select {
            filter { eq("driver_id", driverId); gt("sync_cursor", cursor) }
        }.decodeList<RemoteTemplate>()
        if (rows.isNotEmpty()) dao.upsertTemplates(rows.map { it.toEntity() })
        return rows.maxOfOrNull { it.syncCursor ?: 0L } ?: cursor
    }
}
