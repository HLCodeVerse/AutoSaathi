package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.domain.AppLanguage
import com.example.domain.BiometricAuthHelper
import com.example.domain.SoundEffectsManager
import com.example.ui.components.BigPrimaryButton
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.LocalSoundEnabled
import com.example.ui.theme.LocalStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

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

    var isRegister by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var entered by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(60L)
        entered = true
    }

    val infinite = rememberInfiniteTransition(label = "authAmbient")
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbitAngle"
    )
    val floatOffset by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatOffset"
    )
    val pulseGlow by infinite.animateFloat(
        initialValue = 0.20f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseGlow"
    )

    val submitAction = {
        focusManager.clearFocus()
        if (isRegister) onSignUp(name.trim(), email.trim(), password)
        else onSignIn(email.trim(), password)
    }

    val primaryColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        // Atmospheric gradient header + animated orbital rings tied to current theme primary
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = if (c.isDark) 0.24f else 0.34f),
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (c.isDark) 0.14f else 0.35f),
                            Color.Transparent
                        )
                    )
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width * 0.5f, size.height * 0.44f)
                val r1 = size.minDimension * 0.40f
                val r2 = size.minDimension * 0.56f
                val alphaFactor = if (reduced) 0.24f else pulseGlow
                drawCircle(
                    color = primaryColor.copy(alpha = alphaFactor * 0.35f),
                    radius = r1,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
                drawCircle(
                    color = primaryColor.copy(alpha = alphaFactor * 0.22f),
                    radius = r2,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                if (!reduced) {
                    val rad1 = Math.toRadians(orbitAngle.toDouble())
                    val dot1 = Offset(
                        x = center.x + (cos(rad1) * r1).toFloat(),
                        y = center.y + (sin(rad1) * r1).toFloat()
                    )
                    drawCircle(color = primaryColor.copy(alpha = 0.85f), radius = 5.dp.toPx(), center = dot1)

                    val rad2 = Math.toRadians((-orbitAngle * 0.65).toDouble())
                    val dot2 = Offset(
                        x = center.x + (cos(rad2) * r2).toFloat(),
                        y = center.y + (sin(rad2) * r2).toFloat()
                    )
                    drawCircle(color = c.green.copy(alpha = 0.72f), radius = 4.dp.toPx(), center = dot2)
                }
            }
        }

        Column(
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(10.dp))

            // Animated Hero Visual Card with overlapping brand badge
            AnimatedVisibility(
                visible = entered,
                enter = fadeIn(tween(420)) + slideInVertically(tween(420)) { -it / 4 }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            if (!reduced) translationY = floatOffset.dp.toPx() * 0.45f
                        },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 26.dp)
                            .height(176.dp),
                        shape = RoundedCornerShape(30.dp),
                        shadowElevation = 10.dp,
                        border = BorderStroke(1.5.dp, primaryColor.copy(alpha = 0.35f))
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                painter = painterResource(R.drawable.img_auto_hero_1797938750239),
                                contentDescription = s.appName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color(0xBB111318)
                                            )
                                        )
                                    )
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = c.accent
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = c.onAccent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "3-Day Free Trial",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = c.onAccent
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = c.accent,
                        shadowElevation = 8.dp,
                        border = BorderStroke(3.dp, MaterialTheme.colorScheme.background),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsCar,
                                contentDescription = s.appName,
                                tint = c.onAccent,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            AnimatedVisibility(
                visible = entered,
                enter = fadeIn(tween(460, delayMillis = 80)) + slideInVertically(tween(420, delayMillis = 80)) { 18 }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = s.appName,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = s.tagline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            // Elevated Auth Card with Animated Sliding Segmented Toggle (NO language selector!)
            AnimatedVisibility(
                visible = entered,
                enter = fadeIn(tween(480, delayMillis = 150)) + slideInVertically(tween(450, delayMillis = 150)) { 34 }
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = if (c.isDark) 2.dp else 8.dp,
                    border = BorderStroke(1.dp, c.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Sliding Pill Mode Toggle
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                                .padding(4.dp)
                        ) {
                            val halfWidth = maxWidth / 2
                            val pillOffset by animateDpAsState(
                                targetValue = if (isRegister) halfWidth else 0.dp,
                                animationSpec = if (reduced) tween(0) else spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                label = "authToggleOffset"
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = c.accent,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .offset(x = pillOffset)
                                    .width(halfWidth)
                                    .height(42.dp)
                            ) {}
                            Row(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            isRegister = false
                                            onClearError()
                                        }
                                        .testTag("auth_tab_signin"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = s.signIn,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (!isRegister) c.onAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            isRegister = true
                                            onClearError()
                                        }
                                        .testTag("auth_tab_register"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = s.createAccount,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (isRegister) c.onAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        AnimatedContent(
                            targetState = isRegister,
                            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                            label = "authSubhead"
                        ) { reg ->
                            Text(
                                text = if (reg) "Create your driver account to start your trial" else "Welcome back! Sign in to manage trips & fees",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        val fieldColors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            focusedLabelColor = MaterialTheme.colorScheme.primary,
                            cursorColor = MaterialTheme.colorScheme.primary
                        )

                        AnimatedVisibility(
                            visible = isRegister,
                            enter = expandVertically(tween(260)) + fadeIn(tween(220)),
                            exit = shrinkVertically(tween(220)) + fadeOut(tween(180))
                        ) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it; onClearError() },
                                label = { Text(s.driverName) },
                                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_name_input"),
                                shape = RoundedCornerShape(16.dp)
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_email_input"),
                            shape = RoundedCornerShape(16.dp)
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_password_input"),
                            shape = RoundedCornerShape(16.dp)
                        )

                        AnimatedVisibility(visible = !errorText.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = c.redBg,
                                border = BorderStroke(1.dp, c.red.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorText.orEmpty(),
                                    color = c.red,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        BigPrimaryButton(
                            text = if (isRegister) s.createAccount else s.signIn,
                            icon = Icons.AutoMirrored.Rounded.ArrowForward,
                            containerColor = c.accent,
                            contentColor = c.onAccent,
                            loading = busy,
                            onClick = submitAction,
                            modifier = Modifier.testTag("auth_submit_button")
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Compact Feature Trust Badges
            AnimatedVisibility(
                visible = entered,
                enter = fadeIn(tween(520, delayMillis = 250)) + slideInVertically(tween(420, delayMillis = 250)) { 20 }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AuthTrustBadge(
                        icon = Icons.Rounded.WifiOff,
                        label = "Offline First",
                        modifier = Modifier.weight(1f)
                    )
                    AuthTrustBadge(
                        icon = Icons.Rounded.CloudDone,
                        label = "Auto Sync",
                        modifier = Modifier.weight(1f)
                    )
                    AuthTrustBadge(
                        icon = Icons.Rounded.Security,
                        label = "PIN & Bio",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AuthTrustBadge(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    val c = LocalSchoolAutoColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, c.cardBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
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
            onError = { msg ->
                bioMessage = msg
            }
        )
    }

    LaunchedEffect(showFingerprint) {
        if (showFingerprint) {
            triggerBiometric()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = if (c.isDark) 0.14f else 0.22f),
                        MaterialTheme.colorScheme.background
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .safeDrawingPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (showFingerprint) Icons.Rounded.Fingerprint else Icons.Rounded.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(s.enterPin, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            if (showFingerprint) {
                Text(
                    text = "Tap fingerprint icon or enter 4-digit PIN",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(20.dp))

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
                                    filled -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.outline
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
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                keys.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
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
                                        if (key == "BIO") MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else c.cardBorder
                                    )
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        when (key) {
                                            "DEL" -> Icon(Icons.Rounded.Backspace, contentDescription = "Delete")
                                            "BIO" -> Icon(
                                                Icons.Rounded.Fingerprint,
                                                contentDescription = "Unlock with Fingerprint",
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(32.dp)
                                            )
                                            else -> Text(key, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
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
