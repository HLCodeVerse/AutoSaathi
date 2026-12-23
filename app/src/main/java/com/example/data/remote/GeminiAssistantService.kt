package com.example.data.remote

import com.example.data.local.AiModelConfigItem
import com.example.data.local.AttendanceEntity
import com.example.data.local.DriverEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.SchoolEntity
import com.example.data.local.StudentEntity
import com.example.domain.AppLanguage
import com.example.domain.InvoiceLedgerRow
import com.example.domain.MoneyAndDates
import com.example.domain.SubscriptionEvaluation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate

enum class AiScreenContext(val label: String) {
    HOME("Home Dashboard"),
    ATTENDANCE("Daily Attendance"),
    FEES("Fees & Payments"),
    STUDENTS("Students & Roster"),
    EXPENSES("Expenses & Profit"),
    REPORTS("Reports & Charts"),
    ROUTE_MAP("Live Route & Map"),
    MORE("Settings & More")
}

data class AiChatMessage(
    val id: String = MoneyAndDates.newId(),
    val isUser: Boolean,
    val text: String,
    val timestampMs: Long = MoneyAndDates.nowMs()
)

object GeminiAssistantService {

    const val DEFAULT_MODEL = "gemini-3.8-flash"

    val FREE_MODELS = listOf(
        DEFAULT_MODEL to "Gemini 3.8 Flash (Default)",
        "gemini-2.5-flash" to "Gemini 2.5 Flash",
        "gemini-2.5-flash-lite" to "Gemini 2.5 Flash-Lite (Fastest)"
    )

    private val json = Json { ignoreUnknownKeys = true }

    fun buildAvailableModels(
        adminModels: List<AiModelConfigItem>,
        customModels: List<String>
    ): List<Pair<String, String>> {
        val result = linkedMapOf<String, String>()
        // Admin-configured models come first, default highlighted
        adminModels
            .filter { it.modelId.isNotBlank() && !it.modelId.contains("gemini-2.0-flash", ignoreCase = true) }
            .sortedByDescending { it.isDefault }
            .forEach { item ->
                val id = item.modelId.trim().removePrefix("models/")
                val label = if (item.isDefault) "${item.displayName} (Admin Default)" else item.displayName
                result[id] = label
            }
        // Built-in recommended models
        FREE_MODELS.forEach { (id, label) ->
            result.putIfAbsent(id, label)
        }
        // Driver custom models
        customModels
            .filter { it.isNotBlank() }
            .forEach { raw ->
                val id = raw.trim().removePrefix("models/")
                result.putIfAbsent(id, "$id (Custom)")
            }
        return result.entries.map { it.key to it.value }
    }

    fun buildDriverContext(
        driver: DriverEntity?,
        language: AppLanguage,
        screen: AiScreenContext,
        students: List<StudentEntity>,
        schools: List<SchoolEntity>,
        todayAttendance: List<AttendanceEntity>,
        currentMonthLedger: List<InvoiceLedgerRow>,
        expenses: List<ExpenseEntity>,
        pinnedStopsCount: Int,
        subEval: SubscriptionEvaluation
    ): String {
        val activeStudents = students.filter { it.active }
        val today = LocalDate.now()
        val todayDay = today.dayOfMonth
        val currentMonth = MoneyAndDates.currentMonthIso()

        val morningRecs = todayAttendance.filter { it.trip.equals("morning", ignoreCase = true) }
        val returnRecs = todayAttendance.filter { it.trip.equals("return", ignoreCase = true) }
        val absentMorningNames = morningRecs
            .filter { it.status.equals("absent", ignoreCase = true) }
            .mapNotNull { rec -> activeStudents.firstOrNull { it.id == rec.studentId }?.name }
        val absentReturnNames = returnRecs
            .filter { it.status.equals("absent", ignoreCase = true) }
            .mapNotNull { rec -> activeStudents.firstOrNull { it.id == rec.studentId }?.name }

        val collectedPaise = currentMonthLedger.sumOf { it.paidThisMonthPaise }
        val pendingPaise = currentMonthLedger.sumOf { it.totalDuePaise.coerceAtLeast(0L) }
        val monthExpensesPaise = expenses
            .filter { it.date.startsWith(currentMonth) }
            .sumOf { it.amountPaise }
        val netProfitPaise = collectedPaise - monthExpensesPaise

        val dueTodayOrLate = currentMonthLedger
            .filter { it.totalDuePaise > 0L && todayDay >= it.dueDay }
            .sortedByDescending { todayDay - it.dueDay }
            .take(8)
            .joinToString("; ") { row ->
                val late = todayDay - row.dueDay
                "${row.studentName}: ${MoneyAndDates.formatPaise(row.totalDuePaise)} (${if (late == 0) "due today" else "$late days overdue"})"
            }

        val missingStops = activeStudents.count { it.pickupPoint.isBlank() }
        val langName = when (language) {
            AppLanguage.ODIA -> "Odia (ଓଡ଼ିଆ)"
            AppLanguage.HINDI -> "Hindi (हिन्दी)"
            AppLanguage.ENGLISH -> "English"
        }

        return buildString {
            appendLine("You are AutoSaathi AI, a friendly, practical assistant for an Indian school auto-rickshaw driver.")
            appendLine("ALWAYS reply concisely in $langName using simple everyday words and short bullet points.")
            appendLine("Current screen: ${screen.label}")
            appendLine("Today: $today | Driver: ${driver?.name.orEmpty().ifBlank { "Driver" }} | Vehicle: ${driver?.vehicleNo.orEmpty().ifBlank { "-" }}")
            appendLine("Plan status: ${subEval.status.name} (${subEval.daysRemaining} days left)")
            appendLine("Active students: ${activeStudents.size} | Schools: ${schools.size} | Pinned map stops: $pinnedStopsCount | Students missing pickup point: $missingStops")
            appendLine("Morning trip marked: ${morningRecs.size}/${activeStudents.size}" + if (absentMorningNames.isNotEmpty()) " (Absent: ${absentMorningNames.joinToString(", ")})" else "")
            appendLine("Return trip marked: ${returnRecs.size}/${activeStudents.size}" + if (absentReturnNames.isNotEmpty()) " (Absent: ${absentReturnNames.joinToString(", ")})" else "")
            appendLine("Month $currentMonth finances -> Collected: ${MoneyAndDates.formatPaise(collectedPaise)}, Pending: ${MoneyAndDates.formatPaise(pendingPaise)}, Expenses: ${MoneyAndDates.formatPaise(monthExpensesPaise)}, Net profit: ${MoneyAndDates.formatPaise(netProfitPaise)}")
            appendLine("Due/Overdue students: ${dueTodayOrLate.ifBlank { "None" }}")
            appendLine("Never invent students, phones, or rupee amounts not listed above. Keep responses actionable (max 5 short lines unless drafting a WhatsApp message).")
        }
    }

    suspend fun generateReply(
        apiKey: String,
        model: String,
        systemContext: String,
        userPrompt: String,
        history: List<AiChatMessage> = emptyList()
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim()
            require(cleanKey.isNotEmpty()) { "Please enter your free Gemini API key in Settings → AI Assistant." }
            val safeModel = model.trim().removePrefix("models/").let { raw ->
                when {
                    raw.isBlank() -> DEFAULT_MODEL
                    raw.contains("gemini-2.0-flash", ignoreCase = true) -> DEFAULT_MODEL
                    else -> raw
                }
            }

            // Primary: Gemini Interactions API
            val interactionsResult = callInteractionsApi(cleanKey, safeModel, systemContext, userPrompt, history)
            if (interactionsResult.isSuccess) {
                return@runCatching interactionsResult.getOrThrow()
            }
            val firstErr = interactionsResult.exceptionOrNull()
            // Fallback to generateContent if the endpoint/model returns 404 or unknown-field 400
            if (firstErr is RetryWithGenerateContentException) {
                return@runCatching callGenerateContentApi(cleanKey, safeModel, systemContext, userPrompt, history)
            }
            throw (firstErr ?: IllegalStateException("Gemini request failed"))
        }
    }

    private class RetryWithGenerateContentException(message: String) : Exception(message)

    private fun callInteractionsApi(
        apiKey: String,
        model: String,
        systemContext: String,
        userPrompt: String,
        history: List<AiChatMessage>
    ): Result<String> = runCatching {
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/interactions"
        val combinedInput = buildString {
            appendLine(systemContext.trim())
            val recent = history.takeLast(6)
            if (recent.isNotEmpty()) {
                appendLine()
                appendLine("Recent conversation:")
                recent.forEach { msg ->
                    val role = if (msg.isUser) "Driver" else "Assistant"
                    appendLine("$role: ${msg.text}")
                }
            }
            appendLine()
            append("Driver question: ${userPrompt.trim()}")
        }

        val payload = buildJsonObject {
            put("model", model)
            put("input", combinedInput)
            put("generation_config", buildJsonObject {
                put("temperature", 0.5)
                put("max_output_tokens", 512)
            })
        }.toString()

        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 25_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("x-goog-api-key", apiKey)
        }
        conn.outputStream.use { os -> os.write(payload.toByteArray(Charsets.UTF_8)) }

        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val responseBody = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        conn.disconnect()

        if (code !in 200..299) {
            val errMsg = extractApiError(responseBody)
            if (code == 404 || (code == 400 && isUnknownFieldError(errMsg))) {
                throw RetryWithGenerateContentException(errMsg ?: "Interactions API fallback (HTTP $code)")
            }
            error(formatGeminiHttpError(code, model, errMsg))
        }

        val root = json.parseToJsonElement(responseBody) as? JsonObject
            ?: error("Unexpected response from Gemini Interactions API")
        val text = extractInteractionText(root)
        if (text.isNullOrBlank()) {
            throw RetryWithGenerateContentException("Empty Interactions API response")
        }
        text
    }

    private fun callGenerateContentApi(
        apiKey: String,
        model: String,
        systemContext: String,
        userPrompt: String,
        history: List<AiChatMessage>
    ): String {
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"

        val payload = buildJsonObject {
            put("system_instruction", buildJsonObject {
                put("parts", buildJsonArray {
                    add(buildJsonObject { put("text", systemContext) })
                })
            })
            put("contents", buildJsonArray {
                history.takeLast(6).forEach { msg ->
                    add(buildJsonObject {
                        put("role", if (msg.isUser) "user" else "model")
                        put("parts", buildJsonArray {
                            add(buildJsonObject { put("text", msg.text) })
                        })
                    })
                }
                add(buildJsonObject {
                    put("role", "user")
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", userPrompt) })
                    })
                })
            })
            put("generationConfig", buildJsonObject {
                put("temperature", 0.5)
                put("maxOutputTokens", 512)
            })
        }.toString()

        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 25_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("x-goog-api-key", apiKey)
        }
        conn.outputStream.use { os -> os.write(payload.toByteArray(Charsets.UTF_8)) }

        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val responseBody = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        conn.disconnect()

        if (code !in 200..299) {
            error(formatGeminiHttpError(code, model, extractApiError(responseBody)))
        }

        val root = json.parseToJsonElement(responseBody) as? JsonObject
            ?: error("Unexpected response from Gemini")
        val text = root["candidates"]?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("content")?.jsonObject?.get("parts")?.jsonArray
            ?.mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.contentOrNull }
            ?.joinToString("\n")
            ?.trim()
        if (text.isNullOrBlank()) error("No response generated. Please try again.")
        return text
    }

    private fun extractInteractionText(root: JsonObject): String? {
        // Check outputs[] array (standard Interactions API format)
        val outputs = root["outputs"] as? JsonArray
        if (outputs != null) {
            val fromOutputs = outputs.mapNotNull { elem -> extractTextFromElement(elem) }
                .filter { it.isNotBlank() }
                .joinToString("\n")
                .trim()
            if (fromOutputs.isNotBlank()) return fromOutputs
        }
        // Check direct output / text fields
        root["output"]?.let { elem ->
            extractTextFromElement(elem)?.takeIf { it.isNotBlank() }?.let { return it.trim() }
        }
        root["text"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }?.let { return it.trim() }
        // Fallback if candidates[] returned
        return root["candidates"]?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("content")?.jsonObject?.get("parts")?.jsonArray
            ?.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
            ?.trim()
    }

    private fun extractTextFromElement(elem: JsonElement): String? {
        return when (elem) {
            is JsonPrimitive -> elem.contentOrNull
            is JsonObject -> {
                elem["text"]?.jsonPrimitive?.contentOrNull
                    ?: elem["content"]?.let { extractTextFromElement(it) }
                    ?: elem["parts"]?.let { extractTextFromElement(it) }
            }
            is JsonArray -> elem.mapNotNull { extractTextFromElement(it) }
                .filter { it.isNotBlank() }
                .joinToString("\n")
                .takeIf { it.isNotBlank() }
        }
    }

    private fun extractApiError(responseBody: String): String? = runCatching {
        json.parseToJsonElement(responseBody).jsonObject["error"]
            ?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull
    }.getOrNull()

    private fun isUnknownFieldError(errMsg: String?): Boolean {
        val m = errMsg?.lowercase().orEmpty()
        return m.contains("unknown name") ||
            m.contains("invalid json payload") ||
            m.contains("generation_config") ||
            m.contains("not found")
    }

    private fun formatGeminiHttpError(code: Int, model: String, errMsg: String?): String = when {
        code == 400 && (errMsg?.contains("API_KEY", ignoreCase = true) == true) ->
            "Invalid Gemini API key. Check your key in Settings."
        code == 403 -> "API key does not have access to Gemini. Check Google AI Studio."
        code == 429 -> "Free quota limit reached. Please wait a minute and try again."
        errMsg?.contains("no longer available", ignoreCase = true) == true ->
            "Model '$model' is retired. Switch to '$DEFAULT_MODEL' or enter a newer model name."
        !errMsg.isNullOrBlank() -> errMsg
        else -> "Gemini request failed (HTTP $code)"
    }

    suspend fun testApiKey(apiKey: String, model: String): Result<String> {
        return generateReply(
            apiKey = apiKey,
            model = model,
            systemContext = "Reply with only: Connected OK",
            userPrompt = "Ping"
        )
    }

    fun quickPromptsFor(screen: AiScreenContext, language: AppLanguage): List<String> = when (language) {
        AppLanguage.ODIA -> when (screen) {
            AiScreenContext.HOME -> listOf(
                "ଆଜିର ସାରାଂଶ ଦିଅନ୍ତୁ",
                "ଆଜି କାହାକୁ ଫି ରିମାଇଣ୍ଡର ପଠାଇବି?",
                "ଏହି ମାସର ଲାଭ କେମିତି ଅଛି?"
            )
            AiScreenContext.ATTENDANCE -> listOf(
                "ଆଜି କିଏ ଅନୁପସ୍ଥିତ ଅଛନ୍ତି?",
                "ଅନୁପସ୍ଥିତ ଛାତ୍ରଙ୍କ ପାଇଁ ମେସେଜ୍ ଲେଖନ୍ତୁ",
                "ଟ୍ରିପ୍ ସହଜ କରିବାକୁ ଟିପ୍ସ"
            )
            AiScreenContext.FEES -> listOf(
                "କାହାର ଫି ସବୁଠାରୁ ଅଧିକ ବାକି ଅଛି?",
                "ନମ୍ର ହ୍ୱାଟସଆପ୍ ରିମାଇଣ୍ଡର ଲେଖନ୍ତୁ",
                "ଆଦାୟ ବଢ଼ାଇବାକୁ ଉପାୟ"
            )
            AiScreenContext.STUDENTS -> listOf(
                "ରୁଟ୍ କ୍ରମ ଭଲ କରିବାକୁ ଟିପ୍ସ",
                "କେଉଁ ତଥ୍ୟ ଅଧୁରା ଅଛି?",
                "ଛାତ୍ର ସୁରକ୍ଷା ଟିପ୍ସ"
            )
            AiScreenContext.EXPENSES, AiScreenContext.REPORTS -> listOf(
                "ତେଲ ଖର୍ଚ୍ଚ କେମିତି କମାଇବି?",
                "ମୋ ନିଟ୍ ଲାଭ ବିଶ୍ଳେଷଣ କରନ୍ତୁ",
                "ଆଗାମୀ ମାସ ପାଇଁ ଯୋଜନା"
            )
            AiScreenContext.ROUTE_MAP -> listOf(
                "ସବୁଠାରୁ ଭଲ ପିକଅପ୍ କ୍ରମ କଣ?",
                "ସମୟ ଓ ତେଲ ବଞ୍ଚାଇବା ଟିପ୍ସ"
            )
            AiScreenContext.MORE -> listOf(
                "ଆଜିର ପ୍ରମୁଖ କାମ କଣ?",
                "ମୋ ଆପ୍ ଡାଟା ସୁରକ୍ଷିତ କି?"
            )
        }
        AppLanguage.HINDI -> when (screen) {
            AiScreenContext.HOME -> listOf(
                "आज का सारांश बताएं",
                "आज किन अभिभावकों को रिमाइंडर भेजूं?",
                "इस महीने का मुनाफा कैसा है?"
            )
            AiScreenContext.ATTENDANCE -> listOf(
                "आज कौन छात्र अनुपस्थित हैं?",
                "अनुपस्थित छात्र के लिए संदेश लिखें",
                "ट्रिप तेज करने के टिप्स"
            )
            AiScreenContext.FEES -> listOf(
                "सबसे ज्यादा फीस किसकी बाकी है?",
                "नम्र व्हाट्सएप रिमाइंडर लिखें",
                "वसूली बढ़ाने के उपाय"
            )
            AiScreenContext.STUDENTS -> listOf(
                "रूट क्रम बेहतर कैसे करें?",
                "कौन सी जानकारी अधूरी है?",
                "बच्चों की सुरक्षा टिप्स"
            )
            AiScreenContext.EXPENSES, AiScreenContext.REPORTS -> listOf(
                "ईंधन खर्च कैसे कम करें?",
                "मेरे शुद्ध मुनाफे का विश्लेषण करें",
                "अगले महीने की योजना बताएं"
            )
            AiScreenContext.ROUTE_MAP -> listOf(
                "सबसे अच्छा पिकअप क्रम क्या है?",
                "समय और ईंधन बचाने के टिप्स"
            )
            AiScreenContext.MORE -> listOf(
                "आज के जरूरी काम क्या हैं?",
                "ऐप का उपयोग आसान करने के टिप्स"
            )
        }
        AppLanguage.ENGLISH -> when (screen) {
            AiScreenContext.HOME -> listOf(
                "Give me today's summary",
                "Who needs a fee reminder today?",
                "How is my profit this month?"
            )
            AiScreenContext.ATTENDANCE -> listOf(
                "Who is absent today?",
                "Draft an absence message for parents",
                "Tips for faster morning trips"
            )
            AiScreenContext.FEES -> listOf(
                "Who owes the most fees?",
                "Write a polite WhatsApp fee reminder",
                "How can I improve fee collection?"
            )
            AiScreenContext.STUDENTS -> listOf(
                "Audit missing pickup points",
                "Tips to optimize my student route",
                "Student safety checklist"
            )
            AiScreenContext.EXPENSES, AiScreenContext.REPORTS -> listOf(
                "How can I reduce fuel expenses?",
                "Analyze my monthly net profit",
                "Give me a savings target"
            )
            AiScreenContext.ROUTE_MAP -> listOf(
                "Best pickup order tips",
                "How to save time and fuel on this route?"
            )
            AiScreenContext.MORE -> listOf(
                "What are my top priorities today?",
                "Backup and safety tips"
            )
        }
    }
}
