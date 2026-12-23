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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.withStyle
import com.example.data.local.AiModelConfigItem
import com.example.data.remote.AiChatMessage
import com.example.data.remote.AiDriverSnapshot
import com.example.data.remote.AiScreenContext
import com.example.data.remote.GeminiAssistantService
import com.example.domain.AppLanguage
import com.example.domain.MoneyAndDates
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
    onUseAdminDefaultModel: () -> Unit = {},
    snapshot: AiDriverSnapshot? = null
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
                    .heightIn(min = 160.dp, max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.isEmpty()) {
                    if (snapshot != null) {
                        item {
                            AiSnapshotHeaderCard(snapshot = snapshot)
                        }
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Ask about your profile, recent fee & expense transactions, overdue students, attendance, WhatsApp reminders, or route tips — by typing or tapping the mic.",
                                style = MaterialTheme.typography.bodySmall,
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
                                topStart = 20.dp,
                                topEnd = 20.dp,
                                bottomStart = if (msg.isUser) 20.dp else 6.dp,
                                bottomEnd = if (msg.isUser) 6.dp else 20.dp
                            ),
                            color = if (msg.isUser) c.accent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
                            border = if (msg.isUser) null else BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier.fillMaxWidth(if (msg.isUser) 0.86f else 0.96f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (msg.isUser) {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = c.onAccent
                                    )
                                } else {
                                    FormattedAiMessage(rawText = msg.text)
                                    HorizontalDivider(
                                        thickness = 0.7.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                    )
                                    val plainText = remember(msg.text) { stripMarkdownForPlainText(msg.text) }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                cm?.setPrimaryClip(ClipData.newPlainText("AutoSaathi AI", plainText))
                                                Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                tts.speak(plainText, TextToSpeech.QUEUE_FLUSH, null, msg.id)
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Read aloud", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                val share = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, plainText)
                                                }
                                                runCatching {
                                                    context.startActivity(Intent.createChooser(share, "Share"))
                                                }
                                            },
                                            modifier = Modifier.size(48.dp)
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
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, c.cardBorder)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = c.accent)
                                Text(
                                    text = "Analyzing driver data & transactions...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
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

@Composable
internal fun AiSnapshotHeaderCard(snapshot: AiDriverSnapshot) {
    val c = LocalSchoolAutoColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, c.accent.copy(alpha = 0.45f)),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = snapshot.driverName.ifBlank { "Driver Account" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOfNotNull(
                            snapshot.vehicleNo.takeIf { it.isNotBlank() },
                            "${snapshot.activeStudents} students",
                            "${snapshot.recentTransactionsCount} txns"
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = snapshot.planName,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        maxLines = 1
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AiMiniStatPill("Collected", MoneyAndDates.formatPaise(snapshot.monthCollectedPaise), c.green, c.greenBg, Modifier.weight(1f))
                AiMiniStatPill("Pending", MoneyAndDates.formatPaise(snapshot.monthPendingPaise), c.red, c.redBg, Modifier.weight(1f))
                AiMiniStatPill("Profit", MoneyAndDates.formatPaise(snapshot.monthProfitPaise), MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AiMiniStatPill(
    label: String,
    value: String,
    textColor: Color,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private sealed interface AiBlock {
    data class Heading(val level: Int, val text: String) : AiBlock
    data class KeyValue(val label: String, val value: String) : AiBlock
    data class Bullet(val text: String) : AiBlock
    data class Numbered(val number: String, val text: String) : AiBlock
    data class Callout(val text: String) : AiBlock
    data object Divider : AiBlock
    data class Paragraph(val text: String) : AiBlock
}

private fun parseAiMarkdown(raw: String): List<AiBlock> {
    val lines = raw.replace("\r\n", "\n").lines()
    val blocks = mutableListOf<AiBlock>()
    val numberedRegex = Regex("""^(\d+)[.)]\s+(.*)$""")
    val bulletKvRegex = Regex("""^(?:[-*•]\s+)?\*\*([^*]+?):\*\*\s*(.+)$""")
    val bulletKvAltRegex = Regex("""^(?:[-*•]\s+)?\*\*([^*]+?)\*\*:\s*(.+)$""")

    for (rawLine in lines) {
        val line = rawLine.trim()
        if (line.isEmpty()) continue

        when {
            line.startsWith("### ") -> blocks.add(AiBlock.Heading(3, line.removePrefix("### ").trim()))
            line.startsWith("## ") -> blocks.add(AiBlock.Heading(2, line.removePrefix("## ").trim()))
            line.startsWith("# ") -> blocks.add(AiBlock.Heading(1, line.removePrefix("# ").trim()))
            line == "---" || line == "***" || line == "___" -> blocks.add(AiBlock.Divider)
            line.startsWith("> ") -> blocks.add(AiBlock.Callout(line.removePrefix("> ").trim()))
            bulletKvRegex.matches(line) -> {
                val m = bulletKvRegex.matchEntire(line)!!
                blocks.add(AiBlock.KeyValue(m.groupValues[1].trim(), m.groupValues[2].trim()))
            }
            bulletKvAltRegex.matches(line) -> {
                val m = bulletKvAltRegex.matchEntire(line)!!
                blocks.add(AiBlock.KeyValue(m.groupValues[1].trim(), m.groupValues[2].trim()))
            }
            line.startsWith("- ") || line.startsWith("* ") || line.startsWith("• ") -> {
                blocks.add(AiBlock.Bullet(line.drop(2).trim()))
            }
            numberedRegex.matches(line) -> {
                val m = numberedRegex.matchEntire(line)!!
                blocks.add(AiBlock.Numbered(m.groupValues[1], m.groupValues[2].trim()))
            }
            else -> blocks.add(AiBlock.Paragraph(line))
        }
    }
    return blocks
}

private fun formatInlineMarkdown(
    text: String,
    baseColor: Color,
    accentColor: Color
): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end > i + 2) {
                    val inner = text.substring(i + 2, end)
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = baseColor)) {
                        append(inner)
                    }
                    i = end + 2
                } else {
                    append(text[i])
                    i++
                }
            }
            text[i] == '`' -> {
                val end = text.indexOf('`', i + 1)
                if (end > i + 1) {
                    val inner = text.substring(i + 1, end)
                    withStyle(SpanStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, color = accentColor)) {
                        append(inner)
                    }
                    i = end + 1
                } else {
                    append(text[i])
                    i++
                }
            }
            else -> {
                append(text[i])
                i++
            }
        }
    }
}

internal fun stripMarkdownForPlainText(raw: String): String {
    return raw
        .replace(Regex("""^#{1,3}\s+""", RegexOption.MULTILINE), "")
        .replace(Regex("""^>\s+""", RegexOption.MULTILINE), "")
        .replace(Regex("""^---$""", RegexOption.MULTILINE), "")
        .replace("**", "")
        .replace("`", "")
        .trim()
}

@Composable
internal fun FormattedAiMessage(rawText: String) {
    val c = LocalSchoolAutoColors.current
    val blocks = remember(rawText) { parseAiMarkdown(rawText) }
    val bodyColor = MaterialTheme.colorScheme.onSurface
    val primaryColor = MaterialTheme.colorScheme.primary

    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        blocks.forEach { block ->
            when (block) {
                is AiBlock.Heading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = if (block.level <= 2) 4.dp else 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(if (block.level <= 2) 20.dp else 16.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(c.accent)
                        )
                        Text(
                            text = formatInlineMarkdown(block.text, bodyColor, primaryColor),
                            style = if (block.level <= 2) {
                                MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            } else {
                                MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            },
                            color = bodyColor
                        )
                    }
                }
                is AiBlock.KeyValue -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        border = BorderStroke(0.8.dp, c.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = block.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(0.45f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = formatInlineMarkdown(block.value, bodyColor, primaryColor),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = bodyColor,
                                modifier = Modifier.weight(0.55f)
                            )
                        }
                    }
                }
                is AiBlock.Bullet -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 7.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(c.accent)
                        )
                        Text(
                            text = formatInlineMarkdown(block.text, bodyColor, primaryColor),
                            style = MaterialTheme.typography.bodyMedium,
                            color = bodyColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                is AiBlock.Numbered -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = c.accent,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(22.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = block.number,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = c.onAccent
                                )
                            }
                        }
                        Text(
                            text = formatInlineMarkdown(block.text, bodyColor, primaryColor),
                            style = MaterialTheme.typography.bodyMedium,
                            color = bodyColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                is AiBlock.Callout -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, c.accent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(16.dp)
                            )
                            Text(
                                text = formatInlineMarkdown(block.text, MaterialTheme.colorScheme.onPrimaryContainer, primaryColor),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                AiBlock.Divider -> {
                    HorizontalDivider(
                        thickness = 0.8.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f),
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
                is AiBlock.Paragraph -> {
                    Text(
                        text = formatInlineMarkdown(block.text, bodyColor, primaryColor),
                        style = MaterialTheme.typography.bodyMedium,
                        color = bodyColor
                    )
                }
            }
        }
    }
}

