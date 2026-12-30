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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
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


enum class AuthMethod {
    PHONE,
    EMAIL
}

enum class PhoneAuthMode {
    SIGN_IN,
    REGISTER
}

/**
 * Editorial authentication screen with Phone OTP (primary) and Email (secondary) sign-in.
 * Preserves the curved Obsidian diamond-lattice header, multi-language switcher, and
 * clean high-contrast controls aligned with the AutoSaathi palette.
 */
@Composable
fun AuthScreen(
    selectedLanguage: AppLanguage = AppLanguage.ODIA,
    busy: Boolean,
    errorText: String?,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onSignIn: (String, String) -> Unit,
    onSignUp: (name: String, email: String, password: String, phone: String, vehicleNo: String, upiId: String, languageCode: String) -> Unit,
    onClearError: () -> Unit,
    phoneAuthStep: PhoneAuthStep = PhoneAuthStep.ENTER_PHONE,
    pendingPhone: String = "",
    phoneAuthBusy: Boolean = false,
    phoneAuthError: String? = null,
    phoneAuthSuccessNotice: String? = null,
    phoneAuthNotRegistered: Boolean = false,
    phoneRegistrationTick: Int = 0,
    otpCooldownSeconds: Int = 0,
    onRequestWhatsAppOtp: (String, String) -> Unit = { _, _ -> },
    onVerifyWhatsAppOtp: (String) -> Unit = {},
    onResendWhatsAppOtp: () -> Unit = {},
    onRegisterDriver: (name: String, phone: String, vehicleNo: String, upiId: String, languageCode: String) -> Unit = { _, _, _, _, _ -> },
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

    var authMethod by remember { mutableStateOf(AuthMethod.PHONE) }
    var phoneAuthMode by remember { mutableStateOf(PhoneAuthMode.SIGN_IN) }
    var isRegister by remember { mutableStateOf(false) }

    // Phone auth state
    var phoneInput by remember { mutableStateOf("") }
    var driverNameInput by remember { mutableStateOf("") }
    var regVehicleNo by remember { mutableStateOf("") }
    var regUpiId by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }

    // Email auth state
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var entered by remember { mutableStateOf(reduced) }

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

    fun openPhoneNumberPicker() {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        activity?.let { act ->
            PhoneNumberHelper.requestPhoneNumberHint(
                activity = act,
                launcher = phoneHintLauncher,
                onError = { /* allow manual entry seamlessly */ }
            )
        }
    }

    LaunchedEffect(Unit) {
        if (!reduced) delay(40L)
        entered = true
        if (phoneInput.isBlank() && activity != null) {
            delay(300L)
            openPhoneNumberPicker()
        }
    }

    // Smoothly transition from Create Account -> Sign In with the registered number pre-filled
    LaunchedEffect(phoneRegistrationTick) {
        if (phoneRegistrationTick > 0) {
            if (pendingPhone.length == 10) {
                phoneInput = pendingPhone
            }
            otpInput = ""
            phoneAuthMode = PhoneAuthMode.SIGN_IN
        }
    }

    val submitEmailAction = {
        focusManager.clearFocus()
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (isRegister) {
            onSignUp(
                driverNameInput.trim(),
                email.trim(),
                password,
                PhoneNumberHelper.normalizeTo10Digits(phoneInput),
                regVehicleNo.trim().uppercase(),
                regUpiId.trim(),
                selectedLanguage.code
            )
        } else {
            onSignIn(email.trim(), password)
        }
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
    val ctaContent = if (c.isDark) c.onAccent else Color.White
    val arrowCircleBg = if (c.isDark) c.onAccent.copy(alpha = 0.16f) else c.accent
    val positiveGreen = c.green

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

                    // Dynamic editorial header title & subtitle
                    val headerKey = Triple(authMethod, phoneAuthStep, if (authMethod == AuthMethod.PHONE) phoneAuthMode == PhoneAuthMode.REGISTER else isRegister)
                    AnimatedContent(
                        targetState = headerKey,
                        transitionSpec = {
                            (fadeIn(tween(220)) + slideInVertically(tween(240)) { it / 3 }) togetherWith
                                fadeOut(tween(140))
                        },
                        label = "authHeaderText"
                    ) { (method, step, registering) ->
                        val (title, subtitle) = when {
                            method == AuthMethod.PHONE && step == PhoneAuthStep.VERIFY_OTP ->
                                "Verify number" to "Enter the 6-digit code sent to +91 $pendingPhone."
                            method == AuthMethod.PHONE && registering ->
                                "Create account" to "Enter your details to get started."
                            method == AuthMethod.PHONE ->
                                "Sign in" to "Enter your registered mobile number."
                            registering ->
                                "Create account" to "Set up your account in seconds."
                            else ->
                                "Welcome back" to "Sign in to manage daily rides and fees."
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.8).sp
                                ),
                                color = Color.White
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.72f)
                            )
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
                    // Sign-in method switcher: Phone vs Email
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(trackBg)
                            .padding(4.dp)
                            .testTag("auth_mode_selector")
                    ) {
                        val halfWidth = maxWidth / 2
                        val pillOffset by animateDpAsState(
                            targetValue = if (authMethod == AuthMethod.EMAIL) halfWidth else 0.dp,
                            animationSpec = if (reduced) tween(0) else spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "authMethodPill"
                        )
                        val activePillColor = if (c.isDark) c.accent else c.obsidian
                        Box(
                            modifier = Modifier
                                .offset(x = pillOffset)
                                .width(halfWidth)
                                .height(42.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(activePillColor)
                        )
                        Row(modifier = Modifier.fillMaxSize()) {
                            val isPhone = authMethod == AuthMethod.PHONE
                            val activeTabText = if (c.isDark) c.onAccent else Color.White
                            val phoneTextColor by animateColorAsState(
                                targetValue = if (isPhone) activeTabText else muted,
                                animationSpec = tween(180),
                                label = "phoneTabText"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        if (!isPhone) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            authMethod = AuthMethod.PHONE
                                            onClearPhoneError()
                                        }
                                    }
                                    .testTag("auth_mode_phone"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Phone,
                                        contentDescription = null,
                                        tint = phoneTextColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Phone",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (isPhone) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = phoneTextColor
                                    )
                                }
                            }

                            val isEmail = authMethod == AuthMethod.EMAIL
                            val emailTextColor by animateColorAsState(
                                targetValue = if (isEmail) activeTabText else muted,
                                animationSpec = tween(180),
                                label = "emailTabText"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        if (!isEmail) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            authMethod = AuthMethod.EMAIL
                                            onClearError()
                                        }
                                    }
                                    .testTag("auth_mode_email"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Email,
                                        contentDescription = null,
                                        tint = emailTextColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Email",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (isEmail) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = emailTextColor
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = c.accent,
                        unfocusedBorderColor = if (c.isDark) c.cardBorder else Color(0xFFE6E6E1),
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedLeadingIconColor = c.accent,
                        unfocusedLeadingIconColor = muted,
                        focusedLabelColor = c.accent,
                        unfocusedLabelColor = muted,
                        cursorColor = c.accent
                    )

                    // ----------------------------------------------------
                    // PHONE AUTH FLOW
                    // ----------------------------------------------------
                    if (authMethod == AuthMethod.PHONE) {
                        if (phoneAuthStep == PhoneAuthStep.ENTER_PHONE) {
                            if (phoneAuthMode == PhoneAuthMode.REGISTER) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    OutlinedTextField(
                                        value = driverNameInput,
                                        onValueChange = { driverNameInput = it; onClearPhoneError() },
                                        label = { Text("Full name *") },
                                        placeholder = { Text("Ramesh Sahu") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Person,
                                                contentDescription = null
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

                                    OutlinedTextField(
                                        value = phoneInput,
                                        onValueChange = { raw ->
                                            phoneInput = PhoneNumberHelper.normalizeTo10Digits(raw)
                                            onClearPhoneError()
                                        },
                                        label = { Text("Mobile number *") },
                                        placeholder = { Text("98765 43210") },
                                        leadingIcon = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(start = 12.dp, end = 6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Phone,
                                                    contentDescription = null,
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
                                            IconButton(onClick = { openPhoneNumberPicker() }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.SimCard,
                                                    contentDescription = "Use device number",
                                                    tint = muted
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

                                    OutlinedTextField(
                                        value = regVehicleNo,
                                        onValueChange = { regVehicleNo = it.uppercase(); onClearPhoneError() },
                                        label = { Text("Vehicle number *") },
                                        placeholder = { Text("OD-02-AB-1234") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Shield,
                                                contentDescription = null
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
                                            .testTag("auth_reg_vehicle_input")
                                    )

                                    OutlinedTextField(
                                        value = regUpiId,
                                        onValueChange = { regUpiId = it.trim(); onClearPhoneError() },
                                        label = { Text("UPI ID (optional)") },
                                        placeholder = { Text("name@upi") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                                contentDescription = null
                                            )
                                        },
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Email,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                if (
                                                    !phoneAuthBusy &&
                                                    driverNameInput.trim().length >= 2 &&
                                                    phoneInput.length == 10 &&
                                                    regVehicleNo.trim().length >= 4
                                                ) {
                                                    focusManager.clearFocus()
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onRegisterDriver(
                                                        driverNameInput.trim(),
                                                        phoneInput,
                                                        regVehicleNo.trim().uppercase(),
                                                        regUpiId.trim(),
                                                        selectedLanguage.code
                                                    )
                                                }
                                            }
                                        ),
                                        singleLine = true,
                                        colors = fieldColors,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("auth_reg_upi_input")
                                    )

                                    AnimatedVisibility(visible = !phoneAuthSuccessNotice.isNullOrBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = positiveGreen.copy(alpha = if (c.isDark) 0.14f else 0.10f),
                                            border = BorderStroke(1.dp, positiveGreen.copy(alpha = 0.30f)),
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
                                                    tint = positiveGreen,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = phoneAuthSuccessNotice.orEmpty(),
                                                    color = positiveGreen,
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            }
                                        }
                                    }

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

                                    Spacer(Modifier.height(6.dp))

                                    val canRegister = phoneInput.length == 10 &&
                                        driverNameInput.trim().length >= 2 &&
                                        regVehicleNo.trim().length >= 4 &&
                                        !phoneAuthBusy
                                    Surface(
                                        onClick = {
                                            if (canRegister) {
                                                focusManager.clearFocus()
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onRegisterDriver(
                                                    driverNameInput.trim(),
                                                    phoneInput,
                                                    regVehicleNo.trim().uppercase(),
                                                    regUpiId.trim(),
                                                    selectedLanguage.code
                                                )
                                            }
                                        },
                                        enabled = canRegister,
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (canRegister) ctaBg else muted.copy(alpha = 0.25f),
                                        shadowElevation = if (canRegister && !c.isDark) 4.dp else 0.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("auth_register_driver_button")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (phoneAuthBusy) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(20.dp),
                                                    strokeWidth = 2.4.dp,
                                                    color = ctaContent
                                                )
                                            } else {
                                                Text(
                                                    text = s.createAccount,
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
                                                        .background(if (canRegister) arrowCircleBg else Color.White.copy(alpha = 0.16f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                        contentDescription = null,
                                                        tint = ctaContent,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(6.dp))

                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterHorizontally)
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                phoneAuthMode = PhoneAuthMode.SIGN_IN
                                                onClearPhoneError()
                                            }
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Already have an account?",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = muted
                                            )
                                            Text(
                                                text = s.signIn,
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                color = c.accent
                                            )
                                        }
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    OutlinedTextField(
                                        value = phoneInput,
                                        onValueChange = { raw ->
                                            phoneInput = PhoneNumberHelper.normalizeTo10Digits(raw)
                                            onClearPhoneError()
                                        },
                                        label = { Text("Mobile number") },
                                        placeholder = { Text("98765 43210") },
                                        leadingIcon = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(start = 12.dp, end = 6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Phone,
                                                    contentDescription = null,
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
                                            IconButton(onClick = { openPhoneNumberPicker() }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.SimCard,
                                                    contentDescription = "Use device number",
                                                    tint = muted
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

                                    AnimatedVisibility(visible = !phoneAuthSuccessNotice.isNullOrBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = positiveGreen.copy(alpha = if (c.isDark) 0.14f else 0.10f),
                                            border = BorderStroke(1.dp, positiveGreen.copy(alpha = 0.30f)),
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
                                                    tint = positiveGreen,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = phoneAuthSuccessNotice.orEmpty(),
                                                    color = positiveGreen,
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            }
                                        }
                                    }

                                    AnimatedVisibility(visible = phoneAuthNotRegistered) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = c.redBg,
                                            border = BorderStroke(1.dp, c.red.copy(alpha = 0.32f)),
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
                                                        text = "Account not found",
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = c.red
                                                    )
                                                }
                                                Text(
                                                    text = phoneAuthError ?: "No account found for this number. Register to continue.",
                                                    color = c.red,
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                                Surface(
                                                    onClick = {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        phoneAuthMode = PhoneAuthMode.REGISTER
                                                        onClearPhoneError()
                                                    },
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = c.red,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(48.dp)
                                                        .testTag("auth_go_to_register_button")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxSize(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.Center
                                                    ) {
                                                        Text(
                                                            text = s.createAccount,
                                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                            color = Color.White
                                                        )
                                                        Spacer(Modifier.width(6.dp))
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

                                    Spacer(Modifier.height(6.dp))

                                    val canSend = phoneInput.length == 10 && !phoneAuthBusy
                                    Surface(
                                        onClick = { if (canSend) sendOtpAction() },
                                        enabled = canSend,
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (canSend) ctaBg else muted.copy(alpha = 0.25f),
                                        shadowElevation = if (canSend && !c.isDark) 4.dp else 0.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("auth_send_otp_button")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (phoneAuthBusy) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(20.dp),
                                                    strokeWidth = 2.4.dp,
                                                    color = ctaContent
                                                )
                                            } else {
                                                Text(
                                                    text = "Continue",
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
                                                        .background(if (canSend) arrowCircleBg else Color.White.copy(alpha = 0.16f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                        contentDescription = null,
                                                        tint = ctaContent,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(6.dp))

                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterHorizontally)
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                phoneAuthMode = PhoneAuthMode.REGISTER
                                                onClearPhoneError()
                                            }
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "New here?",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = muted
                                            )
                                            Text(
                                                text = s.createAccount,
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                color = c.accent
                                            )
                                        }
                                    }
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
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, if (c.isDark) c.cardBorder else Color(0xFFE6E6E1)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(
                                                text = "Code sent to",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = muted
                                            )
                                            Text(
                                                text = "+91 $pendingPhone",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Surface(
                                            onClick = {
                                                otpInput = ""
                                                onBackToPhone()
                                            },
                                            shape = RoundedCornerShape(999.dp),
                                            color = c.accentSoft,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("auth_change_number_button")
                                        ) {
                                            Text(
                                                text = "Edit",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = c.accent,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(2.dp))

                                Text(
                                    text = "Enter verification code",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground
                                )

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

                                AnimatedVisibility(visible = !phoneAuthSuccessNotice.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = positiveGreen.copy(alpha = if (c.isDark) 0.14f else 0.10f),
                                        border = BorderStroke(1.dp, positiveGreen.copy(alpha = 0.30f)),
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
                                                tint = positiveGreen,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = phoneAuthSuccessNotice.orEmpty(),
                                                color = positiveGreen,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                }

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
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Refresh,
                                                    contentDescription = null,
                                                    tint = c.accent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "Resend code",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = c.accent
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(4.dp))

                                val canVerify = otpInput.length == 6 && !phoneAuthBusy
                                Surface(
                                    onClick = { if (canVerify) verifyOtpAction() },
                                    enabled = canVerify,
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (canVerify) ctaBg else muted.copy(alpha = 0.25f),
                                    shadowElevation = if (canVerify && !c.isDark) 4.dp else 0.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("auth_verify_otp_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (phoneAuthBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.4.dp,
                                                color = ctaContent
                                            )
                                        } else {
                                            Text(
                                                text = "Verify",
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
                                                    .background(if (canVerify) arrowCircleBg else Color.White.copy(alpha = 0.16f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = ctaContent,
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
                                        targetValue = if (!isRegister) (if (c.isDark) c.onAccent else Color.White) else muted,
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
                                        targetValue = if (isRegister) (if (c.isDark) c.onAccent else Color.White) else muted,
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
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    OutlinedTextField(
                                        value = driverNameInput,
                                        onValueChange = { driverNameInput = it; onClearError() },
                                        label = { Text("${s.driverName} *") },
                                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                        singleLine = true,
                                        colors = fieldColors,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("auth_name_input")
                                    )

                                    OutlinedTextField(
                                        value = phoneInput,
                                        onValueChange = { raw ->
                                            phoneInput = PhoneNumberHelper.normalizeTo10Digits(raw)
                                            onClearError()
                                        },
                                        label = { Text("Mobile number *") },
                                        placeholder = { Text("98765 43210") },
                                        leadingIcon = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(start = 12.dp, end = 6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Phone,
                                                    contentDescription = null,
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
                                            IconButton(onClick = { openPhoneNumberPicker() }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.SimCard,
                                                    contentDescription = "Use device number",
                                                    tint = muted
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
                                            .testTag("auth_email_reg_phone_input")
                                    )

                                    OutlinedTextField(
                                        value = regVehicleNo,
                                        onValueChange = { regVehicleNo = it.uppercase(); onClearError() },
                                        label = { Text("Vehicle number *") },
                                        placeholder = { Text("OD-02-AB-1234") },
                                        leadingIcon = { Icon(Icons.Rounded.Shield, contentDescription = null) },
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Text,
                                            imeAction = ImeAction.Next
                                        ),
                                        singleLine = true,
                                        colors = fieldColors,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("auth_email_reg_vehicle_input")
                                    )

                                    OutlinedTextField(
                                        value = regUpiId,
                                        onValueChange = { regUpiId = it.trim(); onClearError() },
                                        label = { Text("UPI ID (optional)") },
                                        placeholder = { Text("name@upi") },
                                        leadingIcon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null) },
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Email,
                                            imeAction = ImeAction.Next
                                        ),
                                        singleLine = true,
                                        colors = fieldColors,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("auth_email_reg_upi_input")
                                    )
                                }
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
                                        }
                                    ) {
                                        Icon(
                                            if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = "Toggle password visibility",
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
                                                tint = ctaContent,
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
                                    text = if (isRegister) "Already have an account?" else "New here?",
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

            val c = LocalSchoolAutoColors.current
            val borderColor = when {
                isFocused -> c.accent
                isFilled -> if (isDark) Color.White.copy(alpha = 0.65f) else c.obsidian
                else -> if (isDark) c.cardBorder else Color(0xFFDCDCD7)
            }
            val bgColor = when {
                isFocused -> if (isDark) c.accent.copy(alpha = 0.14f) else c.accentSoft
                isFilled -> MaterialTheme.colorScheme.surface
                else -> MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.7f else 0.9f)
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
                        color = MaterialTheme.colorScheme.onSurface
                    )
                } else if (isFocused) {
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(20.dp)
                            .background(c.accent)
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
