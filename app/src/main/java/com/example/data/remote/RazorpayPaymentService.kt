package com.example.data.remote

import com.example.BuildConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.URI

@Serializable
data class CreateRazorpayOrderRequest(
    @SerialName("plan_code") val planCode: String
)

@Serializable
data class RazorpayOrderResponse(
    @SerialName("key_id") val keyId: String = "",
    @SerialName("order_id") val orderId: String = "",
    @SerialName("amount_paise") val amountPaise: Long = 0L,
    @SerialName("currency") val currency: String = "INR",
    @SerialName("plan_code") val planCode: String = "",
    @SerialName("plan_name") val planName: String = "",
    @SerialName("merchant_name") val merchantName: String = "AutoSaathi",
    @SerialName("description") val description: String = "",
    @SerialName("driver_name") val driverName: String = "",
    @SerialName("driver_email") val driverEmail: String = "",
    @SerialName("driver_phone") val driverPhone: String = ""
)

@Serializable
data class VerifyRazorpayPaymentRequest(
    @SerialName("razorpay_order_id") val razorpayOrderId: String,
    @SerialName("razorpay_payment_id") val razorpayPaymentId: String,
    @SerialName("razorpay_signature") val razorpaySignature: String
)

@Serializable
data class RazorpayVerifyResponse(
    @SerialName("ok") val ok: Boolean = false,
    @SerialName("status") val status: String = "",
    @SerialName("payment_id") val paymentId: String = "",
    @SerialName("order_id") val orderId: String = "",
    @SerialName("paid_until") val paidUntil: String = "",
    @SerialName("plan_code") val planCode: String = "",
    @SerialName("days_added") val daysAdded: Int = 0,
    @SerialName("already_approved") val alreadyApproved: Boolean = false
)

@Serializable
private data class RazorpayApiError(
    @SerialName("error") val error: String? = null
)

@Serializable
private data class RazorpayStatusResponse(
    @SerialName("ok") val ok: Boolean = false,
    @SerialName("razorpay_configured") val razorpayConfigured: Boolean = false
)

/**
 * Communicates with the AutoSaathi payment server for secure Razorpay order creation
 * and server-side HMAC-SHA256 payment signature verification.
 *
 * The Razorpay Key Secret is NEVER stored in or transmitted to the Android app.
 *
 * Payment server URL resolution order (public HTTPS URL only):
 *  1) In-app saved override (set directly from Subscription screen)
 *  2) Remote DB `autosaathi.plan_config.payment_api_url` (synced from Admin Panel)
 *  3) Build-time `BuildConfig.PAYMENT_API_BASE_URL` (from .env / Secrets)
 */
object RazorpayPaymentService {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val client by lazy {
        HttpClient(Android) {
            engine {
                connectTimeout = 15_000
                socketTimeout = 25_000
            }
        }
    }

    fun normalizeServerUrl(raw: String): String {
        val cleaned = raw.trim().trim('"', '\'').trimEnd('/')
        if (cleaned.isBlank()) return ""
        val withScheme = if (cleaned.startsWith("http://", ignoreCase = true) ||
            cleaned.startsWith("https://", ignoreCase = true)
        ) {
            cleaned
        } else {
            "https://$cleaned"
        }
        return withScheme.trimEnd('/')
    }

    fun isValidServerUrl(raw: String): Boolean {
        val url = normalizeServerUrl(raw)
        if (url.isBlank()) return false
        val isAllowedScheme = url.startsWith("https://", ignoreCase = true) ||
            url.startsWith("http://localhost", ignoreCase = true) ||
            url.startsWith("http://10.0.2.2", ignoreCase = true)
        if (!isAllowedScheme) return false
        val host = runCatching { URI(url).host.orEmpty() }.getOrDefault("")
        return host.isNotBlank() && !host.contains(" ")
    }

    fun resolveBaseUrl(
        overrideUrl: String = "",
        remoteConfigUrl: String = ""
    ): String {
        listOf(
            overrideUrl,
            remoteConfigUrl,
            BuildConfig.PAYMENT_API_BASE_URL
        ).forEach { candidate ->
            val normalized = normalizeServerUrl(candidate)
            if (isValidServerUrl(normalized)) return normalized
        }
        return ""
    }

    fun displayHost(url: String): String =
        runCatching { URI(normalizeServerUrl(url)).host.orEmpty() }
            .getOrDefault("")
            .ifBlank { normalizeServerUrl(url) }

    fun isConfigured(
        overrideUrl: String = "",
        remoteConfigUrl: String = ""
    ): Boolean = resolveBaseUrl(overrideUrl, remoteConfigUrl).isNotBlank()

    suspend fun testServerConnection(rawUrl: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = normalizeServerUrl(rawUrl)
            require(isValidServerUrl(baseUrl)) {
                "Enter a valid HTTPS URL (e.g. https://your-admin-panel.vercel.app)."
            }
            val response = client.get("$baseUrl/api/razorpay/status")
            if (!response.status.isSuccess()) {
                error("Server responded with HTTP ${response.status.value}. Make sure your latest admin-panel is deployed on Vercel.")
            }
            val raw = response.bodyAsText()
            val status = runCatching { json.decodeFromString<RazorpayStatusResponse>(raw) }.getOrNull()
            if (status == null || !status.ok) {
                error("Unexpected response from server. Verify the Vercel URL is correct.")
            }
            if (!status.razorpayConfigured) {
                error("Server is online, but RAZORPAY_KEY_ID or RAZORPAY_KEY_SECRET is not set in Vercel Environment Variables yet.")
            }
            baseUrl
        }
    }

    suspend fun createOrder(
        planCode: String,
        accessToken: String,
        baseUrl: String
    ): Result<RazorpayOrderResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val normalizedBase = normalizeServerUrl(baseUrl)
            require(isValidServerUrl(normalizedBase)) {
                "Tap \"Set Server URL\" to connect your AutoSaathi Vercel payment server, or pay via Manual UPI / QR."
            }
            require(accessToken.isNotBlank()) {
                "Session expired. Please sign in again to pay."
            }

            val response = client.post("$normalizedBase/api/razorpay/create-order") {
                header(HttpHeaders.Authorization, "Bearer $accessToken")
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(CreateRazorpayOrderRequest(planCode = planCode)))
            }
            val raw = response.bodyAsText()
            if (!response.status.isSuccess()) {
                val msg = runCatching { json.decodeFromString<RazorpayApiError>(raw).error }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: "Could not start Razorpay checkout (HTTP ${response.status.value})."
                error(msg)
            }
            val order = json.decodeFromString<RazorpayOrderResponse>(raw)
            require(order.keyId.isNotBlank() && order.orderId.isNotBlank() && order.amountPaise > 0L) {
                "Invalid payment order returned by server."
            }
            order
        }
    }

    suspend fun verifyPayment(
        orderId: String,
        paymentId: String,
        signature: String,
        accessToken: String,
        baseUrl: String
    ): Result<RazorpayVerifyResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val normalizedBase = normalizeServerUrl(baseUrl)
            require(isValidServerUrl(normalizedBase)) {
                "Online payment server URL is not configured."
            }
            require(accessToken.isNotBlank()) {
                "Session expired. Please sign in again to verify payment."
            }

            val response = client.post("$normalizedBase/api/razorpay/verify") {
                header(HttpHeaders.Authorization, "Bearer $accessToken")
                contentType(ContentType.Application.Json)
                setBody(
                    json.encodeToString(
                        VerifyRazorpayPaymentRequest(
                            razorpayOrderId = orderId,
                            razorpayPaymentId = paymentId,
                            razorpaySignature = signature
                        )
                    )
                )
            }
            val raw = response.bodyAsText()
            if (!response.status.isSuccess()) {
                val msg = runCatching { json.decodeFromString<RazorpayApiError>(raw).error }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: "Payment verification failed (HTTP ${response.status.value})."
                error(msg)
            }
            val verified = json.decodeFromString<RazorpayVerifyResponse>(raw)
            require(verified.ok) {
                "Payment could not be verified by server."
            }
            verified
        }
    }
}
