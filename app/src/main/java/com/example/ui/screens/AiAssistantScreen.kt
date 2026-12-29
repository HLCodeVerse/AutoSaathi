package com.example.ui.screens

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
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.AiChatSessionRecord
import com.example.data.local.AiModelConfigItem
import com.example.data.remote.AiChatMessage
import com.example.data.remote.AiDriverSnapshot
import com.example.data.remote.AiScreenContext
import com.example.data.remote.GeminiAssistantService
import com.example.domain.AppLanguage
import com.example.domain.MoneyAndDates
import com.example.ui.components.AiSnapshotHeaderCard
import com.example.ui.components.AutoSaathiCard
import com.example.ui.components.FormattedAiMessage
import com.example.ui.components.stripMarkdownForPlainText
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalSchoolAutoColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

@Composable
fun AiAssistantScreen(
    apiKey: String,
    model: String,
    messages: List<AiChatMessage>,
    sessions: List<AiChatSessionRecord>,
    activeSessionId: String?,
    busy: Boolean,
    errorText: String?,
    snapshot: AiDriverSnapshot?,
    adminModels: List<AiModelConfigItem> = emptyList(),
    customModels: List<String> = emptyList(),
    useManualOverride: Boolean = false,
    onSaveConfig: (key: String, model: String) -> Unit,
    onTestKey: (key: String, model: String, onResult: (Boolean, String) -> Unit) -> Unit,
    onSendPrompt: (prompt: String, context: AiScreenContext) -> Unit,
    onNewChat: () -> Unit,
    onSelectSession: (String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onClearAllHistory: () -> Unit,
    onAddCustomModel: (String) -> Unit = {},
    onUseAdminDefaultModel: () -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val lang = LocalAppLanguage.current
    val c = LocalSchoolAutoColors.current

    var selectedContext by remember { mutableStateOf(AiScreenContext.HOME) }
    var showHistory by remember { mutableStateOf(false) }
    var showKeySetup by remember(apiKey) { mutableStateOf(apiKey.isBlank()) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }

    var draftKey by remember(apiKey) { mutableStateOf(apiKey) }
    var draftModel by remember(model) { mutableStateOf(model) }
    var customModelInput by remember { mutableStateOf("") }
    var revealKey by remember { mutableStateOf(false) }
    var testingKey by remember { mutableStateOf(false) }
    var testStatus by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    var promptText by remember { mutableStateOf("") }
    var historyQuery by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }

    val availableModels = remember(adminModels, customModels) {
        GeminiAssistantService.buildAvailableModels(adminModels, customModels)
    }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, busy) {
        if (messages.isNotEmpty()) {
            runCatching { listState.animateScrollToItem(listState.layoutInfo.totalItemsCount - 1) }
        }
    }

    BackHandler(enabled = showHistory) { showHistory = false }

    // Text-to-Speech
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

    // SpeechRecognizer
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
                    if (!spoken.isNullOrBlank()) promptText = spoken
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

    val quickPrompts = remember(selectedContext, lang) {
        GeminiAssistantService.quickPromptsFor(selectedContext, lang)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .imePadding()
                .navigationBarsPadding()
        ) {
            // Top App Bar with warm ambient glow
            val headerBrush = if (c.isDark) {
                Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background))
            } else {
                Brush.verticalGradient(listOf(c.warmGlow.copy(alpha = 0.72f), MaterialTheme.colorScheme.background))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBrush)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (showHistory) showHistory = false else onBack()
                        },
                        shape = CircleShape,
                        color = c.obsidian,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_screen_back")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Brush.linearGradient(listOf(c.emberBright, c.emberDeep))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(2.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (showHistory) "Chat History" else "AutoSaathi AI",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (showHistory) "${sessions.size} saved conversation(s)" else "$model • ${selectedContext.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    // History Button with count badge
                    Box(contentAlignment = Alignment.Center) {
                        IconButton(
                            onClick = { showHistory = !showHistory },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("ai_history_button")
                        ) {
                            Icon(
                                imageVector = if (showHistory) Icons.Rounded.ChatBubbleOutline else Icons.Rounded.History,
                                contentDescription = "Chat history",
                                tint = if (showHistory) c.accent else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (!showHistory && sessions.isNotEmpty()) {
                            Surface(
                                shape = CircleShape,
                                color = c.accent,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 6.dp, end = 6.dp)
                            ) {
                                Text(
                                    text = sessions.size.coerceAtMost(99).toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = c.onAccent,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    // New Chat
                    IconButton(
                        onClick = {
                            onNewChat()
                            showHistory = false
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_new_chat_button")
                    ) {
                        Icon(Icons.Rounded.AddComment, contentDescription = "New chat")
                    }
                    // Key / Model Settings
                    IconButton(
                        onClick = {
                            showHistory = false
                            showKeySetup = !showKeySetup
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_screen_key_toggle")
                    ) {
                        Icon(
                            Icons.Rounded.Key,
                            contentDescription = "Gemini API Key",
                            tint = if (apiKey.isBlank()) c.red else c.green
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outlineVariant)

            AnimatedContent(
                targetState = showHistory,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "aiHistorySwitch",
                modifier = Modifier.weight(1f)
            ) { showingHistory ->
                if (showingHistory) {
                    // Full Chat History View
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = historyQuery,
                                onValueChange = { historyQuery = it },
                                placeholder = { Text("Search saved chats…") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.weight(1f)
                            )
                            if (sessions.isNotEmpty()) {
                                IconButton(
                                    onClick = { showClearHistoryDialog = true },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear all history", tint = c.red)
                                }
                            }
                        }

                        val filtered = remember(sessions, historyQuery) {
                            if (historyQuery.isBlank()) sessions
                            else sessions.filter { s ->
                                s.title.contains(historyQuery, ignoreCase = true) ||
                                    s.messages.any { it.text.contains(historyQuery, ignoreCase = true) }
                            }
                        }

                        if (filtered.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Text(
                                        text = if (historyQuery.isBlank()) "No chat history yet" else "No matching chats",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "Start a conversation and it will be saved here automatically.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Surface(
                                        onClick = {
                                            onNewChat()
                                            showHistory = false
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = c.accent
                                    ) {
                                        Text(
                                            text = "Start New Chat",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = c.onAccent,
                                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            val grouped = remember(filtered) { groupSessionsByDay(filtered) }
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 18.dp)
                            ) {
                                grouped.forEach { (bucket, itemsInBucket) ->
                                    item(key = "hdr_$bucket") {
                                        Text(
                                            text = bucket,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                                        )
                                    }
                                    items(itemsInBucket, key = { it.id }) { session ->
                                        val isCurrent = session.id == activeSessionId
                                        val lastMsg = session.messages.lastOrNull()?.text.orEmpty()
                                            .let { stripMarkdownForPlainText(it) }
                                        AutoSaathiCard(
                                            onClick = {
                                                onSelectSession(session.id)
                                                showHistory = false
                                            },
                                            containerColor = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                            else MaterialTheme.colorScheme.surface,
                                            cornerRadius = 18.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(if (isCurrent) c.accent else MaterialTheme.colorScheme.surfaceVariant),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.ChatBubbleOutline,
                                                        contentDescription = null,
                                                        tint = if (isCurrent) c.onAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        text = session.title,
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (lastMsg.isNotBlank()) {
                                                        Text(
                                                            text = lastMsg,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Text(
                                                        text = "${session.messages.size} msg • ${MoneyAndDates.formatTimestamp(session.updatedAtMs)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onDeleteSession(session.id) },
                                                    modifier = Modifier.size(48.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Delete,
                                                        contentDescription = "Delete chat",
                                                        tint = c.red.copy(alpha = 0.85f),
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Full-Screen Chat Workspace
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Setup API key drawer
                        AnimatedVisibility(visible = showKeySetup) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, c.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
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
                                            Text("Get Key")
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
                                        modifier = Modifier.fillMaxWidth()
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
                                            label = { Text("Custom model name") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f)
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
                                            modifier = Modifier.height(50.dp)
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
                                                draftModel = adminModels.firstOrNull { it.isDefault }?.modelId
                                                    ?: GeminiAssistantService.DEFAULT_MODEL
                                                testStatus = null
                                            }
                                        ) {
                                            Text("Follow Admin Default")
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
                                            Text(msg, style = MaterialTheme.typography.labelSmall, color = if (ok) c.green else c.red)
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
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Text(if (testingKey) "Testing…" else "Test Key")
                                        }
                                        Surface(
                                            onClick = {
                                                onSaveConfig(draftKey, draftModel)
                                                if (draftKey.isNotBlank()) showKeySetup = false
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            color = c.accent,
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text("Save Key", fontWeight = FontWeight.Bold, color = c.onAccent)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Topic / Focus Chips
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            items(AiScreenContext.entries) { ctx ->
                                FilterChip(
                                    selected = selectedContext == ctx,
                                    onClick = { selectedContext = ctx },
                                    label = { Text(ctx.label.substringBefore(" &"), maxLines = 1) }
                                )
                            }
                        }

                        // Chat messages
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (messages.isEmpty()) {
                                if (snapshot != null) {
                                    item { AiSnapshotHeaderCard(snapshot = snapshot) }
                                }
                                item {
                                    Text(
                                        text = "Suggested Questions",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                                    )
                                }
                                items(quickPrompts) { prompt ->
                                    AutoSaathiCard(
                                        onClick = { onSendPrompt(prompt, selectedContext) },
                                        cornerRadius = 16.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = c.accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = prompt,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            } else {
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
                                            modifier = Modifier.fillMaxWidth(if (msg.isUser) 0.84f else 0.96f)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                if (msg.isUser) {
                                                    Text(
                                                        text = msg.text,
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                        color = c.onAccent
                                                    )
                                                    Text(
                                                        text = MoneyAndDates.formatTimestamp(msg.timestampMs),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = c.onAccent.copy(alpha = 0.72f)
                                                    )
                                                } else {
                                                    FormattedAiMessage(rawText = msg.text)
                                                    HorizontalDivider(
                                                        thickness = 0.7.dp,
                                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                                    )
                                                    val plainText = remember(msg.text) { stripMarkdownForPlainText(msg.text) }
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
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
                                                                onClick = { tts.speak(plainText, TextToSpeech.QUEUE_FLUSH, null, msg.id) },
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
                                                                    runCatching { context.startActivity(Intent.createChooser(share, "Share")) }
                                                                },
                                                                modifier = Modifier.size(48.dp)
                                                            ) {
                                                                Icon(Icons.Rounded.Share, contentDescription = "Share", modifier = Modifier.size(18.dp))
                                                            }
                                                        }
                                                        Text(
                                                            text = MoneyAndDates.formatTimestamp(msg.timestampMs),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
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
                                                text = "Analyzing driver data & transactions…",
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
                                color = c.red,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }

                        // Fixed bottom composer
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp
                        ) {
                            Column {
                                HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
                                            .testTag("ai_screen_mic_button")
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
                                        placeholder = { Text(if (isListening) "Listening…" else "Ask AutoSaathi AI…") },
                                        maxLines = 4,
                                        shape = RoundedCornerShape(24.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("ai_screen_prompt_input")
                                    )

                                    Surface(
                                        onClick = {
                                            val q = promptText.trim()
                                            if (q.isNotEmpty()) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSendPrompt(q, selectedContext)
                                                promptText = ""
                                            }
                                        },
                                        enabled = !busy && promptText.isNotBlank(),
                                        shape = CircleShape,
                                        color = c.accent,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("ai_screen_send_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = c.onAccent)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text("Clear all chat history?", fontWeight = FontWeight.Bold) },
            text = { Text("All ${sessions.size} saved conversation(s) will be removed permanently.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAllHistory()
                        showClearHistoryDialog = false
                    }
                ) {
                    Text("Clear All", color = c.red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

private fun groupSessionsByDay(sessions: List<AiChatSessionRecord>): List<Pair<String, List<AiChatSessionRecord>>> {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val yesterday = today.minusDays(1)
    return sessions
        .sortedByDescending { it.updatedAtMs }
        .groupBy { s ->
            val date = Instant.ofEpochMilli(s.updatedAtMs).atZone(zone).toLocalDate()
            when (date) {
                today -> "Today"
                yesterday -> "Yesterday"
                else -> "Earlier"
            }
        }
        .entries
        .map { it.key to it.value }
}
