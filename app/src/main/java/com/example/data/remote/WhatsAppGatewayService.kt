package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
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

/**
 * Client for the WhatsApp Gateway (gateway.js + Evolution API v2).
 * Proxies OTP and message delivery over HTTP REST with 35-second timeout
 * to handle gateway auto-revive and cold starts seamlessly.
 */
object WhatsAppGatewayService {
    const val BASE_URL = "https://claude-kv0j.onrender.com"
    const val API_KEY = "evol_whatsapp_api_secret_key_2026"
    const val DEFAULT_INSTANCE = "hl"
    const val TIMEOUT_MS = 35_000

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }

    /**
     * Sends a 6-digit verification code to the driver's WhatsApp number.
     * The gateway automatically prepends India country code 91 if 10 digits are provided.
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
            cleanDigits.length > 10 -> cleanDigits
            else -> return@withContext WhatsAppOtpResult.Error(
                "Please enter a valid 10-digit mobile number.",
                isRetryable = false
            )
        }

        val messageText = "🛺 *AutoSaathi Driver Login*\n\n" +
            "Your login verification code is: *${otpCode}*\n\n" +
            "This code is valid for 10 minutes.\n" +
            "Do not share this code with anyone for your safety."

        val payload = WhatsAppOtpSendPayload(
            number = formattedNumber,
            otp = otpCode,
            brand = brand,
            text = messageText,
            expiresMinutes = 10,
            instance = DEFAULT_INSTANCE
        )

        // Try primary /otp/send endpoint first
        val primaryResult = postJson("/otp/send", json.encodeToString(payload))
        if (primaryResult.isSuccess) {
            val responseBody = primaryResult.getOrNull().orEmpty()
            val parsedOk = runCatching {
                val elem = json.parseToJsonElement(responseBody)
                val okVal = (elem as? JsonObject)?.get("ok")?.jsonPrimitive?.content?.toBoolean() ?: true
                val errorVal = (elem as? JsonObject)?.get("error")?.jsonPrimitive?.content
                okVal to errorVal
            }.getOrNull()

            if (parsedOk != null && !parsedOk.first) {
                val err = parsedOk.second ?: "Failed to deliver OTP to WhatsApp."
                return@withContext WhatsAppOtpResult.Error(err, isRetryable = true)
            }

            return@withContext WhatsAppOtpResult.Success("Verification code sent to WhatsApp.")
        }

        // Fallback: If /otp/send returned a transient issue, try direct /message/sendText/{instance}
        val fallbackPayload = WhatsAppTextSendPayload(
            number = if (formattedNumber.length == 10) "91$formattedNumber" else formattedNumber,
            text = messageText
        )
        val fallbackResult = postJson("/message/sendText/$DEFAULT_INSTANCE", json.encodeToString(fallbackPayload))
        if (fallbackResult.isSuccess) {
            return@withContext WhatsAppOtpResult.Success("Verification code sent to WhatsApp.")
        }

        val primaryEx = primaryResult.exceptionOrNull()
        val errorMsg = when (primaryEx) {
            is UnknownHostException -> "No internet connection. Please connect and try again."
            is SocketTimeoutException -> "WhatsApp gateway is waking up. Please tap resend in a few seconds."
            else -> primaryEx?.message?.takeIf { it.isNotBlank() }
                ?: "Could not reach WhatsApp gateway. Please try again."
        }
        WhatsAppOtpResult.Error(errorMsg, isRetryable = true)
    }

    private fun postJson(path: String, bodyJson: String): Result<String> = runCatching {
        val url = URL("${BASE_URL.trimEnd('/')}$path")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            doInput = true
            doOutput = true
            setRequestProperty("apikey", API_KEY)
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
        }

        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
            writer.write(bodyJson)
            writer.flush()
        }

        val responseCode = conn.responseCode
        val stream = if (responseCode in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
        val responseText = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }

        if (responseCode !in 200..299) {
            val errorMsg = runCatching {
                val elem = json.parseToJsonElement(responseText)
                (elem as? JsonObject)?.get("message")?.jsonPrimitive?.content
                    ?: (elem as? JsonObject)?.get("error")?.jsonPrimitive?.content
            }.getOrNull() ?: "HTTP $responseCode: $responseText"
            error(errorMsg)
        }

        responseText
    }
}
