package com.example.ui.components

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.AiModelConfigItem
import com.example.data.remote.AiChatMessage
import com.example.data.remote.AiScreenContext
import com.example.data.remote.GeminiAssistantService
import com.example.domain.AppLanguage
import com.example.ui.theme.LocalAppLanguage
import androidx.compose.material.icons.rounded.Add
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalSchoolAutoColors
import java.util.Locale

@Composable
fun AiFloatingChip(
    screenLabel: String,
    hasApiKey: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    val c = LocalSchoolAutoColors.current
    val pulse = rememberInfiniteTransition(label = "aiFabPulse")
    val scale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aiScale"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.inverseSurface,
        border = BorderStroke(1.5.dp, c.accent),
        shadowElevation = 8.dp,
        modifier = modifier
            .height(50.dp)
            .graphicsLayer {
                if (!reduced && hasApiKey) {
                    scaleX = scale
                    scaleY = scale
                }
            }
            .testTag("global_ai_fab")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = "AutoSaathi AI",
                tint = c.accent,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "AI",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.inverseOnSurface
            )
        }
    }
}

@Composable
fun AiInsightCard(
    hasApiKey: Boolean,
    insightText: String?,
    busy: Boolean,
    onRefresh: () -> Unit,
    onOpenChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalSchoolAutoColors.current
    Surface(
        onClick = onOpenChat,
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, c.accent.copy(alpha = 0.65f)),
        shadowElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("ai_insight_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = if (c.isDark) {
                            listOf(MaterialTheme.colorScheme.surfaceVariant, c.accentSoft.copy(alpha = 0.6f))
                        } else {
                            listOf(c.accentSoft.copy(alpha = 0.65f), MaterialTheme.colorScheme.surface)
                        }
                    )
                )
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = c.onAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (hasApiKey) "Gemini AI Insight" else "Setup Free Gemini AI",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (c.isDark) c.accent else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = when {
                            !hasApiKey -> "Add your free Gemini API key to get daily insights, reminders & voice help."
                            busy -> "Analyzing today's route, attendance & fees..."
                            !insightText.isNullOrBlank() -> insightText
                            else -> "Tap refresh or open AI chat for smart insights in your language."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (hasApiKey) {
                    IconButton(
                        onClick = onRefresh,
                        enabled = !busy,
                        modifier = Modifier.size(48.dp)
                    ) {
                        if (busy) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = c.accent)
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh insight", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAssistantSheet(
    screenContext: AiScreenContext,
    apiKey: String,
    model: String,
    messages: List<AiChatMessage>,
    busy: Boolean,
    errorText: String?,
    onSaveConfig: (key: String, model: String) -> Unit,
    onTestKey: (key: String, model: String, onResult: (Boolean, String) -> Unit) -> Unit,
    onSendPrompt: (String) -> Unit,
    onClearChat: () -> Unit,
    onDismiss: () -> Unit,
    adminModels: List<AiModelConfigItem> = emptyList(),
    customModels: List<String> = emptyList(),
    useManualOverride: Boolean = false,
    onAddCustomModel: (String) -> Unit = {},
    onUseAdminDefaultModel: () -> Unit = {}
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val c = LocalSchoolAutoColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var showKeySetup by remember(apiKey) { mutableStateOf(apiKey.isBlank()) }
    var draftKey by remember(apiKey) { mutableStateOf(apiKey) }
    var draftModel by remember(model) { mutableStateOf(model) }
    var customModelInput by remember { mutableStateOf("") }
    var revealKey by remember { mutableStateOf(false) }
    var testingKey by remember { mutableStateOf(false) }
    var testStatus by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val availableModels = remember(adminModels, customModels) {
        GeminiAssistantService.buildAvailableModels(adminModels, customModels)
    }

    var promptText by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }

    // Text-to-Speech helper for reading replies aloud
    val tts = remember(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val loc = when (lang) {
                    AppLanguage.ODIA -> Locale.forLanguageTag("or-IN")
                    AppLanguage.HINDI -> Locale.forLanguageTag("hi-IN")
                    AppLanguage.ENGLISH -> Locale.forLanguageTag("en-IN")
                }
                instance?.language = loc
            }
        }
        instance
    }
    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                tts.stop()
                tts.shutdown()
            }
        }
    }

    // SpeechRecognizer for live Microphone voice input
    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }
    DisposableEffect(speechRecognizer) {
        onDispose {
            runCatching { speechRecognizer?.destroy() }
        }
    }

    val startVoiceInput: () -> Unit = {
        val sr = speechRecognizer
        if (sr == null) {
            Toast.makeText(context, "Voice input not available on this device", Toast.LENGTH_SHORT).show()
        } else {
            val localeTag = when (lang) {
                AppLanguage.ODIA -> "or-IN"
                AppLanguage.HINDI -> "hi-IN"
                AppLanguage.ENGLISH -> "en-IN"
            }
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { isListening = true }
                override fun onBeginningOfSpeech() { isListening = true }
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { isListening = false }
                override fun onError(error: Int) {
                    isListening = false
                    Toast.makeText(context, "Couldn't hear clearly — try again", Toast.LENGTH_SHORT).show()
                }
                override fun onResults(results: Bundle?) {
                    isListening = false
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!spoken.isNullOrBlank()) {
                        promptText = spoken
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val spoken = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!spoken.isNullOrBlank()) promptText = spoken
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }
            runCatching {
                isListening = true
                sr.startListening(intent)
            }.onFailure {
                isListening = false
                Toast.makeText(context, "Mic error — try again", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startVoiceInput()
        else Toast.makeText(context, "Allow microphone permission for voice input", Toast.LENGTH_SHORT).show()
    }

    val quickPrompts = remember(screenContext, lang) {
        GeminiAssistantService.quickPromptsFor(screenContext, lang)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = c.onAccent)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AutoSaathi AI",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${screenContext.label} • ${model}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (messages.isNotEmpty()) {
                    IconButton(onClick = onClearChat, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear chat")
                    }
                }
                IconButton(
                    onClick = { showKeySetup = !showKeySetup },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_toggle_key_setup")
                ) {
                    Icon(
                        Icons.Rounded.Key,
                        contentDescription = "Gemini API Key",
                        tint = if (apiKey.isBlank()) c.red else c.green
                    )
                }
            }

            // Manual Gemini API Key Setup Drawer
            AnimatedVisibility(visible = showKeySetup) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, c.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Free Gemini API Key",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            TextButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey"))
                                        )
                                    }
                                }
                            ) {
                                Text("Get Free Key")
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                            }
                        }

                        OutlinedTextField(
                            value = draftKey,
                            onValueChange = { draftKey = it; testStatus = null },
                            label = { Text("Paste API Key (AIza...)") },
                            singleLine = true,
                            visualTransformation = if (revealKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { revealKey = !revealKey }) {
                                    Icon(
                                        if (revealKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = "Toggle key visibility"
                                    )
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_api_key_input")
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(availableModels) { (id, label) ->
                                FilterChip(
                                    selected = draftModel == id,
                                    onClick = { draftModel = id; testStatus = null },
                                    label = { Text(label, maxLines = 1) }
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = customModelInput,
                                onValueChange = { customModelInput = it },
                                label = { Text("Custom model (e.g. gemini-3.8-flash)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ai_custom_model_input")
                            )
                            OutlinedButton(
                                onClick = {
                                    val clean = customModelInput.trim().removePrefix("models/")
                                    if (clean.isNotEmpty()) {
                                        onAddCustomModel(clean)
                                        draftModel = clean
                                        customModelInput = ""
                                        testStatus = null
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(52.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(2.dp))
                                Text("Add")
                            }
                        }

                        if (useManualOverride && adminModels.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    onUseAdminDefaultModel()
                                    val adminDef = adminModels.firstOrNull { it.isDefault }?.modelId
                                        ?: GeminiAssistantService.DEFAULT_MODEL
                                    draftModel = adminDef
                                    testStatus = null
                                }
                            ) {
                                Text("Follow Admin Default (${adminModels.firstOrNull { it.isDefault }?.modelId ?: GeminiAssistantService.DEFAULT_MODEL})")
                            }
                        }

                        testStatus?.let { (ok, msg) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = if (ok) c.green else c.red,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ok) c.green else c.red
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    if (draftKey.trim().isEmpty()) {
                                        testStatus = false to "Paste your key first"
                                    } else {
                                        testingKey = true
                                        onTestKey(draftKey, draftModel) { ok, msg ->
                                            testingKey = false
                                            testStatus = ok to msg
                                        }
                                    }
                                },
                                enabled = !testingKey,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                if (testingKey) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Text("Test Key")
                                }
                            }
                            Surface(
                                onClick = {
                                    onSaveConfig(draftKey, draftModel)
                                    if (draftKey.isNotBlank()) showKeySetup = false
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = c.accent,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "Save Key",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = c.onAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Screen-aware Quick Prompts
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(quickPrompts) { prompt ->
                    Surface(
                        onClick = { onSendPrompt(prompt) },
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            maxLines = 1
                        )
                    }
                }
            }

            // Messages List
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Ask about today's attendance, overdue fees, WhatsApp reminders, profit, fuel savings, or route tips — by typing or tapping the mic.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
                items(messages, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 18.dp,
                                topEnd = 18.dp,
                                bottomStart = if (msg.isUser) 18.dp else 4.dp,
                                bottomEnd = if (msg.isUser) 4.dp else 18.dp
                            ),
                            color = if (msg.isUser) c.accent else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth(0.92f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (msg.isUser) c.onAccent else MaterialTheme.colorScheme.onSurface
                                )
                                if (!msg.isUser) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        IconButton(
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                cm?.setPrimaryClip(ClipData.newPlainText("AutoSaathi AI", msg.text))
                                                Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                tts.speak(msg.text, TextToSpeech.QUEUE_FLUSH, null, msg.id)
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Read aloud", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                val share = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, msg.text)
                                                }
                                                runCatching {
                                                    context.startActivity(Intent.createChooser(share, "Share"))
                                                }
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = "Share", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (busy) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(6.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = c.accent)
                            Text("Thinking...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (!errorText.isNullOrBlank()) {
                Text(
                    text = errorText,
                    style = MaterialTheme.typography.labelMedium,
                    color = c.red
                )
            }

            // Input Row with Real Microphone Voice Input + Send
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = {
                        if (isListening) {
                            runCatching { speechRecognizer?.stopListening() }
                            isListening = false
                        } else {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                            if (granted) startVoiceInput() else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    shape = CircleShape,
                    color = if (isListening) c.red else MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_mic_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = "Voice input",
                            tint = if (isListening) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    placeholder = { Text(if (isListening) "Listening..." else "Ask AI anything...") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_prompt_input")
                )

                Surface(
                    onClick = {
                        val q = promptText.trim()
                        if (q.isNotEmpty()) {
                            onSendPrompt(q)
                            promptText = ""
                        }
                    },
                    enabled = !busy && promptText.isNotBlank(),
                    shape = CircleShape,
                    color = c.accent,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = c.onAccent)
                    }
                }
            }
        }
    }
}
