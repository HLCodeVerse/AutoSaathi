package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WifiOff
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.domain.AppLanguage
import com.example.domain.BiometricAuthHelper
import com.example.domain.SoundEffectsManager
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.LocalSoundEnabled
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.OverrideSystemBarIcons
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Modern AutoSaathi Login / Register experience:
 * - Animated atmospheric gradient + subtle floating route arcs & orbs Canvas
 * - Sleek rounded emblem & crisp wordmark
 * - Smooth spring-animated Sign In / Register switcher and elevated form sheet
 * - Clean minimal footer (no feature strip, no language selector)
 */
@Composable
fun AuthScreen(
    selectedLanguage: AppLanguage = AppLanguage.ODIA,
    busy: Boolean,
    errorText: String?,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String, String) -> Unit,
    onClearError: () -> Unit
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val reduced = LocalReducedMotion.current
    val focusManager = LocalFocusManager.current

    OverrideSystemBarIcons(darkStatusIcons = false, darkNavIcons = !c.isDark)

    var isRegister by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var entered by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(50L)
        entered = true
    }

    val motion = rememberInfiniteTransition(label = "authAtmo")
    val drift by motion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(8500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift"
    )
    val haloScale by motion.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo"
    )

    val submitAction = {
        focusManager.clearFocus()
        if (isRegister) onSignUp(name.trim(), email.trim(), password)
        else onSignIn(email.trim(), password)
    }

    val primary = MaterialTheme.colorScheme.primary
    val sheetBg = MaterialTheme.colorScheme.surface
    val onSheet = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0E0E0D),
                        Color(0xFF171715),
                        Color(0xFF121210)
                    )
                )
            )
    ) {
        // Subtle animated atmospheric orbs & curved route path backdrop
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            val d = if (reduced) 0.4f else drift
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        c.accent.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = androidx.compose.ui.geometry.Offset(size.width * (0.2f + 0.14f * d), size.height * 0.16f),
                    radius = size.width * 0.58f
                ),
                center = androidx.compose.ui.geometry.Offset(size.width * (0.2f + 0.14f * d), size.height * 0.16f),
                radius = size.width * 0.58f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.26f),
                        Color.Transparent
                    ),
                    center = androidx.compose.ui.geometry.Offset(size.width * (0.86f - 0.12f * d), size.height * 0.26f),
                    radius = size.width * 0.52f
                ),
                center = androidx.compose.ui.geometry.Offset(size.width * (0.86f - 0.12f * d), size.height * 0.26f),
                radius = size.width * 0.52f
            )
            val routePath = androidx.compose.ui.graphics.Path().apply {
                moveTo(-40f, size.height * 0.29f)
                cubicTo(
                    size.width * 0.30f, size.height * (0.14f + 0.04f * d),
                    size.width * 0.68f, size.height * (0.37f - 0.04f * d),
                    size.width + 40f, size.height * 0.21f
                )
            }
            drawPath(
                path = routePath,
                color = Color.White.copy(alpha = 0.09f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = 3f,
                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(16f, 14f), 0f)
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Compact Odia / Hindi / English Language Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        AppLanguage.entries.forEach { langOption ->
                            val isSel = langOption == selectedLanguage
                            Surface(
                                onClick = { onSelectLanguage(langOption) },
                                shape = RoundedCornerShape(999.dp),
                                color = if (isSel) c.action else Color.Transparent,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(36.dp)
                                    .testTag("auth_lang_${langOption.code}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = langOption.nativeName,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSel) c.onAction else Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Hero Brand Zone
            AnimatedVisibility(
                visible = entered,
                enter = fadeIn(tween(500)) + slideInVertically(tween(500)) { -it / 3 },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(104.dp)
                                .graphicsLayer {
                                    val sc = if (reduced) 1f else haloScale
                                    scaleX = sc
                                    scaleY = sc
                                }
                                .clip(RoundedCornerShape(34.dp))
                                .background(c.accent.copy(alpha = 0.16f))
                        )
                        Surface(
                            shape = CircleShape,
                            color = c.accentSoft,
                            border = BorderStroke(3.dp, c.accent),
                            shadowElevation = 14.dp,
                            modifier = Modifier.size(92.dp)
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
                    }

                    Spacer(Modifier.height(18.dp))

                    Text(
                        text = s.appName,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.8).sp
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Your smart school auto companion",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Elevated Bottom Auth Sheet
            AnimatedVisibility(
                visible = entered,
                enter = fadeIn(tween(420, delayMillis = 120)) +
                    slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    ) { it / 2 },
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = sheetBg,
                    shadowElevation = 24.dp,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .imePadding()
                            .navigationBarsPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp)
                            .padding(top = 12.dp, bottom = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .width(40.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )

                        Spacer(Modifier.height(20.dp))

                        // Heading
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AnimatedContent(
                                targetState = isRegister,
                                transitionSpec = {
                                    (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 4 }) togetherWith
                                        fadeOut(tween(140))
                                },
                                label = "authHeading"
                            ) { reg ->
                                Text(
                                    text = if (reg) "Create Driver Account" else "Welcome back",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = onSheet
                                )
                            }
                            Text(
                                text = if (isRegister) "Register with your email to get started" else "Sign in to open your daily dashboard",
                                style = MaterialTheme.typography.bodyMedium,
                                color = muted
                            )
                        }

                        Spacer(Modifier.height(20.dp))

                        // Animated Sliding Tab Switcher
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                                .padding(4.dp)
                        ) {
                            val halfWidth = maxWidth / 2
                            val pillOffset by animateDpAsState(
                                targetValue = if (isRegister) halfWidth else 0.dp,
                                animationSpec = if (reduced) tween(0) else spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                label = "authTabPill"
                            )
                            Surface(
                                shape = RoundedCornerShape(13.dp),
                                color = MaterialTheme.colorScheme.surface,
                                shadowElevation = 3.dp,
                                modifier = Modifier
                                    .offset(x = pillOffset)
                                    .width(halfWidth)
                                    .height(44.dp)
                            ) {}
                            Row(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(13.dp))
                                        .clickable {
                                            isRegister = false
                                            onClearError()
                                        }
                                        .testTag("auth_tab_signin"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = s.signIn,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (!isRegister) FontWeight.ExtraBold else FontWeight.SemiBold
                                        ),
                                        color = if (!isRegister) onSheet else muted,
                                        maxLines = 1
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(13.dp))
                                        .clickable {
                                            isRegister = true
                                            onClearError()
                                        }
                                        .testTag("auth_tab_register"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = s.createAccount,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (isRegister) FontWeight.ExtraBold else FontWeight.SemiBold
                                        ),
                                        color = if (isRegister) onSheet else muted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(18.dp))

                        val fieldColors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            focusedLabelColor = primary,
                            cursorColor = primary
                        )

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AnimatedVisibility(
                                visible = isRegister,
                                enter = expandVertically(tween(260)) + fadeIn(tween(220)),
                                exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                            ) {
                                OutlinedTextField(
                                    value = name,
                                    onValueChange = { name = it; onClearError() },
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
                                        onClick = { showPassword = !showPassword },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = "Toggle password"
                                        )
                                    }
                                },
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = { if (!busy) submitAction() }),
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

                            Surface(
                                onClick = submitAction,
                                enabled = !busy,
                                shape = RoundedCornerShape(18.dp),
                                color = c.accent,
                                shadowElevation = 6.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                                    .testTag("auth_submit_button")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    if (busy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(22.dp),
                                            strokeWidth = 2.5.dp,
                                            color = c.onAccent
                                        )
                                    } else {
                                        Text(
                                            text = if (isRegister) s.createAccount else s.signIn,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = c.onAccent
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = null,
                                            tint = c.onAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = if (isRegister) "Already have an account? Switch to Sign In" else "New driver? Create an account in seconds",
                            style = MaterialTheme.typography.labelSmall,
                            color = muted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    isRegister = !isRegister
                                    onClearError()
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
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
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()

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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.size(86.dp)) {
                Surface(
                    shape = CircleShape,
                    color = c.accentSoft,
                    border = BorderStroke(2.5.dp, c.accent),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxSize()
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
                    color = c.accent,
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.background),
                    modifier = Modifier
                        .size(28.dp)
                        .align(Alignment.BottomEnd)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (showFingerprint) Icons.Rounded.Fingerprint else Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = c.onAccent
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                s.enterPin,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = titleColor
            )
            Spacer(Modifier.height(6.dp))
            if (showFingerprint) {
                Text(
                    text = "Tap fingerprint icon or enter 4-digit PIN",
                    style = MaterialTheme.typography.labelSmall,
                    color = mutedColor,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(22.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
            ) {
                repeat(4) { idx ->
                    val filled = idx < entered.length
                    val dotScale by animateFloatAsState(
                        targetValue = if (filled && !reduced) 1.25f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "pinDot"
                    )
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer {
                                scaleX = dotScale
                                scaleY = dotScale
                            }
                            .clip(CircleShape)
                            .background(
                                when {
                                    wrong -> c.red
                                    filled -> c.accent
                                    else -> mutedColor.copy(alpha = 0.35f)
                                }
                            )
                    )
                }
            }

            if (wrong) {
                Spacer(Modifier.height(12.dp))
                Text(s.wrongPin, color = c.red, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            } else if (!bioMessage.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(bioMessage.orEmpty(), color = c.amber, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(28.dp))

            val keys = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("BIO", "0", "DEL")
            )
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                keys.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        row.forEach { key ->
                            if (key == "BIO" && !showFingerprint) {
                                Spacer(Modifier.size(72.dp))
                            } else {
                                Surface(
                                    onClick = {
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
                                    color = if (key == "BIO") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (key == "BIO") c.accent.copy(alpha = 0.55f) else c.cardBorder
                                    )
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        when (key) {
                                            "DEL" -> Icon(Icons.Rounded.Backspace, contentDescription = "Delete", tint = titleColor)
                                            "BIO" -> Icon(
                                                Icons.Rounded.Fingerprint,
                                                contentDescription = "Unlock with Fingerprint",
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(32.dp)
                                            )
                                            else -> Text(
                                                key,
                                                style = MaterialTheme.typography.headlineSmall,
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
