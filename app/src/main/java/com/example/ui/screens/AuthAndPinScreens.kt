package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.domain.AppLanguage
import com.example.domain.BiometricAuthHelper
import com.example.domain.PhoneNumberHelper
import com.example.domain.SoundEffectsManager
import com.example.ui.PhoneAuthStep
import com.example.ui.components.ObsidianPatternHeader
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.LocalSoundEnabled
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.OverrideSystemBarIcons
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt


enum class AuthMode {
    WHATSAPP,
    EMAIL
}

enum class WhatsAppSubMode {
    LOGIN,
    REGISTER
}

/**
 * Editorial, driver-first Auth experience:
 *  - WhatsApp OTP login (Primary): Auto-detect SIM phone number via Google Play Services,
 *    instant 6-digit WhatsApp verification code via WhatsApp Gateway, zero password hassle.
 *  - Email & Password login (Secondary): Traditional email credentials.
 *  - Signature curved Obsidian header with diamond lattice pattern & multi-language switcher.
 */
@Composable
fun AuthScreen(
    selectedLanguage: AppLanguage = AppLanguage.ODIA,
    busy: Boolean,
    errorText: String?,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String, String) -> Unit,
    onClearError: () -> Unit,
    phoneAuthStep: PhoneAuthStep = PhoneAuthStep.ENTER_PHONE,
    pendingPhone: String = "",
    phoneAuthBusy: Boolean = false,
    phoneAuthError: String? = null,
    phoneAuthSuccessNotice: String? = null,
    phoneAuthNotRegistered: Boolean = false,
    otpCooldownSeconds: Int = 0,
    onRequestWhatsAppOtp: (String, String) -> Unit = { _, _ -> },
    onVerifyWhatsAppOtp: (String) -> Unit = {},
    onResendWhatsAppOtp: () -> Unit = {},
    onRegisterDriver: (String, String, String) -> Unit = { _, _, _ -> },
    onBackToPhone: () -> Unit = {},
    onClearPhoneError: () -> Unit = {}
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val reduced = LocalReducedMotion.current
    val focusManager = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val activity = context as? Activity

    OverrideSystemBarIcons(darkStatusIcons = false, darkNavIcons = !c.isDark)

    var authMode by remember { mutableStateOf(AuthMode.WHATSAPP) }
    var whatsAppSubMode by remember { mutableStateOf(WhatsAppSubMode.LOGIN) }
    var isRegister by remember { mutableStateOf(false) }

    // Phone / WhatsApp state
    var phoneInput by remember { mutableStateOf("") }
    var driverNameInput by remember { mutableStateOf("") }
    var regVehicleNo by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }

    // Email state
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var entered by remember { mutableStateOf(reduced) }

    // Google Play Services SIM Phone Hint Launcher
    val phoneHintLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val extracted = PhoneNumberHelper.extractPhoneNumber(context, result.data)
            if (!extracted.isNullOrBlank()) {
                val normalized = PhoneNumberHelper.normalizeTo10Digits(extracted)
                phoneInput = normalized
                onClearPhoneError()
            }
        }
    }

    fun triggerSimDetection() {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        activity?.let { act ->
            PhoneNumberHelper.requestPhoneNumberHint(
                activity = act,
                launcher = phoneHintLauncher,
                onError = { /* fallback gracefully */ }
            )
        }
    }

    // Auto prompt SIM hint on first entry if phone is empty
    LaunchedEffect(Unit) {
        if (!reduced) delay(40L)
        entered = true
        if (phoneInput.isBlank() && activity != null) {
            delay(300L)
            triggerSimDetection()
        }
    }

    val submitEmailAction = {
        focusManager.clearFocus()
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (isRegister) onSignUp(driverNameInput.trim(), email.trim(), password)
        else onSignIn(email.trim(), password)
    }

    val sendOtpAction = {
        focusManager.clearFocus()
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val clean = PhoneNumberHelper.normalizeTo10Digits(phoneInput)
        if (clean.length == 10) {
            onRequestWhatsAppOtp(clean, driverNameInput.trim())
        }
    }

    val verifyOtpAction = {
        focusManager.clearFocus()
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (otpInput.length == 6) {
            onVerifyWhatsAppOtp(otpInput.trim())
        }
    }

    val pageBg = MaterialTheme.colorScheme.background
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val hairlineArcColor = if (c.isDark) Color.White.copy(alpha = 0.05f) else Color(0xFFE7E7E2)
    val trackBg = if (c.isDark) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFEBEBE6)
    val ctaBg = if (c.isDark) c.accent else c.obsidian
    val ctaContent = Color.White
    val arrowCircleBg = if (c.isDark) Color.White.copy(alpha = 0.22f) else c.accent
    val whatsAppGreen = Color(0xFF25D366)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBg)
    ) {
        // Subtle editorial corner hairline arc on the alabaster canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = hairlineArcColor,
                radius = size.minDimension * 0.28f,
                center = Offset(size.width * 1.06f, size.height * 0.86f),
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawCircle(
                color = c.accent.copy(alpha = if (c.isDark) 0.14f else 0.16f),
                radius = size.minDimension * 0.16f,
                center = Offset(-size.width * 0.06f, size.height * 0.96f),
                style = Stroke(width = 1.4.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top curved Obsidian diamond-lattice header
            ObsidianPatternHeader(cornerRadius = 32.dp) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .align(Alignment.Center)
                        .statusBarsPadding()
                        .padding(horizontal = 22.dp)
                        .padding(top = 12.dp, bottom = 30.dp)
                ) {
                    // Brand mark + compact language switcher pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Image(
                            painter = painterResource(R.drawable.app_logo_brand),
                            contentDescription = s.appName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .height(38.dp)
                                .testTag("auth_brand_logo")
                        )

                        // Sleek frosted glass pill language switcher
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                        ) {
                            Row(
                                modifier = Modifier.padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                AppLanguage.entries.forEach { langOption ->
                                    val isSel = langOption == selectedLanguage
                                    Surface(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectLanguage(langOption)
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (isSel) Color.White else Color.Transparent,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .height(34.dp)
                                            .testTag("auth_lang_${langOption.code}")
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 9.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = langOption.nativeName,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (isSel) c.obsidian else Color.White.copy(alpha = 0.85f),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(28.dp))

                    // Dynamic greeting depending on auth mode & step
                    if (authMode == AuthMode.WHATSAPP) {
                        if (phoneAuthStep == PhoneAuthStep.VERIFY_OTP) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = whatsAppGreen,
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Phone,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Verify Code",
                                        style = MaterialTheme.typography.headlineLarge.copy(
                                            fontSize = 28.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = (-0.8).sp
                                        ),
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = "Enter the 6-digit code sent to +91 $pendingPhone via WhatsApp.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.76f)
                                )
                            }
                        } else if (whatsAppSubMode == WhatsAppSubMode.REGISTER) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = whatsAppGreen,
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Person,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Driver Registration",
                                        style = MaterialTheme.typography.headlineLarge.copy(
                                            fontSize = 28.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = (-0.8).sp
                                        ),
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = "Register your mobile number & auto to become an approved driver.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.76f)
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = whatsAppGreen,
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Phone,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Driver Login",
                                        style = MaterialTheme.typography.headlineLarge.copy(
                                            fontSize = 30.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = (-0.8).sp
                                        ),
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = "Instant WhatsApp OTP login for registered and approved drivers.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                            }
                        }
                    } else {
                        AnimatedContent(
                            targetState = isRegister,
                            transitionSpec = {
                                (fadeIn(tween(220)) + slideInVertically(tween(240)) { it / 3 }) togetherWith
                                    fadeOut(tween(140))
                            },
                            label = "authHeaderText"
                        ) { reg ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (reg) "Create account" else "Welcome back",
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontSize = 30.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.8).sp
                                    ),
                                    color = Color.White
                                )
                                Text(
                                    text = if (reg) {
                                        "Set up your driver console in seconds."
                                    } else {
                                        "Sign in to manage daily rides and fees."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.68f)
                                )
                            }
                        }
                    }
                }
            }

            // Form Area
            AnimatedVisibility(
                visible = entered,
                enter = fadeIn(tween(340, delayMillis = 80)) +
                    slideInVertically(
                        tween(380, delayMillis = 80, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
                    ) { 28 },
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 22.dp)
                        .padding(top = 20.dp, bottom = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top Mode Switcher: WhatsApp OTP vs Email Password
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = trackBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("auth_mode_selector")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                        ) {
                            // WhatsApp Tab
                            val isWhatsApp = authMode == AuthMode.WHATSAPP
                            Surface(
                                onClick = {
                                    if (!isWhatsApp) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        authMode = AuthMode.WHATSAPP
                                        onClearPhoneError()
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = if (isWhatsApp) (if (c.isDark) c.accent else c.obsidian) else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .testTag("auth_mode_whatsapp")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Phone,
                                        contentDescription = null,
                                        tint = if (isWhatsApp) Color.White else muted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "WhatsApp OTP",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isWhatsApp) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = if (isWhatsApp) Color.White else muted
                                    )
                                }
                            }

                            // Email Tab
                            val isEmail = authMode == AuthMode.EMAIL
                            Surface(
                                onClick = {
                                    if (!isEmail) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        authMode = AuthMode.EMAIL
                                        onClearError()
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = if (isEmail) (if (c.isDark) c.accent else c.obsidian) else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .testTag("auth_mode_email")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Email,
                                        contentDescription = null,
                                        tint = if (isEmail) Color.White else muted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Email / Password",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isEmail) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = if (isEmail) Color.White else muted
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = if (authMode == AuthMode.WHATSAPP) whatsAppGreen else c.accent,
                        unfocusedBorderColor = if (c.isDark) c.cardBorder else Color(0xFFE6E6E1),
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedLeadingIconColor = if (authMode == AuthMode.WHATSAPP) whatsAppGreen else c.accent,
                        unfocusedLeadingIconColor = muted,
                        focusedLabelColor = if (authMode == AuthMode.WHATSAPP) whatsAppGreen else c.accent,
                        unfocusedLabelColor = muted,
                        cursorColor = if (authMode == AuthMode.WHATSAPP) whatsAppGreen else c.accent
                    )

                    // ----------------------------------------------------
                    // WHATSAPP LOGIN FLOW
                    // ----------------------------------------------------
                    if (authMode == AuthMode.WHATSAPP) {
                        if (phoneAuthStep == PhoneAuthStep.ENTER_PHONE) {
                            if (whatsAppSubMode == WhatsAppSubMode.REGISTER) {
                                // --------------------------------------------
                                // DRIVER REGISTRATION VIEW
                                // --------------------------------------------
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    // Info Card
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (c.isDark) Color(0xFF1E2822) else Color(0xFFEEF9F2),
                                        border = BorderStroke(1.dp, whatsAppGreen.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = whatsAppGreen,
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Person,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Column {
                                                Text(
                                                    text = "Driver Registration",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = if (c.isDark) Color.White else Color(0xFF0F3E22)
                                                )
                                                Text(
                                                    text = "Create your driver account to enable WhatsApp OTP access",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = muted
                                                )
                                            }
                                        }
                                    }

                                    // Full Name input
                                    OutlinedTextField(
                                        value = driverNameInput,
                                        onValueChange = { driverNameInput = it; onClearPhoneError() },
                                        label = { Text("Driver Full Name *") },
                                        placeholder = { Text("e.g. Ramesh Sahu") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Person,
                                                contentDescription = null,
                                                tint = whatsAppGreen
                                            )
                                        },
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Text,
                                            imeAction = ImeAction.Next
                                        ),
                                        singleLine = true,
                                        colors = fieldColors,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("auth_reg_name_input")
                                    )

                                    // Mobile Number with SIM detect
                                    OutlinedTextField(
                                        value = phoneInput,
                                        onValueChange = { raw ->
                                            val digits = raw.filter(Char::isDigit).take(10)
                                            phoneInput = digits
                                            onClearPhoneError()
                                        },
                                        label = { Text("Mobile Number (WhatsApp) *") },
                                        placeholder = { Text("98765 43210") },
                                        leadingIcon = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(start = 12.dp, end = 6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Phone,
                                                    contentDescription = null,
                                                    tint = whatsAppGreen,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = "+91",
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .width(1.dp)
                                                        .height(20.dp)
                                                        .background(if (c.isDark) c.cardBorder else Color(0xFFDCDCD7))
                                                )
                                            }
                                        },
                                        trailingIcon = {
                                            IconButton(
                                                onClick = { triggerSimDetection() },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.SimCard,
                                                    contentDescription = "Detect SIM",
                                                    tint = whatsAppGreen
                                                )
                                            }
                                        },
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Phone,
                                            imeAction = ImeAction.Next
                                        ),
                                        singleLine = true,
                                        colors = fieldColors,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("auth_reg_phone_input")
                                    )

                                    // Auto Rickshaw / Vehicle number input
                                    OutlinedTextField(
                                        value = regVehicleNo,
                                        onValueChange = { regVehicleNo = it.uppercase(); onClearPhoneError() },
                                        label = { Text("Auto / Vehicle Number (Optional)") },
                                        placeholder = { Text("e.g. OD-02-AB-1234") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Shield,
                                                contentDescription = null,
                                                tint = muted
                                            )
                                        },
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Text,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                if (!phoneAuthBusy && phoneInput.length == 10 && driverNameInput.trim().isNotBlank()) {
                                                    focusManager.clearFocus()
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onRegisterDriver(driverNameInput.trim(), phoneInput, regVehicleNo.trim())
                                                }
                                            }
                                        ),
                                        singleLine = true,
                                        colors = fieldColors,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("auth_reg_vehicle_input")
                                    )

                                    // Error display
                                    AnimatedVisibility(visible = !phoneAuthError.isNullOrBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = c.redBg,
                                            border = BorderStroke(1.dp, c.red.copy(alpha = 0.28f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = phoneAuthError.orEmpty(),
                                                color = c.red,
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(4.dp))

                                    // Register Driver CTA Button
                                    val canRegister = phoneInput.length == 10 && driverNameInput.trim().isNotBlank() && !phoneAuthBusy
                                    Surface(
                                        onClick = {
                                            if (canRegister) {
                                                focusManager.clearFocus()
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onRegisterDriver(driverNameInput.trim(), phoneInput, regVehicleNo.trim())
                                            }
                                        },
                                        enabled = canRegister,
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (canRegister) (if (c.isDark) whatsAppGreen else c.obsidian) else muted.copy(alpha = 0.25f),
                                        shadowElevation = if (canRegister && !c.isDark) 4.dp else 0.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("auth_register_driver_button")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 14.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (phoneAuthBusy) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(20.dp),
                                                    strokeWidth = 2.4.dp,
                                                    color = Color.White
                                                )
                                            } else {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Person,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = "Register as Driver",
                                                        style = MaterialTheme.typography.titleSmall.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            letterSpacing = 0.2.sp
                                                        ),
                                                        color = Color.White
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.CenterEnd)
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(if (c.isDark) Color.Black.copy(alpha = 0.2f) else whatsAppGreen),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(8.dp))

                                    // Switch back to Login
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                whatsAppSubMode = WhatsAppSubMode.LOGIN
                                                onClearPhoneError()
                                            }
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Already registered?",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = muted
                                            )
                                            Text(
                                                text = "Sign In with WhatsApp",
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                color = whatsAppGreen
                                            )
                                        }
                                    }
                                }
                            } else {
                                // --------------------------------------------
                                // DRIVER LOGIN VIEW (REGISTERED & APPROVED ONLY)
                                // --------------------------------------------
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    // Auto-fill SIM detected chip banner
                                    Surface(
                                        onClick = { triggerSimDetection() },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (c.isDark) Color(0xFF1E2822) else Color(0xFFEEF9F2),
                                        border = BorderStroke(1.dp, whatsAppGreen.copy(alpha = 0.35f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("auth_sim_detect_button")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = whatsAppGreen,
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.SimCard,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                                Column {
                                                    Text(
                                                        text = "Auto-detect Phone from SIM",
                                                        style = MaterialTheme.typography.titleSmall.copy(
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = if (c.isDark) Color.White else Color(0xFF0F3E22)
                                                    )
                                                    Text(
                                                        text = "Tap to choose your phone number effortlessly",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = muted
                                                    )
                                                }
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = null,
                                                tint = whatsAppGreen,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    // Phone number input
                                    OutlinedTextField(
                                        value = phoneInput,
                                        onValueChange = { raw ->
                                            val digits = raw.filter(Char::isDigit).take(10)
                                            phoneInput = digits
                                            onClearPhoneError()
                                        },
                                        label = { Text("Registered Mobile Number") },
                                        placeholder = { Text("98765 43210") },
                                        leadingIcon = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(start = 12.dp, end = 6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Phone,
                                                    contentDescription = null,
                                                    tint = whatsAppGreen,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = "+91",
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .width(1.dp)
                                                        .height(20.dp)
                                                        .background(if (c.isDark) c.cardBorder else Color(0xFFDCDCD7))
                                                )
                                            }
                                        },
                                        trailingIcon = {
                                            IconButton(
                                                onClick = { triggerSimDetection() },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.SimCard,
                                                    contentDescription = "Detect SIM",
                                                    tint = whatsAppGreen
                                                )
                                            }
                                        },
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Phone,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                if (!phoneAuthBusy && phoneInput.length == 10) {
                                                    sendOtpAction()
                                                }
                                            }
                                        ),
                                        singleLine = true,
                                        colors = fieldColors,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("auth_phone_input")
                                    )

                                    // Success notice banner
                                    AnimatedVisibility(visible = !phoneAuthSuccessNotice.isNullOrBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (c.isDark) Color(0xFF192C20) else Color(0xFFE8F7EE),
                                            border = BorderStroke(1.dp, whatsAppGreen.copy(alpha = 0.35f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = whatsAppGreen,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = phoneAuthSuccessNotice.orEmpty(),
                                                    color = if (c.isDark) Color(0xFF99E6B8) else Color(0xFF0F5A2E),
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            }
                                        }
                                    }

                                    // Prominent Driver Not Registered Warning Banner with direct Register action
                                    AnimatedVisibility(visible = phoneAuthNotRegistered) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = c.redBg,
                                            border = BorderStroke(1.dp, c.red.copy(alpha = 0.35f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("auth_not_registered_banner")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Shield,
                                                        contentDescription = null,
                                                        tint = c.red,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = "Driver Not Registered",
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = c.red
                                                    )
                                                }
                                                Text(
                                                    text = phoneAuthError ?: "This mobile number is not registered as a driver. Please register as a driver first to continue.",
                                                    color = c.red,
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                                Surface(
                                                    onClick = {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        whatsAppSubMode = WhatsAppSubMode.REGISTER
                                                        onClearPhoneError()
                                                    },
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = c.red,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(42.dp)
                                                        .testTag("auth_go_to_register_button")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxSize(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Person,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(
                                                            text = "Register as a Driver",
                                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                            color = Color.White
                                                        )
                                                        Spacer(Modifier.width(4.dp))
                                                        Icon(
                                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Standard Error banner (e.g. unapproved / blocked or network)
                                    AnimatedVisibility(visible = !phoneAuthError.isNullOrBlank() && !phoneAuthNotRegistered) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = c.redBg,
                                            border = BorderStroke(1.dp, c.red.copy(alpha = 0.28f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = phoneAuthError.orEmpty(),
                                                color = c.red,
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(4.dp))

                                    // Send WhatsApp Code Button
                                    val canSend = phoneInput.length == 10 && !phoneAuthBusy
                                    Surface(
                                        onClick = { if (canSend) sendOtpAction() },
                                        enabled = canSend,
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (canSend) (if (c.isDark) whatsAppGreen else c.obsidian) else muted.copy(alpha = 0.25f),
                                        shadowElevation = if (canSend && !c.isDark) 4.dp else 0.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("auth_send_otp_button")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 14.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (phoneAuthBusy) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(20.dp),
                                                    strokeWidth = 2.4.dp,
                                                    color = Color.White
                                                )
                                            } else {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Phone,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = "Send Code via WhatsApp",
                                                        style = MaterialTheme.typography.titleSmall.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            letterSpacing = 0.2.sp
                                                        ),
                                                        color = Color.White
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.CenterEnd)
                                                        .size(36.dp)
                                                        .clip(CircleShape)
                                                        .background(if (c.isDark) Color.Black.copy(alpha = 0.2f) else whatsAppGreen),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(8.dp))

                                    // Secondary Switch to Register as Driver
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                whatsAppSubMode = WhatsAppSubMode.REGISTER
                                                onClearPhoneError()
                                            }
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "New driver?",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = muted
                                            )
                                            Text(
                                                text = "Register as a Driver",
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                color = whatsAppGreen
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(6.dp))

                                    // Informational hint
                                    Text(
                                        text = "Only registered and approved drivers can log in via WhatsApp OTP.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = muted,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    )
                                }
                            }
                        } else {
                            // ------------------------------------------------
                            // STEP: VERIFY OTP
                            // ------------------------------------------------
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Number info + Edit link
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (c.isDark) Color(0xFF1E2822) else Color(0xFFEEF9F2),
                                    border = BorderStroke(1.dp, whatsAppGreen.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(
                                                text = "Verification code sent to:",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = muted
                                            )
                                            Text(
                                                text = "+91 $pendingPhone",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (c.isDark) Color.White else Color(0xFF0F3E22)
                                            )
                                        }
                                        Surface(
                                            onClick = onBackToPhone,
                                            shape = RoundedCornerShape(999.dp),
                                            color = whatsAppGreen.copy(alpha = 0.15f),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("auth_change_number_button")
                                        ) {
                                            Text(
                                                text = "Change",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = whatsAppGreen,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(4.dp))

                                Text(
                                    text = "Enter 6-Digit Code",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground
                                )

                                // 6-digit OTP Box Field
                                OtpInputField(
                                    value = otpInput,
                                    onValueChange = {
                                        otpInput = it
                                        onClearPhoneError()
                                    },
                                    onComplete = { completedCode ->
                                        onVerifyWhatsAppOtp(completedCode)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                // Error display
                                AnimatedVisibility(visible = !phoneAuthError.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = c.redBg,
                                        border = BorderStroke(1.dp, c.red.copy(alpha = 0.28f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = phoneAuthError.orEmpty(),
                                            color = c.red,
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                        )
                                    }
                                }

                                // Resend Timer / Action
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (otpCooldownSeconds > 0) {
                                        Text(
                                            text = "Resend code in ${otpCooldownSeconds}s",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = muted
                                        )
                                    } else {
                                        Surface(
                                            onClick = onResendWhatsAppOtp,
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color.Transparent,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("auth_resend_otp_button")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Refresh,
                                                    contentDescription = null,
                                                    tint = whatsAppGreen,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "Resend Code via WhatsApp",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = whatsAppGreen
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(4.dp))

                                // Verify & Sign In CTA
                                val canVerify = otpInput.length == 6 && !phoneAuthBusy
                                Surface(
                                    onClick = { if (canVerify) verifyOtpAction() },
                                    enabled = canVerify,
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (canVerify) (if (c.isDark) whatsAppGreen else c.obsidian) else muted.copy(alpha = 0.25f),
                                    shadowElevation = if (canVerify && !c.isDark) 4.dp else 0.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("auth_verify_otp_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (phoneAuthBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.4.dp,
                                                color = Color.White
                                            )
                                        } else {
                                            Text(
                                                text = "Verify & Sign In",
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 0.2.sp
                                                ),
                                                color = Color.White
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.CenterEnd)
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(if (c.isDark) Color.Black.copy(alpha = 0.2f) else whatsAppGreen),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // ----------------------------------------------------
                        // EMAIL & PASSWORD FLOW
                        // ----------------------------------------------------
                        // Gliding pill Sign In / Create Account switcher
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(trackBg)
                                .padding(4.dp)
                        ) {
                            val halfWidth = maxWidth / 2
                            val pillOffset by animateDpAsState(
                                targetValue = if (isRegister) halfWidth else 0.dp,
                                animationSpec = if (reduced) tween(0) else spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "authTabPill"
                            )
                            val activePillColor = if (c.isDark) c.accent else c.obsidian
                            Box(
                                modifier = Modifier
                                    .offset(x = pillOffset)
                                    .width(halfWidth)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(activePillColor)
                            )
                            Row(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            if (isRegister) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                isRegister = false
                                                onClearError()
                                            }
                                        }
                                        .testTag("auth_tab_signin"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val textColor by animateColorAsState(
                                        targetValue = if (!isRegister) Color.White else muted,
                                        animationSpec = tween(180),
                                        label = "signInText"
                                    )
                                    Text(
                                        text = s.signIn,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (!isRegister) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = textColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            if (!isRegister) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                isRegister = true
                                                onClearError()
                                            }
                                        }
                                        .testTag("auth_tab_register"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val textColor by animateColorAsState(
                                        targetValue = if (isRegister) Color.White else muted,
                                        animationSpec = tween(180),
                                        label = "registerText"
                                    )
                                    Text(
                                        text = s.createAccount,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (isRegister) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = textColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(18.dp))

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            AnimatedVisibility(
                                visible = isRegister,
                                enter = expandVertically(tween(240)) + fadeIn(tween(200)),
                                exit = shrinkVertically(tween(180)) + fadeOut(tween(120))
                            ) {
                                OutlinedTextField(
                                    value = driverNameInput,
                                    onValueChange = { driverNameInput = it; onClearError() },
                                    label = { Text(s.driverName) },
                                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    singleLine = true,
                                    colors = fieldColors,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_name_input")
                                )
                            }

                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it; onClearError() },
                                label = { Text(s.email) },
                                leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Next
                                ),
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_email_input")
                            )

                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it; onClearError() },
                                label = { Text(s.password) },
                                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                trailingIcon = {
                                    IconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            showPassword = !showPassword
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = "Toggle password",
                                            tint = muted
                                        )
                                    }
                                },
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = { if (!busy) submitEmailAction() }),
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_password_input")
                            )

                            AnimatedVisibility(visible = !errorText.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = c.redBg,
                                    border = BorderStroke(1.dp, c.red.copy(alpha = 0.28f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = errorText.orEmpty(),
                                        color = c.red,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.height(6.dp))

                            // Signature Obsidian Pill CTA with Ember Orange Arrow Circle
                            val ctaInteraction = remember { MutableInteractionSource() }
                            val ctaPressed by ctaInteraction.collectIsPressedAsState()
                            val ctaScale by animateFloatAsState(
                                targetValue = if (ctaPressed && !reduced) 0.97f else 1f,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "authCtaScale"
                            )
                            Surface(
                                onClick = submitEmailAction,
                                enabled = !busy,
                                interactionSource = ctaInteraction,
                                shape = RoundedCornerShape(999.dp),
                                color = ctaBg,
                                shadowElevation = if (c.isDark) 0.dp else 4.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .graphicsLayer {
                                        scaleX = ctaScale
                                        scaleY = ctaScale
                                    }
                                    .testTag("auth_submit_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (busy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.4.dp,
                                            color = ctaContent
                                        )
                                    } else {
                                        Text(
                                            text = if (isRegister) s.createAccount else s.signIn,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.2.sp
                                            ),
                                            color = ctaContent
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.CenterEnd)
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(arrowCircleBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        // Accessible secondary mode switch
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    isRegister = !isRegister
                                    onClearError()
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isRegister) "Already registered?" else "New driver?",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = muted
                                )
                                Text(
                                    text = if (isRegister) s.signIn else s.createAccount,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = c.accent
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    // Calm trust caption
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = muted.copy(alpha = 0.65f),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Offline-first & securely synced",
                            style = MaterialTheme.typography.labelSmall,
                            color = muted.copy(alpha = 0.72f)
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
}

/**
 * 6-digit OTP Input field:
 *  - Displays 6 cleanly separated focus-advancing digit boxes.
 *  - Backspace navigates to the previous box.
 *  - Full paste support (e.g. pasted 6 digits fills all boxes).
 *  - Auto-submits on completion.
 */
@Composable
fun OtpInputField(
    value: String,
    onValueChange: (String) -> Unit,
    length: Int = 6,
    onComplete: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val focusRequester = remember { FocusRequester() }
    val isDark = LocalSchoolAutoColors.current.isDark

    BasicTextField(
        value = TextFieldValue(
            text = value,
            selection = TextRange(value.length)
        ),
        onValueChange = { tfv ->
            val filtered = tfv.text.filter { it.isDigit() }.take(length)
            if (filtered != value) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onValueChange(filtered)
                if (filtered.length == length) {
                    onComplete(filtered)
                }
            }
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.NumberPassword,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(
            onDone = {
                if (value.length == length) {
                    onComplete(value)
                }
            }
        ),
        modifier = Modifier
            .size(1.dp)
            .alpha(0f)
            .focusRequester(focusRequester)
            .testTag("otp_hidden_input")
    )

    LaunchedEffect(Unit) {
        delay(150L)
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {}
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                try {
                    focusRequester.requestFocus()
                } catch (_: Exception) {}
            },
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until length) {
            val char = value.getOrNull(i)?.toString() ?: ""
            val isFocused = value.length == i
            val isFilled = char.isNotEmpty()

            val borderColor = when {
                isFocused -> Color(0xFF25D366)
                isFilled -> if (isDark) Color(0xFF7C5CFC) else Color(0xFF1C1C1E)
                else -> if (isDark) Color(0xFF333336) else Color(0xFFD4D4CE)
            }
            val bgColor = when {
                isFocused -> if (isDark) Color(0xFF1E2D24) else Color(0xFFEEF9F2)
                isFilled -> if (isDark) Color(0xFF242428) else Color(0xFFFFFFFF)
                else -> if (isDark) Color(0xFF1A1A1D) else Color(0xFFF7F7F5)
            }

            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor)
                    .border(
                        width = if (isFocused) 2.dp else 1.dp,
                        color = borderColor,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .testTag("auth_otp_box_$i"),
                contentAlignment = Alignment.Center
            ) {
                if (char.isNotEmpty()) {
                    Text(
                        text = char,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp
                        ),
                        color = if (isDark) Color.White else Color(0xFF111111)
                    )
                } else if (isFocused) {
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(20.dp)
                            .background(Color(0xFF25D366))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFF48484A) else Color(0xFFCCCCCC))
                    )
                }
            }
        }
    }
}

@Composable
fun PinLockScreen(
    biometricEnabled: Boolean = false,
    onVerifyPin: (String) -> Boolean,
    onBiometricUnlock: () -> Unit = {}
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val soundOn = LocalSoundEnabled.current
    val reduced = LocalReducedMotion.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()

    OverrideSystemBarIcons(darkStatusIcons = !c.isDark, darkNavIcons = !c.isDark)

    val biometricAvailable = remember(context) { BiometricAuthHelper.isAvailable(context) }
    val showFingerprint = biometricEnabled && biometricAvailable && activity != null

    var entered by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    var bioMessage by remember { mutableStateOf<String?>(null) }
    val shakeOffset = remember { Animatable(0f) }

    fun triggerBiometric() {
        if (activity == null) return
        bioMessage = null
        BiometricAuthHelper.showPrompt(
            activity = activity,
            title = "Unlock AutoSaathi",
            subtitle = "Use your fingerprint to open the app",
            negativeButtonText = "Use PIN",
            onSuccess = {
                SoundEffectsManager.playSuccess(soundOn)
                onBiometricUnlock()
            },
            onError = { msg -> bioMessage = msg }
        )
    }

    LaunchedEffect(showFingerprint) {
        if (showFingerprint) triggerBiometric()
    }

    val titleColor = MaterialTheme.colorScheme.onBackground
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val hairlineArcColor = if (c.isDark) Color.White.copy(alpha = 0.05f) else Color(0xFFE7E7E2)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        // Minimal geometric arcs echoing Splash & Walkthrough
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = hairlineArcColor,
                radius = size.minDimension * 0.24f,
                center = Offset(-size.width * 0.08f, size.height * 0.14f),
                style = Stroke(width = 1.4.dp.toPx())
            )
            drawCircle(
                color = c.accent.copy(alpha = if (c.isDark) 0.14f else 0.18f),
                radius = size.minDimension * 0.18f,
                center = Offset(size.width * 1.04f, size.height * 0.84f),
                style = Stroke(width = 1.4.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Signature Ember Orange ringed driver avatar (Ref Image 1 Profile)
            Box(modifier = Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .border(2.5.dp, c.accent, CircleShape)
                        .padding(5.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.dvr),
                        contentDescription = s.appName,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = c.obsidian,
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.background),
                    modifier = Modifier
                        .size(28.dp)
                        .align(Alignment.BottomEnd)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (showFingerprint) Icons.Rounded.Fingerprint else Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = Color.White
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            Text(
                text = s.enterPin,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp
                ),
                color = titleColor
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (showFingerprint) "Use fingerprint or enter 4-digit PIN" else "Enter your 4-digit driver PIN",
                style = MaterialTheme.typography.bodySmall,
                color = mutedColor,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(26.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
            ) {
                repeat(4) { idx ->
                    val filled = idx < entered.length
                    val dotScale by animateFloatAsState(
                        targetValue = if (filled && !reduced) 1.2f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "pinDot"
                    )
                    val dotColor = when {
                        wrong -> c.red
                        filled -> c.accent
                        else -> Color.Transparent
                    }
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .graphicsLayer {
                                scaleX = dotScale
                                scaleY = dotScale
                            }
                            .clip(CircleShape)
                            .background(dotColor)
                            .border(
                                width = if (filled || wrong) 0.dp else 1.8.dp,
                                color = mutedColor.copy(alpha = 0.4f),
                                shape = CircleShape
                            )
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Box(modifier = Modifier.height(20.dp), contentAlignment = Alignment.Center) {
                if (wrong) {
                    Text(
                        s.wrongPin,
                        color = c.red,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                } else if (!bioMessage.isNullOrBlank()) {
                    Text(
                        bioMessage.orEmpty(),
                        color = c.amber,
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Spacer(Modifier.height(18.dp))

            val keys = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("BIO", "0", "DEL")
            )
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                keys.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        row.forEach { key ->
                            if (key == "BIO" && !showFingerprint) {
                                Spacer(Modifier.size(72.dp))
                            } else {
                                Surface(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        wrong = false
                                        bioMessage = null
                                        when (key) {
                                            "BIO" -> triggerBiometric()
                                            "DEL" -> {
                                                SoundEffectsManager.playTap(soundOn)
                                                if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                            }
                                            else -> if (entered.length < 4) {
                                                SoundEffectsManager.playTap(soundOn)
                                                entered += key
                                                if (entered.length == 4) {
                                                    if (onVerifyPin(entered)) {
                                                        SoundEffectsManager.playSuccess(soundOn)
                                                    } else {
                                                        SoundEffectsManager.playError(soundOn)
                                                        wrong = true
                                                        entered = ""
                                                        if (!reduced) {
                                                            scope.launch {
                                                                for (x in listOf(-18f, 18f, -12f, 12f, -6f, 0f)) {
                                                                    shakeOffset.animateTo(x, tween(45))
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .size(72.dp)
                                        .testTag("pin_key_${key.lowercase()}"),
                                    shape = CircleShape,
                                    color = if (key == "BIO") c.accentSoft else MaterialTheme.colorScheme.surface,
                                    shadowElevation = if (c.isDark || key == "DEL") 0.dp else 1.5.dp,
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            key == "BIO" -> c.accent.copy(alpha = 0.45f)
                                            c.isDark -> c.cardBorder
                                            else -> Color(0xFFEBEBE6)
                                        }
                                    )
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        when (key) {
                                            "DEL" -> Icon(
                                                Icons.AutoMirrored.Rounded.Backspace,
                                                contentDescription = "Delete",
                                                tint = titleColor.copy(alpha = 0.8f),
                                                modifier = Modifier.size(22.dp)
                                            )
                                            "BIO" -> Icon(
                                                Icons.Rounded.Fingerprint,
                                                contentDescription = "Unlock with Fingerprint",
                                                tint = c.accent,
                                                modifier = Modifier.size(30.dp)
                                            )
                                            else -> Text(
                                                key,
                                                style = MaterialTheme.typography.headlineSmall.copy(
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                fontWeight = FontWeight.Bold,
                                                color = titleColor
                                            )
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
}
