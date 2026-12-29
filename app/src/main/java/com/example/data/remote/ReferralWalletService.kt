package com.example.data.remote

import com.example.config.SupabaseConfig
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.time.Instant

@Serializable
data class ReferralInfo(
    @SerialName("code") val code: String = "",
    @SerialName("has_referrer") val hasReferrer: Boolean = false,
    @SerialName("balance_paise") val balancePaise: Long = 0L,
    @SerialName("direct_referrals") val directReferrals: Int = 0
)

enum class ApplyReferralStatus(val rawCode: String, val userMessage: String, val isSuccess: Boolean = false) {
    OK("OK", "Referral code applied! Rewards unlock when your first plan is activated.", true),
    INVALID_CODE("INVALID_CODE", "That referral code doesn't exist. Double-check the 8 characters and try again."),
    SELF_REFERRAL("SELF_REFERRAL", "You cannot use your own referral code."),
    ALREADY_APPLIED("ALREADY_APPLIED", "A referral code has already been applied to your account."),
    ALREADY_SUBSCRIBED("ALREADY_SUBSCRIBED", "Referral codes can only be applied before your first paid subscription."),
    CIRCULAR_REFERRAL("CIRCULAR_REFERRAL", "This referral code creates a loop and cannot be applied."),
    NOT_A_DRIVER("NOT_A_DRIVER", "Your driver profile isn't ready yet. Please save your profile and try again."),
    UNKNOWN("UNKNOWN", "Could not apply referral code. Please try again.");

    companion object {
        fun fromRaw(raw: String?): ApplyReferralStatus {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.rawCode == clean } ?: UNKNOWN
        }
    }
}

@Serializable
data class WalletTransactionItem(
    val id: String = "",
    val type: String = "reward", // reward, debit, refund
    val amountPaise: Long = 0L,
    val description: String = "",
    val createdAtMs: Long = 0L
) {
    val isCredit: Boolean
        get() {
            val t = type.lowercase()
            return t == "reward" || t == "refund" || t == "credit" || (t != "debit" && amountPaise >= 0L)
        }
}

@Serializable
data class EdgePayCreateRequest(
    val action: String = "create",
    @SerialName("plan_code") val planCode: String,
    @SerialName("use_wallet") val useWallet: Boolean
)

@Serializable
data class EdgePayVerifyRequest(
    val action: String = "verify",
    @SerialName("payment_id") val paymentId: String
)

data class EdgePayResult(
    val status: String, // "approved", "pending", "rejected", "failed", "cancelled"
    val paymentId: String = "",
    val keyId: String = "",
    val orderId: String = "",
    val amountPaise: Long = 0L,
    val currency: String = "INR",
    val walletUsedPaise: Long = 0L,
    val planCode: String = "",
    val message: String = "",
    val errorCode: String = ""
)

class EdgePayException(
    val code: String,
    override val message: String
) : Exception(message)

/**
 * Referral, read-only Wallet history, and Supabase Edge Function (`autosaathi-pay`) client.
 *
 * Security invariants:
 * - Zero Razorpay secrets in the app. `key_id` and `order_id` come solely from `autosaathi-pay`.
 * - App NEVER writes to `wallet_transactions` or modifies wallet balance directly.
 * - Online only: payments are never queued for offline sync.
 */
object ReferralWalletService {
    const val PENDING_PAYMENT_MAX_AGE_MS: Long = 24L * 60L * 60L * 1000L
    const val REFERRAL_CODE_LENGTH: Int = 8
    private val REFERRAL_CODE_REGEX = Regex("^[0-9A-F]{8}$")

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }

    private val httpClient by lazy {
        HttpClient(Android) {
            engine {
                connectTimeout = 15_000
                socketTimeout = 25_000
            }
        }
    }

    private val edgePayUrl: String
        get() = "${SupabaseConfig.SUPABASE_URL.trimEnd('/')}/functions/v1/autosaathi-pay"

    fun sanitizeReferralInput(raw: String): String =
        raw.uppercase()
            .filter { it in '0'..'9' || it in 'A'..'F' }
            .take(REFERRAL_CODE_LENGTH)

    fun isValidReferralCode(raw: String): Boolean =
        REFERRAL_CODE_REGEX.matches(raw.trim().uppercase())

    fun sanitizeGatewayErrorText(raw: String?): String {
        val clean = raw?.trim().orEmpty()
        if (clean.isBlank()) return ""
        val extracted = if (clean.startsWith("{")) {
            val root = runCatching { json.parseToJsonElement(clean) as? JsonObject }.getOrNull()
            val errObj = root?.get("error") as? JsonObject ?: root
            (errObj?.get("description") ?: errObj?.get("message") ?: errObj?.get("reason"))
                ?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        } else {
            clean
        }
        return extracted
            .replace(Regex("\\brazorpay\\b", RegexOption.IGNORE_CASE), "online checkout")
            .trim()
    }

    fun mapEdgePayError(rawCode: String?, rawMessage: String? = null): String {
        val code = rawCode?.trim()?.uppercase().orEmpty()
        val msgUpper = rawMessage?.trim()?.uppercase().orEmpty()
        val matched = listOf(code, msgUpper).firstNotNullOfOrNull { candidate ->
            when {
                candidate.contains("NOT_A_DRIVER") ->
                    "Driver account not found. Please sign in and save your driver profile first."
                candidate.contains("BLOCKED") ->
                    "Your account is currently blocked. Please contact AutoSaathi support."
                candidate.contains("INVALID_PLAN") ->
                    "Selected plan is no longer available. Please refresh plans and pick another."
                candidate.contains("RAZORPAY_NOT_CONFIGURED") ->
                    "Online payments aren't enabled on the server yet. Please contact AutoSaathi support."
                candidate.contains("UNAUTHORIZED") || candidate.contains("INVALID JWT") || candidate.contains("JWT") ->
                    "Session expired. Please sign in again to continue."
                candidate.contains("PAYMENT_NOT_FOUND") ->
                    "Could not locate that payment record. Please start a fresh payment."
                else -> null
            }
        }
        if (matched != null) return matched
        val cleanMsg = sanitizeGatewayErrorText(rawMessage)
        return cleanMsg.ifBlank { "Payment request failed. Please check your internet connection and retry." }
    }

    fun isNotADriverError(err: Throwable?): Boolean {
        val msg = err?.message.orEmpty()
        return msg.contains("NOT_A_DRIVER", ignoreCase = true)
    }

    /**
     * Converts raw Supabase / PostgREST RPC exceptions into clean, readable driver messages
     * without leaking HTTP URLs, Authorization headers, or Postgres error codes.
     */
    fun formatReferralError(err: Throwable): String {
        val raw = err.message.orEmpty()
        val upper = raw.uppercase()
        return when {
            upper.contains("NOT_A_DRIVER") ->
                "Your driver profile wasn't synced on the server yet. We tried syncing it — please tap Retry or save your Profile Settings once."
            upper.contains("BLOCKED") ->
                "Your account is currently blocked. Please contact AutoSaathi support."
            upper.contains("JWT") || upper.contains("UNAUTHORIZED") || upper.contains("401") ->
                "Session expired. Please sign in again."
            upper.contains("PGRST202") || upper.contains("COULD NOT FIND THE FUNCTION") ->
                "Referral service is temporarily unavailable. Please try again shortly."
            upper.contains("UNKNOWNHOST") || upper.contains("UNABLE TO RESOLVE HOST") ||
                upper.contains("NETWORK") || upper.contains("TIMEOUT") ->
                "No internet connection. Please connect and tap Retry."
            else -> {
                val stripped = raw
                    .substringBefore("\nURL:")
                    .substringBefore("URL:")
                    .substringBefore("Code:")
                    .substringBefore("Headers:")
                    .trim()
                stripped.ifBlank { "Could not load referral details. Please tap Retry." }
                    .take(140)
            }
        }
    }

    /**
     * Calls `autosaathi.get_my_referral()` RPC.
     * Supports both single JSON object and single-element array responses defensively.
     */
    suspend fun fetchMyReferral(): Result<ReferralInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val res = SupabaseClientProvider.client.postgrest.rpc("get_my_referral") {
                schema = SupabaseConfig.SUPABASE_SCHEMA
            }
            val element = runCatching { json.parseToJsonElement(res.data) }.getOrNull()
                ?: error("Unexpected response from get_my_referral")
            val obj: JsonObject = when (element) {
                is JsonObject -> element
                is JsonArray -> element.firstOrNull() as? JsonObject
                    ?: error("Empty referral response")
                else -> error("Invalid referral data format")
            }
            ReferralInfo(
                code = (obj["code"] ?: obj["referral_code"])?.jsonPrimitive?.contentOrNull?.trim()?.uppercase().orEmpty(),
                hasReferrer = (obj["has_referrer"] ?: obj["referred"])?.jsonPrimitive?.booleanOrNull ?: false,
                balancePaise = (obj["balance_paise"] ?: obj["wallet_balance_paise"])?.jsonPrimitive?.longOrNull ?: 0L,
                directReferrals = (obj["direct_referrals"] ?: obj["referral_count"])?.jsonPrimitive?.intOrNull ?: 0
            )
        }
    }

    /**
     * Calls `autosaathi.apply_referral_code(p_code)` RPC.
     */
    suspend fun applyReferralCode(rawCode: String): Result<ApplyReferralStatus> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = rawCode.trim().uppercase()
            require(isValidReferralCode(clean)) {
                "Referral code must be exactly 8 characters (0-9 and A-F)."
            }
            val res = SupabaseClientProvider.client.postgrest.rpc(
                function = "apply_referral_code",
                parameters = buildJsonObject {
                    put("p_code", clean)
                }
            ) {
                schema = SupabaseConfig.SUPABASE_SCHEMA
            }
            val rawStatus = extractRpcStatusString(res.data)
            ApplyReferralStatus.fromRaw(rawStatus)
        }
    }

    private fun extractRpcStatusString(rawBody: String): String {
        val trimmed = rawBody.trim()
        val parsed = runCatching { json.parseToJsonElement(trimmed) }.getOrNull()
        return when (parsed) {
            is JsonPrimitive -> parsed.contentOrNull.orEmpty()
            is JsonObject -> (parsed["apply_referral_code"] ?: parsed["status"] ?: parsed["result"] ?: parsed["code"])
                ?.jsonPrimitive?.contentOrNull.orEmpty()
            is JsonArray -> parsed.firstOrNull()?.let { first ->
                when (first) {
                    is JsonPrimitive -> first.contentOrNull.orEmpty()
                    is JsonObject -> (first["apply_referral_code"] ?: first["status"] ?: first["result"] ?: first["code"])
                        ?.jsonPrimitive?.contentOrNull.orEmpty()
                    else -> ""
                }
            }.orEmpty()
            else -> trimmed.trim('"')
        }
    }

    /**
     * Read-only wallet transaction ledger from `autosaathi.wallet_transactions`.
     */
    suspend fun fetchWalletTransactions(): Result<List<WalletTransactionItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val rows = SupabaseClientProvider.client.from("wallet_transactions").select {
                order("created_at", Order.DESCENDING)
                limit(100)
            }.decodeList<JsonObject>()

            rows.mapIndexed { idx, obj ->
                val rawType = (obj["type"] ?: obj["kind"] ?: obj["tx_type"] ?: obj["transaction_type"])
                    ?.jsonPrimitive?.contentOrNull?.trim()?.lowercase().orEmpty().ifBlank { "reward" }
                val amount = (obj["amount_paise"] ?: obj["amount"])?.jsonPrimitive?.longOrNull ?: 0L
                val desc = (obj["description"] ?: obj["note"] ?: obj["reason"])?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    .ifBlank {
                        when (rawType) {
                            "reward" -> "Referral reward"
                            "debit" -> "Used for subscription"
                            "refund" -> "Wallet refund"
                            else -> rawType.replaceFirstChar { it.uppercase() }
                        }
                    }
                val createdAtRaw = obj["created_at"]?.jsonPrimitive?.contentOrNull
                WalletTransactionItem(
                    id = obj["id"]?.jsonPrimitive?.contentOrNull ?: "tx_$idx",
                    type = rawType,
                    amountPaise = amount,
                    description = desc,
                    createdAtMs = parseIsoToEpochMs(createdAtRaw)
                )
            }
        }
    }

    /**
     * Calls Edge Function `autosaathi-pay` with `{"action":"create","plan_code":"...","use_wallet":true|false}`.
     */
    suspend fun createSubscriptionOrder(
        accessToken: String,
        planCode: String,
        useWallet: Boolean
    ): Result<EdgePayResult> = withContext(Dispatchers.IO) {
        runCatching {
            require(accessToken.isNotBlank()) { "Session expired. Please sign in again." }
            val body = json.encodeToString(
                EdgePayCreateRequest(
                    action = "create",
                    planCode = planCode.trim().lowercase(),
                    useWallet = useWallet
                )
            )
            val responseText = postEdgePay(accessToken, body)
            parseEdgePayResponse(responseText)
        }
    }

    /**
     * Calls Edge Function `autosaathi-pay` with `{"action":"verify","payment_id":"..."}`.
     */
    suspend fun verifySubscriptionPayment(
        accessToken: String,
        paymentId: String
    ): Result<EdgePayResult> = withContext(Dispatchers.IO) {
        runCatching {
            require(accessToken.isNotBlank()) { "Session expired. Please sign in again." }
            require(paymentId.isNotBlank()) { "Missing payment ID." }
            val body = json.encodeToString(
                EdgePayVerifyRequest(
                    action = "verify",
                    paymentId = paymentId.trim()
                )
            )
            val responseText = postEdgePay(accessToken, body)
            parseEdgePayResponse(responseText)
        }
    }

    private suspend fun postEdgePay(accessToken: String, payloadJson: String): String {
        val response = try {
            httpClient.post(edgePayUrl) {
                header(HttpHeaders.Authorization, "Bearer $accessToken")
                header("apikey", SupabaseConfig.SUPABASE_PUBLISHABLE_KEY)
                contentType(ContentType.Application.Json)
                setBody(payloadJson)
            }
        } catch (e: UnknownHostException) {
            throw EdgePayException("NETWORK_ERROR", "No internet connection. Online payment requires an active connection.")
        } catch (e: SocketTimeoutException) {
            throw EdgePayException("TIMEOUT", "Payment server took too long to respond. Please check status and retry.")
        } catch (e: IOException) {
            throw EdgePayException("NETWORK_ERROR", "Network error while contacting payment server. Please try again.")
        }

        val raw = response.bodyAsText()
        if (response.status.value !in 200..299) {
            val obj = runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull()
            val errCode = (obj?.get("error") ?: obj?.get("code"))?.jsonPrimitive?.contentOrNull.orEmpty()
            val errMsg = (obj?.get("message") ?: obj?.get("error"))?.jsonPrimitive?.contentOrNull.orEmpty()
            throw EdgePayException(
                code = errCode.ifBlank { "HTTP_${response.status.value}" },
                message = mapEdgePayError(errCode, errMsg)
            )
        }
        return raw
    }

    private fun parseEdgePayResponse(raw: String): EdgePayResult {
        val obj = runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull()
            ?: throw EdgePayException("INVALID_RESPONSE", "Unexpected response from payment server.")

        val errorCode = (obj["error"] ?: obj["error_code"])?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val status = obj["status"]?.jsonPrimitive?.contentOrNull?.trim()?.lowercase().orEmpty()
        val message = (obj["message"] ?: obj["detail"])?.jsonPrimitive?.contentOrNull?.trim().orEmpty()

        if (errorCode.isNotBlank() && status.isBlank()) {
            throw EdgePayException(errorCode, mapEdgePayError(errorCode, message.ifBlank { errorCode }))
        }
        if (status.isBlank()) {
            throw EdgePayException("INVALID_RESPONSE", "Missing payment status from server.")
        }
        return EdgePayResult(
            status = status,
            paymentId = obj["payment_id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
            keyId = obj["key_id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
            orderId = obj["order_id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
            amountPaise = (obj["amount_paise"] ?: obj["amount"])?.jsonPrimitive?.longOrNull ?: 0L,
            currency = obj["currency"]?.jsonPrimitive?.contentOrNull?.trim()?.ifBlank { "INR" } ?: "INR",
            walletUsedPaise = obj["wallet_used_paise"]?.jsonPrimitive?.longOrNull ?: 0L,
            planCode = obj["plan_code"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
            message = message,
            errorCode = errorCode
        )
    }

    private fun parseIsoToEpochMs(raw: String?): Long {
        val clean = raw?.trim().orEmpty()
        if (clean.isBlank()) return System.currentTimeMillis()
        clean.toLongOrNull()?.let { num ->
            return if (num in 1_000_000_000L..99_999_999_999L) num * 1000L else num
        }
        runCatching { return Instant.parse(clean).toEpochMilli() }
        val normalized = clean.replace(' ', 'T').let { s ->
            when {
                s.endsWith("+00") -> "${s}:00"
                s.endsWith("-00") -> "${s}:00"
                Regex("[+-]\\d{2}$").containsMatchIn(s) -> "$s:00"
                else -> s
            }
        }
        runCatching { return java.time.OffsetDateTime.parse(normalized).toInstant().toEpochMilli() }
        return System.currentTimeMillis()
    }
}
