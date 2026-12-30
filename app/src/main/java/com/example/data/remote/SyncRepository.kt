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
import io.github.jan.supabase.auth.SignOutScope
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.withTimeoutOrNull
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.intOrNull

@Serializable
private data class IdRow(val id: String)

sealed class DriverEligibility {
    data class Approved(val driverId: String, val driverName: String) : DriverEligibility()
    object NotRegistered : DriverEligibility()
    data class NotApproved(val message: String) : DriverEligibility()
    data class NetworkError(val message: String) : DriverEligibility()
}

class SyncRepository(
    private val context: Context,
    private val dao: SchoolAutoDao,
    private val prefs: AppPreferences
) {
    private val client get() = SupabaseClientProvider.client
    private val json = SupabaseClientProvider.json
    @Volatile private var driverRowConfirmedForUid: String? = null
    @Volatile var isSigningOut: Boolean = false
        private set

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun ensureActiveSession(allowAutoRestore: Boolean = false): Boolean {
        if (isSigningOut) return false
        val hasLocalDriver = !prefs.current().driverId.isNullOrBlank()
        if (!hasLocalDriver && !allowAutoRestore) return false
        return runCatching {
            SupabaseClientProvider.restoreSavedSessionIfPresent()
            if (isSigningOut) return@runCatching false
            val session = client.auth.currentSessionOrNull() ?: return@runCatching false
            val nowSec = System.currentTimeMillis() / 1000L
            val expSec = session.expiresAt.epochSeconds
            if (expSec <= nowSec + 60L && isNetworkAvailable()) {
                val refreshed = runCatching { client.auth.refreshCurrentSession(); true }.getOrDefault(false)
                if (!refreshed && expSec <= nowSec) {
                    return@runCatching false
                }
            }
            if (isSigningOut) return@runCatching false
            val activeSession = client.auth.currentSessionOrNull() ?: return@runCatching false
            if (activeSession.accessToken.isBlank()) return@runCatching false
            val uid = client.auth.currentUserOrNull()?.id ?: activeSession.user?.id
            if (uid.isNullOrBlank()) return@runCatching false
            if (allowAutoRestore && prefs.current().driverId == null && !isSigningOut) {
                prefs.setSession(uid, activeSession.user?.email.orEmpty())
            }
            true
        }.getOrDefault(false)
    }

    suspend fun getValidAccessToken(): String? {
        if (!ensureActiveSession()) return null
        return client.auth.currentSessionOrNull()?.accessToken?.takeIf { it.isNotBlank() }
    }

    suspend fun signIn(emailInput: String, passwordInput: String): Result<String> {
        if (!isNetworkAvailable()) {
            return Result.failure(IllegalStateException("No internet connection. Please connect and try again."))
        }
        return runCatching {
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
            // Ensure driver row exists on Supabase immediately (fixes NOT_A_DRIVER for new & existing users)
            if (isNetworkAvailable()) {
                runCatching { ensureDriverRowSynced(forceCheck = true) }
                runCatching { syncAll(userId) }
            }
            userId
        }.recoverCatching { ex ->
            throw IllegalStateException(friendlyAuthError(ex, "Unable to sign in. Please check your credentials and try again."))
        }
    }

    private fun isNetworkException(ex: Throwable?): Boolean {
        val msg = ex?.message.orEmpty()
        return ex is java.net.UnknownHostException ||
            ex is java.net.ConnectException ||
            ex is java.net.SocketTimeoutException ||
            ex is io.ktor.client.plugins.HttpRequestTimeoutException ||
            msg.contains("timeout", ignoreCase = true) ||
            msg.contains("failed to connect", ignoreCase = true) ||
            msg.contains("unable to resolve host", ignoreCase = true) ||
            msg.contains("no address associated", ignoreCase = true)
    }

    private fun friendlyAuthError(ex: Throwable?, fallback: String): String {
        if (isNetworkException(ex)) {
            return "Unable to connect. Check your internet connection and try again."
        }
        val msg = ex?.message.orEmpty()
        val lower = msg.lowercase()
        return when {
            lower.contains("invalid login credentials") || lower.contains("invalid_credentials") ->
                "Incorrect email or password."
            lower.contains("user already registered") || lower.contains("already been registered") || lower.contains("already exists") ->
                "An account already exists. Please sign in instead."
            lower.contains("email not confirmed") ->
                "Please verify your email address before signing in."
            lower.contains("rate limit") || lower.contains("too many requests") ->
                "Too many attempts. Please wait a moment and try again."
            msg.isBlank() || msg.length > 140 || msg.startsWith("{") -> fallback
            else -> msg
        }
    }

    private suspend fun clearProbeSessionQuietly() {
        runCatching { client.auth.signOut(SignOutScope.LOCAL) }
        runCatching { SupabaseClientProvider.clearSavedSession() }
    }

    /**
     * Checks if a driver account exists for the given mobile number and verifies approval status.
     * Unregistered or blocked drivers are blocked from receiving verification codes.
     */
    suspend fun checkDriverEligibility(phoneNumber: String): DriverEligibility = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val clean = com.example.domain.PhoneNumberHelper.normalizeTo10Digits(phoneNumber)
        if (clean.length != 10) {
            return@withContext DriverEligibility.NotApproved("Enter a valid 10-digit mobile number.")
        }
        if (!isNetworkAvailable()) {
            return@withContext DriverEligibility.NetworkError("No internet connection. Check your network and try again.")
        }
        val email = "${clean}@autosaathi.in"
        val secret = com.example.domain.SecurityUtils.derivePhoneSecret(clean)

        isSigningOut = true
        try {
            val signInAttempt = runCatching {
                client.auth.signInWith(Email) {
                    this.email = email
                    this.password = secret
                }
            }

            if (signInAttempt.isFailure) {
                val ex = signInAttempt.exceptionOrNull()
                if (isNetworkException(ex)) {
                    return@withContext DriverEligibility.NetworkError("Unable to connect. Check your internet connection and try again.")
                }
                return@withContext DriverEligibility.NotRegistered
            }

            val userId = client.auth.currentUserOrNull()?.id
                ?: return@withContext DriverEligibility.NotRegistered

            val sub = runCatching {
                client.from("subscriptions").select {
                    filter { eq("driver_id", userId) }
                }.decodeList<RemoteSubscription>().firstOrNull()
            }.getOrNull()

            val driver = runCatching {
                client.from("drivers").select {
                    filter { eq("id", userId) }
                }.decodeList<RemoteDriver>().firstOrNull()
            }.getOrNull()

            if (sub?.isBlocked == true) {
                return@withContext DriverEligibility.NotApproved(
                    "This account is suspended. Contact support for assistance."
                )
            }

            if (driver?.deletedAt != null) {
                return@withContext DriverEligibility.NotApproved(
                    "This account is inactive. Contact support to reactivate."
                )
            }

            val resolvedName = driver?.name.orEmpty()
            DriverEligibility.Approved(userId, resolvedName)
        } finally {
            // Always clear probe session locally so the driver isn't signed in before OTP verification
            clearProbeSessionQuietly()
            isSigningOut = false
        }
    }

    /**
     * Registers a new driver account with phone number, name, and vehicle number.
     * Creates the Supabase auth user and persists the driver's row in `autosaathi.drivers`.
     */
    suspend fun registerDriverWithPhone(
        name: String,
        phoneNumber: String,
        vehicleNo: String = ""
    ): Result<String> = runCatching {
        val clean = com.example.domain.PhoneNumberHelper.normalizeTo10Digits(phoneNumber)
        require(clean.length == 10) { "Enter a valid 10-digit mobile number." }
        val cleanName = name.trim()
        require(cleanName.isNotBlank()) { "Enter your full name." }
        if (!isNetworkAvailable()) {
            error("No internet connection. Check your network and try again.")
        }

        val email = "${clean}@autosaathi.in"
        val secret = com.example.domain.SecurityUtils.derivePhoneSecret(clean)
        val cleanVehicle = vehicleNo.trim().uppercase()

        isSigningOut = true
        try {
            // Check if account already exists before attempting sign-up
            val existingCheck = runCatching {
                client.auth.signInWith(Email) {
                    this.email = email
                    this.password = secret
                }
            }

            if (existingCheck.isSuccess) {
                error("An account already exists for +91 $clean. Please sign in instead.")
            } else if (isNetworkException(existingCheck.exceptionOrNull())) {
                error("Unable to connect. Check your internet connection and try again.")
            }

            val signUpAttempt = runCatching {
                client.auth.signUpWith(Email) {
                    this.email = email
                    this.password = secret
                    data = kotlinx.serialization.json.buildJsonObject {
                        put("name", kotlinx.serialization.json.JsonPrimitive(cleanName))
                        put("phone", kotlinx.serialization.json.JsonPrimitive(clean))
                        put("vehicle_no", kotlinx.serialization.json.JsonPrimitive(cleanVehicle))
                    }
                }
            }
            if (signUpAttempt.isFailure) {
                val ex = signUpAttempt.exceptionOrNull()
                val lower = ex?.message.orEmpty().lowercase()
                if (lower.contains("already registered") || lower.contains("already exists")) {
                    error("An account already exists for +91 $clean. Please sign in instead.")
                }
                error(friendlyAuthError(ex, "Registration failed. Please try again."))
            }

            val user = client.auth.currentUserOrNull() ?: run {
                val fallbackSignIn = runCatching {
                    client.auth.signInWith(Email) {
                        this.email = email
                        this.password = secret
                    }
                }
                if (fallbackSignIn.isFailure) {
                    error(friendlyAuthError(fallbackSignIn.exceptionOrNull(), "Registration failed. Please try again."))
                }
                client.auth.currentUserOrNull() ?: error("Registration failed. Please try again.")
            }

            val userId = user.id
            val now = MoneyAndDates.nowMs()
            val lang = prefs.current().language.code

            val localDriver = DriverEntity(
                id = userId,
                name = cleanName,
                phone = clean,
                vehicleNo = cleanVehicle,
                upiId = "",
                language = lang,
                createdAt = now,
                updatedAt = now
            )
            dao.upsertDriver(localDriver)

            if (isNetworkAvailable()) {
                // Directly upsert using the newly authenticated signup session (prefs.driverId is still null here)
                runCatching {
                    ensureDriverRowSynced(forceCheck = true, allowActiveAuthSession = true)
                }
                runCatching { refreshSubscriptionAndServerTime(userId) }
            }

            userId
        } finally {
            // Always clear signup session so driver completes OTP verification to sign in
            clearProbeSessionQuietly()
            isSigningOut = false
        }
    }

    /**
     * Authenticates an already-registered driver using their verified mobile number.
     * Refuses entry if driver is not registered or is blocked.
     */
    suspend fun signInWithPhone(phoneNumber: String, driverName: String = ""): Result<String> = runCatching {
        val clean = com.example.domain.PhoneNumberHelper.normalizeTo10Digits(phoneNumber)
        require(clean.length == 10) { "Enter a valid 10-digit mobile number." }
        if (!isNetworkAvailable()) {
            error("No internet connection. Check your network and try again.")
        }
        val email = "${clean}@autosaathi.in"
        val secret = com.example.domain.SecurityUtils.derivePhoneSecret(clean)

        val signInAttempt = runCatching {
            client.auth.signInWith(Email) {
                this.email = email
                this.password = secret
            }
        }

        val userId = if (signInAttempt.isSuccess) {
            client.auth.currentUserOrNull()?.id ?: error("Unable to complete sign-in. Please try again.")
        } else {
            val ex = signInAttempt.exceptionOrNull()
            if (isNetworkException(ex)) {
                error("Unable to connect. Check your internet connection and try again.")
            }
            error("No account found for this number. Please register first.")
        }

        val sub = runCatching {
            client.from("subscriptions").select {
                filter { eq("driver_id", userId) }
            }.decodeList<RemoteSubscription>().firstOrNull()
        }.getOrNull()

        if (sub?.isBlocked == true) {
            clearProbeSessionQuietly()
            error("This account is suspended. Contact support for assistance.")
        }

        val remoteDriver = runCatching {
            client.from("drivers").select {
                filter { eq("id", userId) }
            }.decodeList<RemoteDriver>().firstOrNull()
        }.getOrNull()

        if (remoteDriver?.deletedAt != null) {
            clearProbeSessionQuietly()
            error("This account is inactive. Contact support to reactivate.")
        }

        prefs.setSession(userId, email)
        val existing = dao.getDriver(userId)
        val now = MoneyAndDates.nowMs()
        val lang = prefs.current().language.code
        val resolvedName = remoteDriver?.name?.takeIf { it.isNotBlank() }
            ?: driverName.trim().ifBlank { existing?.name?.ifBlank { "Auto Driver" } ?: "Auto Driver" }
        val resolvedVehicle = remoteDriver?.vehicleNo?.takeIf { it.isNotBlank() }
            ?: existing?.vehicleNo.orEmpty()
        val resolvedUpi = remoteDriver?.upiId?.takeIf { it.isNotBlank() }
            ?: existing?.upiId.orEmpty()
        dao.upsertDriver(
            DriverEntity(
                id = userId,
                name = resolvedName,
                phone = remoteDriver?.phone?.takeIf { it.isNotBlank() } ?: clean,
                vehicleNo = resolvedVehicle,
                upiId = resolvedUpi,
                language = lang,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
        )
        if (isNetworkAvailable()) {
            runCatching { ensureDriverRowSynced(forceCheck = true) }
            runCatching { syncAll(userId, silent = true) }
        }
        userId
    }

    suspend fun signUp(nameInput: String, emailInput: String, passwordInput: String): Result<String> = runCatching {
        if (!isNetworkAvailable()) {
            error("No internet connection. Check your network and try again.")
        }
        val cleanEmail = emailInput.trim()
        val signUpAttempt = runCatching {
            client.auth.signUpWith(Email) {
                email = cleanEmail
                password = passwordInput
                data = kotlinx.serialization.json.buildJsonObject {
                    put("name", kotlinx.serialization.json.JsonPrimitive(nameInput.trim()))
                }
            }
        }
        if (signUpAttempt.isFailure) {
            error(friendlyAuthError(signUpAttempt.exceptionOrNull(), "Unable to create account. Please try again."))
        }
        val userId = client.auth.currentUserOrNull()?.id
            ?: error("Account created. Verify your email if required, then sign in.")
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
        if (isNetworkAvailable()) {
            runCatching { ensureDriverRowSynced(forceCheck = true) }
            runCatching { refreshSubscriptionAndServerTime(userId) }
        }
        userId
    }

    /**
     * Guarantees the authenticated user has a matching row in `autosaathi.drivers`.
     * Only inserts/upserts if missing on Supabase so newer server profile edits are never overwritten.
     */
    suspend fun ensureDriverRowSynced(
        forceCheck: Boolean = false,
        allowActiveAuthSession: Boolean = false
    ): Result<Boolean> = runCatching {
        if (!isNetworkAvailable()) return@runCatching false
        if (!allowActiveAuthSession && !ensureActiveSession()) return@runCatching false
        val user = client.auth.currentUserOrNull() ?: client.auth.currentSessionOrNull()?.user
        val authUid = user?.id ?: return@runCatching false
        if (!forceCheck && driverRowConfirmedForUid == authUid) return@runCatching true

        val existingLocal = dao.getDriver(authUid)
        val now = MoneyAndDates.nowMs()
        val localDriver = if (existingLocal != null) {
            existingLocal
        } else {
            val metaName = runCatching {
                user?.userMetadata?.get("name")?.jsonPrimitive?.content?.trim()
            }.getOrNull().orEmpty()
            val metaPhone = runCatching {
                user?.userMetadata?.get("phone")?.jsonPrimitive?.content?.trim()
            }.getOrNull().orEmpty()
            val metaVehicle = runCatching {
                user?.userMetadata?.get("vehicle_no")?.jsonPrimitive?.content?.trim()
            }.getOrNull().orEmpty()
            val created = DriverEntity(
                id = authUid,
                name = metaName,
                phone = metaPhone,
                vehicleNo = metaVehicle,
                upiId = "",
                language = prefs.current().language.code,
                createdAt = now,
                updatedAt = now
            )
            dao.upsertDriver(created)
            created
        }

        val remoteIds = client.from("drivers")
            .select(Columns.list("id")) {
                filter { eq("id", authUid) }
            }
            .decodeList<IdRow>()

        if (remoteIds.isEmpty()) {
            val safeDriver = localDriver.copy(
                createdAt = localDriver.createdAt.takeIf { it > 0L } ?: now,
                updatedAt = localDriver.updatedAt.takeIf { it > 0L } ?: now
            )
            client.from("drivers").upsert(safeDriver.toRemote())
            dao.deleteOutboxForEntity("drivers", authUid)
        }
        driverRowConfirmedForUid = authUid
        true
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
        isSigningOut = true
        try {
            val driverId = prefs.current().driverId
            driverRowConfirmedForUid = null
            // Clear local session preferences immediately so the UI transitions straight to sign-in
            prefs.clearSession()
            if (isNetworkAvailable()) {
                withTimeoutOrNull(2_000L) {
                    runCatching { client.auth.signOut(SignOutScope.LOCAL) }
                }
            }
            SupabaseClientProvider.clearSavedSession()
            if (clearLocal && driverId != null) {
                dao.clearDriverData(driverId)
            }
        } finally {
            runCatching { SupabaseClientProvider.clearSavedSession() }
            runCatching { prefs.clearSession() }
            isSigningOut = false
        }
    }

    suspend fun submitSubscriptionUtr(
        driverId: String,
        amountPaise: Long,
        utr: String,
        planMonths: Int = 1,
        planCode: String = "premium",
        receiptUri: Uri? = null
    ): Result<Unit> = runCatching {
        if (!ensureActiveSession()) {
            error("Session expired — please sign in again to submit payment.")
        }
        val cleanUtr = utr.trim().uppercase()
        require(cleanUtr.length >= 6) { "Enter a valid UTR reference number" }
        val safeMonths = planMonths.coerceAtLeast(1)
        val cleanPlanCode = planCode.trim().lowercase().ifBlank { "premium" }
        val id = MoneyAndDates.newId()

        // Compress & save receipt image locally + upload to Supabase Storage bucket
        var uploadedReceiptPath: String? = null
        var localReceiptPath: String? = null
        if (receiptUri != null) {
            val jpegBytes = compressReceiptImage(receiptUri)
                ?: error("Could not read receipt image. Please pick another screenshot.")
            val dir = File(context.filesDir, "payment_receipts").apply { mkdirs() }
            val localFile = File(dir, "$id.jpg")
            runCatching {
                FileOutputStream(localFile).use { it.write(jpegBytes) }
                localReceiptPath = localFile.absolutePath
            }
            uploadedReceiptPath = uploadReceiptToStorage(
                driverId = driverId,
                paymentId = id,
                jpegBytes = jpegBytes
            ).getOrNull()
        }

        val remote = RemoteSubscriptionPaymentInsert(
            id = id,
            driverId = driverId,
            amountPaise = amountPaise,
            planMonths = safeMonths,
            utr = cleanUtr,
            status = "pending",
            planCode = cleanPlanCode,
            receiptUrl = uploadedReceiptPath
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
                submittedAtMs = MoneyAndDates.nowMs(),
                planCode = cleanPlanCode,
                receiptUrl = uploadedReceiptPath,
                localReceiptPath = localReceiptPath
            )
        )
    }

    private fun compressReceiptImage(uri: Uri): ByteArray? = runCatching {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        val maxSide = 1280
        var sample = 1
        while (bounds.outWidth / sample > maxSide || bounds.outHeight / sample > maxSide) {
            sample *= 2
        }
        val decoded = BitmapFactory.decodeByteArray(
            rawBytes,
            0,
            rawBytes.size,
            BitmapFactory.Options().apply { inSampleSize = sample }
        ) ?: return@runCatching null

        val ratio = minOf(
            1f,
            maxSide.toFloat() / decoded.width.coerceAtLeast(1),
            maxSide.toFloat() / decoded.height.coerceAtLeast(1)
        )
        val scaled = if (ratio < 1f) {
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * ratio).toInt().coerceAtLeast(1),
                (decoded.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else {
            decoded
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
        if (scaled !== decoded) scaled.recycle()
        decoded.recycle()
        out.toByteArray()
    }.getOrNull()

    private suspend fun uploadReceiptToStorage(
        driverId: String,
        paymentId: String,
        jpegBytes: ByteArray
    ): Result<String> = runCatching {
        val accessToken = client.auth.currentSessionOrNull()?.accessToken
            ?.takeIf { it.isNotBlank() }
            ?: error("Missing auth session for receipt upload")
        val objectPath = "$driverId/$paymentId.jpg"
        val url = "${SupabaseConfig.SUPABASE_URL.trimEnd('/')}/storage/v1/object/payment-receipts/$objectPath"
        val http = HttpClient(Android)
        try {
            val response = http.post(url) {
                header("apikey", SupabaseConfig.SUPABASE_PUBLISHABLE_KEY)
                header("Authorization", "Bearer $accessToken")
                header("x-upsert", "true")
                contentType(ContentType.Image.JPEG)
                setBody(jpegBytes)
            }
            if (!response.status.isSuccess()) {
                error("Storage upload failed (${response.status.value})")
            }
            "${SupabaseConfig.SUPABASE_URL.trimEnd('/')}/storage/v1/object/authenticated/payment-receipts/$objectPath"
        } finally {
            http.close()
        }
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
            var remoteSubPlanCode = ""
            runCatching {
                val subs = client.from("subscriptions").select {
                    filter { eq("driver_id", driverId) }
                }.decodeList<RemoteSubscription>()
                subs.firstOrNull()?.let {
                    dao.upsertSubscription(it.toEntity())
                    remoteSubPlanCode = it.planCode.trim()
                    if (remoteSubPlanCode.isNotBlank() && !remoteSubPlanCode.equals("trial", ignoreCase = true)) {
                        prefs.setActivePlanCode(remoteSubPlanCode)
                    }
                }
            }

            runCatching {
                val pays = client.from("subscription_payments").select {
                    filter { eq("driver_id", driverId) }
                }.decodeList<RemoteSubscriptionPayment>()
                if (pays.isNotEmpty()) {
                    val entities = pays.map { it.toEntity() }
                    dao.upsertSubscriptionPayments(entities)
                    val latestApproved = entities
                        .filter { it.status.equals("approved", ignoreCase = true) }
                        .maxByOrNull { it.reviewedAtMs ?: it.submittedAtMs }
                    if (latestApproved != null && latestApproved.planCode.isNotBlank()) {
                        if (remoteSubPlanCode.isBlank() || remoteSubPlanCode.equals("trial", ignoreCase = true)) {
                            prefs.setActivePlanCode(latestApproved.planCode)
                        } else {
                            val currentActive = prefs.current().activePlanCode
                            if (currentActive.isBlank() || currentActive.equals("trial", ignoreCase = true)) {
                                prefs.setActivePlanCode(latestApproved.planCode)
                            }
                        }
                    }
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
            cfgRows.firstOrNull()?.let { cfg ->
                dao.upsertPlanConfig(cfg.toEntity())
                if (cfg.paymentApiUrl.isNotBlank()) {
                    prefs.setRemotePaymentApiUrl(cfg.paymentApiUrl)
                }
            }
        }
        val plans = client.from("subscription_plans").select {
            filter { eq("is_active", true) }
        }.decodeList<RemoteSubscriptionPlan>()
            .sortedBy { it.sortOrder }
            .map { it.toConfig() }
        // Always mirror the authoritative database list (even if empty) — never keep stale defaults
        prefs.saveSubscriptionPlans(plans)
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
        // 1. Push outbox in bounded batches (parents first to avoid FK/RLS errors on fresh accounts)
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
        runCatching { ensureDriverRowSynced(forceCheck = false) }
        var firstPushError: Exception? = null
        val maxBatches = 6
        var batchIndex = 0
        while (batchIndex < maxBatches) {
            batchIndex++
            val batchNow = MoneyAndDates.nowMs()
            val ready = dao.getReadyOutboxItems(nowMs = batchNow, limit = 150)
                .sortedBy { tableOrder[it.entityType] ?: 10 }
            if (ready.isEmpty()) break

            val parentItems = ready.filter { (tableOrder[it.entityType] ?: 10) <= 2 }
            val studentDependentTypes = setOf("guardians", "attendance", "fee_invoices", "message_log")
            val dependentItems = ready.filter { it.entityType in studentDependentTypes }
            val otherItems = ready.filter { (tableOrder[it.entityType] ?: 10) > 2 && it.entityType !in studentDependentTypes }

            // 1a. Push drivers, schools, and students FIRST so parent rows exist on the server
            for (item in parentItems) {
                try {
                    pushOutboxItem(item, authUid)
                } catch (e: Exception) {
                    if (firstPushError == null) firstPushError = e
                }
            }

            // 1b. Verify student_id existence on the server before pushing attendance/guardians/invoices/message_log
            if (dependentItems.isNotEmpty()) {
                val studentIdByLocalId = dependentItems.associate { item ->
                    val obj = runCatching { json.decodeFromString<JsonObject>(item.payloadJson) }.getOrNull()
                    item.localId to obj?.get("student_id")?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
                }
                val neededStudentIds = studentIdByLocalId.values.filterNotNull().distinct()
                val serverStudentIds = if (neededStudentIds.isNotEmpty()) {
                    runCatching {
                        neededStudentIds.chunked(100).flatMap { chunk ->
                            client.from("students")
                                .select(Columns.list("id")) {
                                    filter { isIn("id", chunk) }
                                }
                                .decodeList<IdRow>()
                                .map { it.id }
                        }.toMutableSet()
                    }.getOrNull()
                } else {
                    mutableSetOf()
                }

                if (serverStudentIds != null) {
                    // Attempt immediate recovery for any student present locally but missing on the server
                    val missingIds = neededStudentIds.filter { it !in serverStudentIds }
                    for (missingId in missingIds) {
                        val localStudent = dao.getStudentById(missingId)
                        if (localStudent != null) {
                            val uploaded = runCatching {
                                client.from("students").upsert(localStudent.toRemote())
                                dao.deleteOutboxForEntity("students", missingId)
                                true
                            }.getOrDefault(false)
                            if (uploaded) {
                                serverStudentIds.add(missingId)
                            } else {
                                ensureStudentQueued(localStudent)
                            }
                        }
                    }
                }

                // Push valid child items; prune orphaned rows whose parent student no longer exists anywhere
                for (item in dependentItems) {
                    val sid = studentIdByLocalId[item.localId]
                    if (serverStudentIds != null && sid != null && sid !in serverStudentIds) {
                        handleMissingParentStudent(item, sid)
                        continue
                    }
                    try {
                        pushOutboxItem(item, authUid)
                    } catch (e: Exception) {
                        if (firstPushError == null) firstPushError = e
                    }
                }
            }

            // 1c. Push remaining items (holidays, expenses, templates, payments)
            for (item in otherItems) {
                try {
                    pushOutboxItem(item, authUid)
                } catch (e: Exception) {
                    if (firstPushError == null) firstPushError = e
                }
            }
            if (firstPushError != null || ready.size < 150) break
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
            lower.contains("23503") || lower.contains("violates foreign key constraint") ->
                "A record referenced a missing student on the server. Sync will re-upload valid students and clean up orphaned items automatically."
            lower.contains("jwt") || lower.contains("401") || lower.contains("not authenticated") ->
                "Session expired — please sign in again to sync."
            lower.contains("unknownhost") || lower.contains("unable to resolve host") || lower.contains("offline") ->
                "Offline — changes saved locally"
            raw.isBlank() -> "Sync failed — tap Retry"
            else -> raw.lines().first().take(160)
        }
    }

    private suspend fun ensureStudentQueued(student: com.example.data.local.StudentEntity) {
        if (dao.countStudentOutbox(student.id) > 0) {
            dao.resetStudentOutboxBackoff(student.id)
        } else {
            dao.enqueueOutbox(
                SyncOutboxEntity(
                    entityType = "students",
                    entityId = student.id,
                    operation = "upsert",
                    payloadJson = json.encodeToString(student.toRemote()),
                    expectedVersion = (student.version - 1).coerceAtLeast(0),
                    createdAtMs = MoneyAndDates.nowMs(),
                    nextAttemptAtMs = 0L
                )
            )
        }
    }

    /**
     * Handles a child record (attendance/guardians/fee_invoices/message_log) whose parent
     * student_id is missing on Supabase:
     *  - If the student still exists locally -> re-queue the student so both sync next cycle.
     *  - If the student was hard-deleted locally & remotely -> drop the orphaned outbox item
     *    (and prune orphaned attendance/guardian/message rows) so sync never loops 409 forever.
     */
    private suspend fun handleMissingParentStudent(item: SyncOutboxEntity, studentId: String) {
        val localStudent = dao.getStudentById(studentId)
        if (localStudent != null) {
            ensureStudentQueued(localStudent)
            dao.updateOutboxRetry(
                localId = item.localId,
                retryCount = item.retryCount + 1,
                nextAttemptAtMs = MoneyAndDates.nowMs() + 15_000L,
                lastError = "Waiting for student record to finish syncing"
            )
        } else {
            when (item.entityType) {
                "attendance" -> dao.deleteAttendanceById(item.entityId)
                "guardians" -> dao.deleteGuardianById(item.entityId)
                "message_log" -> dao.deleteMessageLogById(item.entityId)
            }
            dao.deleteOutboxItem(item.localId)
        }
    }

    private fun isStudentForeignKeyError(e: Throwable): Boolean {
        val msg = e.message.orEmpty().lowercase()
        return msg.contains("student_id_fkey") ||
            (msg.contains("23503") && msg.contains("student")) ||
            (msg.contains("violates foreign key constraint") && msg.contains("student"))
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
            // Race-condition safety net: if student was deleted right before upsert, clean up or re-queue student instead of looping 409
            if (isStudentForeignKeyError(e) && item.entityType in setOf("attendance", "guardians", "fee_invoices", "message_log")) {
                val obj = runCatching { json.decodeFromString<JsonObject>(item.payloadJson) }.getOrNull()
                val sid = obj?.get("student_id")?.jsonPrimitive?.content
                if (!sid.isNullOrBlank()) {
                    handleMissingParentStudent(item, sid)
                    return
                }
            }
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
