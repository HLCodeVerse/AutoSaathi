package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.ReferralInfo
import com.example.data.remote.ReferralWalletService
import com.example.data.remote.WalletTransactionItem
import com.example.domain.MoneyAndDates
import com.example.ui.components.EditorialTopBar
import com.example.ui.components.StaggeredReveal
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalSchoolAutoColors

@Composable
fun ReferAndEarnScreen(
    referralInfo: ReferralInfo,
    walletTransactions: List<WalletTransactionItem>,
    loading: Boolean,
    walletLoading: Boolean,
    errorText: String?,
    applyBusy: Boolean,
    applyFeedback: Pair<Boolean, String>?,
    onRefresh: () -> Unit,
    onApplyCode: (String) -> Unit,
    onClearFeedback: () -> Unit,
    onOpenSubscription: () -> Unit,
    onBack: () -> Unit
) {
    val c = LocalSchoolAutoColors.current
    val reduced = LocalReducedMotion.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    var codeInput by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        onRefresh()
    }

    val copyCode: (String) -> Unit = { code ->
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("AutoSaathi Referral Code", code))
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        Toast.makeText(context, "Referral code copied!", Toast.LENGTH_SHORT).show()
    }

    val shareCode: (String) -> Unit = { code ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Join me on AutoSaathi — track school auto attendance, fees & routes easily! Use my referral code $code before subscribing."
                )
            }
            context.startActivity(Intent.createChooser(intent, "Share referral code"))
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "referHeroGlow")
    val shimmerX by infiniteTransition.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "referTicketShimmer"
    )
    val effShimmer = if (reduced) 0.5f else shimmerX

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        EditorialTopBar(
            title = "Refer & Earn",
            subtitle = "Share AutoSaathi & save with wallet balance",
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onRefresh()
                    },
                    modifier = Modifier.testTag("refer_refresh_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, c.cardBorder),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (loading) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh referral details", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!errorText.isNullOrBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = c.redBg,
                            border = BorderStroke(1.dp, c.red.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = c.red, modifier = Modifier.size(18.dp))
                                Text(
                                    text = errorText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.red,
                                    modifier = Modifier.weight(1f)
                                )
                                androidx.compose.material3.TextButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onRefresh()
                                    },
                                    enabled = !loading,
                                    modifier = Modifier.testTag("refer_error_retry_button")
                                ) {
                                    Text(
                                        text = "Retry",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = c.red
                                    )
                                }
                            }
                        }
                    }
                }

                // 1. Animated Referral Ticket Hero Card
                item {
                    StaggeredReveal(index = 0) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color(0xFF17131C),
                            border = BorderStroke(1.dp, Color(0xFFFF7A3D).copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                Color(0xFF16131E),
                                                Color(0xFF281726),
                                                Color(0xFF421C14)
                                            )
                                        )
                                    )
                            ) {
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    val w = size.width
                                    val h = size.height
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(Color(0xFFFF5E1A).copy(alpha = 0.34f), Color.Transparent),
                                            center = Offset(w * 0.85f, h * 0.15f),
                                            radius = h * 0.9f
                                        ),
                                        radius = h * 0.9f,
                                        center = Offset(w * 0.85f, h * 0.15f)
                                    )
                                    val sx = w * effShimmer
                                    drawRect(
                                        brush = Brush.linearGradient(
                                            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.10f), Color.Transparent),
                                            start = Offset(sx - w * 0.25f, 0f),
                                            end = Offset(sx + w * 0.25f, h)
                                        )
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(
                                                    Brush.linearGradient(listOf(Color(0xFFFF6E2E), Color(0xFFFFB300)))
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CardGiftcard,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Your Referral Code",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = Color.White
                                            )
                                            Text(
                                                text = "Share with fellow drivers to earn wallet cash",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White.copy(alpha = 0.72f)
                                            )
                                        }
                                    }

                                    // Code Display Box
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color.White.copy(alpha = 0.10f),
                                        border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text(
                                                    text = "INVITE CODE",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 10.sp,
                                                        letterSpacing = 1.2.sp,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = Color(0xFFFFD54F)
                                                )
                                                Text(
                                                    text = referralInfo.code.ifBlank { if (loading) "••••••••" else "--------" },
                                                    style = MaterialTheme.typography.headlineSmall.copy(
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        letterSpacing = 3.sp
                                                    ),
                                                    color = Color.White,
                                                    modifier = Modifier.testTag("refer_my_code_text")
                                                )
                                            }
                                            if (referralInfo.code.isNotBlank()) {
                                                IconButton(
                                                    onClick = { copyCode(referralInfo.code) },
                                                    modifier = Modifier.testTag("refer_copy_icon_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.ContentCopy,
                                                        contentDescription = "Copy referral code",
                                                        tint = Color(0xFFFFD54F)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Copy & Share buttons
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { copyCode(referralInfo.code) },
                                            enabled = referralInfo.code.isNotBlank(),
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("refer_copy_button")
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, null, tint = Color.White, modifier = Modifier.size(17.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Copy", color = Color.White, fontWeight = FontWeight.Bold)
                                        }
                                        Button(
                                            onClick = { shareCode(referralInfo.code) },
                                            enabled = referralInfo.code.isNotBlank(),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFFFF5E1A),
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("refer_share_button")
                                        ) {
                                            Icon(Icons.Rounded.Share, null, modifier = Modifier.size(17.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Share", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Wallet Balance + Direct Referral Count
                item {
                    StaggeredReveal(index = 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                onClick = onOpenSubscription,
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, c.cardBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(c.greenBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.AccountBalanceWallet, null, tint = c.green, modifier = Modifier.size(18.dp))
                                    }
                                    Text(
                                        text = MoneyAndDates.formatPaise(referralInfo.balancePaise),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.testTag("refer_wallet_balance_text")
                                    )
                                    Text(
                                        text = "Wallet Balance",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, c.cardBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(c.accentSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Groups, null, tint = c.accent, modifier = Modifier.size(18.dp))
                                    }
                                    Text(
                                        text = "${referralInfo.directReferrals}",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.testTag("refer_direct_count_text")
                                    )
                                    Text(
                                        text = "Direct Referrals",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. "Enter referral code" — ONLY shown when has_referrer is false
                if (!referralInfo.hasReferrer) {
                    item {
                        StaggeredReveal(index = 2) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, c.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("refer_enter_code_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Enter referral code",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "Have an 8-character code from another driver? Enter it before your first subscription payment.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    OutlinedTextField(
                                        value = codeInput,
                                        onValueChange = { raw ->
                                            codeInput = ReferralWalletService.sanitizeReferralInput(raw)
                                            if (applyFeedback != null) onClearFeedback()
                                        },
                                        label = { Text("Referral code (8 chars: 0-9, A-F)") },
                                        placeholder = { Text("e.g. A1B2C3D4") },
                                        singleLine = true,
                                        enabled = !applyBusy,
                                        supportingText = {
                                            Text("${codeInput.length}/${ReferralWalletService.REFERRAL_CODE_LENGTH} characters")
                                        },
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Characters
                                        ),
                                        textStyle = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 2.sp
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("refer_code_input")
                                    )

                                    AnimatedVisibility(
                                        visible = applyFeedback != null,
                                        enter = fadeIn(),
                                        exit = fadeOut()
                                    ) {
                                        applyFeedback?.let { (ok, msg) ->
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (ok) c.greenBg else c.redBg,
                                                border = BorderStroke(1.dp, (if (ok) c.green else c.red).copy(alpha = 0.3f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(11.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                                        contentDescription = null,
                                                        tint = if (ok) c.green else c.red,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = msg,
                                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                        color = if (ok) c.green else c.red
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = { onApplyCode(codeInput) },
                                        enabled = !applyBusy && ReferralWalletService.isValidReferralCode(codeInput),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = c.accent,
                                            contentColor = c.onAccent
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("refer_apply_button")
                                    ) {
                                        if (applyBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = c.onAccent
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("Applying...", fontWeight = FontWeight.Bold)
                                        } else {
                                            Text("Apply Referral Code", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. How it works (compact 3-step strip)
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, c.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "How it works",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MiniStepPill("1", "Share code", Modifier.weight(1f))
                                MiniStepPill("2", "Driver pays", Modifier.weight(1f))
                                MiniStepPill("3", "Get ₹ reward", Modifier.weight(1f))
                            }
                        }
                    }
                }

                // 5. Read-Only Wallet History
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Wallet History",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        if (walletLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        }
                    }
                }

                if (walletTransactions.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = "No wallet transactions yet",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "When drivers join using your code and pay for a plan, rewards appear here automatically.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(walletTransactions, key = { it.id }) { tx ->
                        val isRefund = tx.type.equals("refund", ignoreCase = true)
                        val isCredit = tx.isCredit
                        val tint = if (isCredit) c.green else c.red
                        val bg = if (isCredit) c.greenBg else c.redBg
                        val icon = when {
                            isRefund -> Icons.Rounded.Replay
                            isCredit -> Icons.Rounded.ArrowDownward
                            else -> Icons.Rounded.ArrowUpward
                        }
                        val absAmount = kotlin.math.abs(tx.amountPaise)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(bg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, contentDescription = tx.type, tint = tint, modifier = Modifier.size(18.dp))
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = tx.description,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${tx.type.replaceFirstChar { it.uppercase() }} • ${MoneyAndDates.formatTimestamp(tx.createdAtMs)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = "${if (isCredit) "+" else "-"}${MoneyAndDates.formatPaise(absAmount)}",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = tint
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun MiniStepPill(step: String, label: String, modifier: Modifier = Modifier) {
    val c = LocalSchoolAutoColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(c.accent),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = step,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
