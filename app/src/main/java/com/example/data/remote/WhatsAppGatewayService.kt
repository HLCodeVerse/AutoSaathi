package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

@Serializable
data class WhatsAppOtpSendPayload(
    @SerialName("number") val number: String,
    @SerialName("otp") val otp: String,
    @SerialName("brand") val brand: String = "AutoSaathi",
    @SerialName("text") val text: String? = null,
    @SerialName("expires_minutes") val expiresMinutes: Int = 10,
    @SerialName("instance") val instance: String = "hl"
)

@Serializable
data class WhatsAppTextSendPayload(
    @SerialName("number") val number: String,
    @SerialName("text") val text: String
)

sealed interface WhatsAppOtpResult {
    data class Success(val message: String, val referenceId: String = "") : WhatsAppOtpResult
    data class Error(val message: String, val isRetryable: Boolean = true) : WhatsAppOtpResult
}

private class HttpStatusException(val code: Int, override val message: String) : Exception(message)

/**
 * Client for the messaging gateway (gateway.js + Evolution API v2).
 * Uses bounded timeouts, clean connection disposal, cold-start retry, and
 * endpoint fallback without leaking raw server payloads.
 */
object WhatsAppGatewayService {
    const val BASE_URL = "https://claude-kv0j.onrender.com"
    const val API_KEY = "evol_whatsapp_api_secret_key_2026"
    const val DEFAULT_INSTANCE = "hl"
    const val CONNECT_TIMEOUT_MS = 20_000
    const val READ_TIMEOUT_MS = 30_000
    const val FALLBACK_TIMEOUT_MS = 20_000

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }

    /**
     * Sends a 6-digit verification code to the driver's mobile number.
     * The gateway prepends India country code 91 when 10 digits are provided.
     */
    suspend fun sendOtp(
        rawPhoneNumber: String,
        otpCode: String,
        brand: String = "AutoSaathi"
    ): WhatsAppOtpResult = withContext(Dispatchers.IO) {
        val cleanDigits = rawPhoneNumber.filter(Char::isDigit)
        val formattedNumber = when {
            cleanDigits.length == 10 -> cleanDigits
            cleanDigits.length == 12 && cleanDigits.startsWith("91") -> cleanDigits.takeLast(10)
            cleanDigits.length > 10 -> cleanDigits.takeLast(10)
            else -> return@withContext WhatsAppOtpResult.Error(
                "Enter a valid 10-digit mobile number.",
                isRetryable = false
            )
        }

        val cleanOtp = otpCode.filter(Char::isDigit)
        if (cleanOtp.length != 6) {
            return@withContext WhatsAppOtpResult.Error(
                "Unable to generate verification code. Please try again.",
                isRetryable = true
            )
        }

        val messageText = "*AutoSaathi Verification*\n\n" +
            "Your verification code is: *$cleanOtp*\n\n" +
            "Valid for 10 minutes. Do not share this code."

        val payload = WhatsAppOtpSendPayload(
            number = formattedNumber,
            otp = cleanOtp,
            brand = brand,
            text = messageText,
            expiresMinutes = 10,
            instance = DEFAULT_INSTANCE
        )

        // Primary /otp/send call (auto-revives offline session on gateway)
        var primaryResult = postJson(
            path = "/otp/send",
            bodyJson = json.encodeToString(payload),
            connectTimeoutMs = CONNECT_TIMEOUT_MS,
            readTimeoutMs = READ_TIMEOUT_MS
        )

        // Short retry if Render returns a transient gateway wake-up code
        val firstEx = primaryResult.exceptionOrNull()
        if (firstEx is HttpStatusException && firstEx.code in setOf(502, 503, 504)) {
            delay(1_200L)
            primaryResult = postJson(
                path = "/otp/send",
                bodyJson = json.encodeToString(payload),
                connectTimeoutMs = FALLBACK_TIMEOUT_MS,
                readTimeoutMs = FALLBACK_TIMEOUT_MS
            )
        }

        if (primaryResult.isSuccess) {
            val responseBody = primaryResult.getOrNull().orEmpty()
            val bodyError = extractLogicalError(responseBody)
            if (bodyError != null) {
                return@withContext WhatsAppOtpResult.Error(
                    toFriendlyErrorMessage(bodyError),
                    isRetryable = true
                )
            }
            return@withContext WhatsAppOtpResult.Success("Verification code sent.")
        }

        val primaryEx = primaryResult.exceptionOrNull()
        // If there's no internet or DNS failure, return immediately instead of waiting on fallback
        if (primaryEx is UnknownHostException || primaryEx is ConnectException) {
            return@withContext WhatsAppOtpResult.Error(
                "No internet connection. Check your network and try again.",
                isRetryable = true
            )
        }

        // If the primary request already timed out on cold start, don't block another 30s on fallback
        if (primaryEx is SocketTimeoutException) {
            return@withContext WhatsAppOtpResult.Error(
                "Request timed out. Please resend the code.",
                isRetryable = true
            )
        }

        // Fallback: direct /message/sendText/{instance} if /otp/send returned an endpoint error
        val fallbackPayload = WhatsAppTextSendPayload(
            number = "91$formattedNumber",
            text = messageText
        )
        val fallbackResult = postJson(
            path = "/message/sendText/$DEFAULT_INSTANCE",
            bodyJson = json.encodeToString(fallbackPayload),
            connectTimeoutMs = FALLBACK_TIMEOUT_MS,
            readTimeoutMs = FALLBACK_TIMEOUT_MS
        )
        if (fallbackResult.isSuccess && extractLogicalError(fallbackResult.getOrNull().orEmpty()) == null) {
            return@withContext WhatsAppOtpResult.Success("Verification code sent.")
        }

        val friendlyMsg = when (primaryEx) {
            is HttpStatusException -> when (primaryEx.code) {
                401, 403 -> "Verification service unavailable. Please try again later."
                429 -> "Too many requests. Please wait a moment and try again."
                in 500..599 -> "Verification service is temporarily busy. Please try again."
                else -> toFriendlyErrorMessage(primaryEx.message)
            }
            else -> toFriendlyErrorMessage(primaryEx?.message)
        }
        WhatsAppOtpResult.Error(friendlyMsg, isRetryable = true)
    }

    internal fun extractLogicalError(responseBody: String): String? {
        if (responseBody.isBlank()) return null
        return runCatching {
            val obj = json.parseToJsonElement(responseBody) as? JsonObject ?: return null
            val okFlag = obj["ok"]?.jsonPrimitive?.booleanOrNull
            val successFlag = obj["success"]?.jsonPrimitive?.booleanOrNull
            val errText = obj["error"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
                ?: obj["message"]?.jsonPrimitive?.content?.takeIf {
                    (okFlag == false || successFlag == false) && it.isNotBlank()
                }
            if (okFlag == false || successFlag == false || errText != null) {
                errText ?: "Unable to send verification code. Please try again."
            } else {
                null
            }
        }.getOrNull()
    }

    internal fun toFriendlyErrorMessage(raw: String?): String {
        val clean = raw?.trim().orEmpty()
        if (clean.isBlank()) return "Unable to send verification code. Please try again."
        val lower = clean.lowercase()
        return when {
            lower.contains("timeout") -> "Request timed out. Please resend the code."
            lower.contains("unable to resolve host") || lower.contains("no address") || lower.contains("network") ->
                "No internet connection. Check your network and try again."
            lower.contains("exists") && lower.contains("false") ->
                "This number is not reachable. Check the number and try again."
            lower.contains("not connected") || lower.contains("disconnected") || lower.contains("closed") ->
                "Verification service is reconnecting. Please try again in a moment."
            clean.length > 120 || clean.startsWith("{") || clean.startsWith("<") ->
                "Unable to send verification code. Please try again."
            else -> clean
        }
    }

    private fun postJson(
        path: String,
        bodyJson: String,
        connectTimeoutMs: Int,
        readTimeoutMs: Int
    ): Result<String> = runCatching {
        val url = URL("${BASE_URL.trimEnd('/')}$path")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            doInput = true
            doOutput = true
            setRequestProperty("apikey", API_KEY)
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
        }

        try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(bodyJson)
                writer.flush()
            }

            val responseCode = conn.responseCode
            val stream = if (responseCode in 200..299) conn.inputStream else conn.errorStream
            val responseText = if (stream != null) {
                runCatching {
                    BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
                }.getOrDefault("")
            } else {
                ""
            }

            if (responseCode !in 200..299) {
                val parsedMsg = runCatching {
                    val elem = json.parseToJsonElement(responseText) as? JsonObject
                    elem?.get("message")?.jsonPrimitive?.content
                        ?: elem?.get("error")?.jsonPrimitive?.content
                }.getOrNull()
                throw HttpStatusException(
                    code = responseCode,
                    message = parsedMsg?.takeIf { it.isNotBlank() } ?: "Unable to send verification code. Please try again."
                )
            }

            responseText
        } finally {
            conn.disconnect()
        }
    }
}
