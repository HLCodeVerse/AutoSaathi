package com.example.data.remote

import com.example.BuildConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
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

/**
 * Communicates with the AutoSaathi payment server for secure Razorpay order creation
 * and server-side HMAC-SHA256 payment signature verification.
 *
 * The Razorpay Key Secret is NEVER stored in or transmitted to the Android app.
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

    fun paymentServerBaseUrl(): String =
        BuildConfig.PAYMENT_API_BASE_URL.trim().trim('"').trimEnd('/')

    fun isConfigured(): Boolean {
        val url = paymentServerBaseUrl()
        return url.startsWith("https://", ignoreCase = true) ||
            url.startsWith("http://localhost", ignoreCase = true) ||
            url.startsWith("http://10.0.2.2", ignoreCase = true)
    }

    suspend fun createOrder(
        planCode: String,
        accessToken: String
    ): Result<RazorpayOrderResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = paymentServerBaseUrl()
            require(isConfigured()) {
                "Online payment server is not configured yet. Please set PAYMENT_API_BASE_URL or pay via Manual UPI / QR."
            }
            require(accessToken.isNotBlank()) {
                "Session expired. Please sign in again to pay."
            }

            val response = client.post("$baseUrl/api/razorpay/create-order") {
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
        accessToken: String
    ): Result<RazorpayVerifyResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = paymentServerBaseUrl()
            require(isConfigured()) {
                "Online payment server is not configured."
            }
            require(accessToken.isNotBlank()) {
                "Session expired. Please sign in again to verify payment."
            }

            val response = client.post("$baseUrl/api/razorpay/verify") {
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
