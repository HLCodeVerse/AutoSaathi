package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalSchoolAutoColors

/**
 * Clean, airy editorial top bar for secondary and tab screens (Students, Attendance, Fees, More, Schools, etc.).
 * Keeps every screen distinctive and spacious instead of repeating a heavy hero banner everywhere.
 */
@Composable
fun EditorialTopBar(
    title: String,
    subtitle: String? = null,
    countBadge: String? = null,
    onBack: (() -> Unit)? = null,
    showBrandDot: Boolean = false,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    val c = LocalSchoolAutoColors.current
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val topBg = if (c.isDark) {
        Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background))
    } else {
        Brush.verticalGradient(listOf(c.warmGlow.copy(alpha = 0.72f), MaterialTheme.colorScheme.background))
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(topBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(
                    start = if (onBack != null) 8.dp else 18.dp,
                    end = 14.dp,
                    top = 10.dp,
                    bottom = 12.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (onBack != null) {
                Surface(
                    onClick = {
                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        onBack()
                    },
                    shape = CircleShape,
                    color = c.obsidian,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showBrandDot) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(c.accent)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!countBadge.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = c.accent
                        ) {
                            Text(
                                text = countBadge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailing != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    content = trailing
                )
            }
        }
        HorizontalDivider(
            thickness = 0.8.dp,
            color = c.cardBorder.copy(alpha = 0.55f)
        )
    }
}

/**
 * Compact signature section header with optional right action link.
 */
@Composable
fun StudioSectionHeader(
    title: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    icon: ImageVector? = null,
    iconTint: Color = LocalSchoolAutoColors.current.accent,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(iconTint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        if (actionText != null && onAction != null) {
            Surface(
                onClick = onAction,
                shape = RoundedCornerShape(999.dp),
                color = Color.Transparent
            ) {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/**
 * Signature curved hero header used on Home (and optionally compactly on sub-headers).
 * Enhanced with layered gradient depth, subtle route-dash motif, and crisp typography.
 */
@Composable
fun CurvedHeroWaveHeader(
    brandName: String = "AutoSaathi",
    tagline: String = "Safe Ride • Happy Kids",
    screenTitle: String? = null,
    screenSubtitle: String? = null,
    screenIcon: ImageVector? = null,
    extraBottomPadding: Dp = 26.dp,
    badgeCount: Int = 0,
    onBadgeClick: (() -> Unit)? = null,
    badgeIcon: ImageVector? = null,
    badgeContentDescription: String = "Notifications",
    trailingActions: (@Composable RowScope.() -> Unit)? = null
) {
    val c = LocalSchoolAutoColors.current
    val bgColor = c.heroBanner
    val fgColor = c.heroContent
    val waveOverlay = fgColor.copy(alpha = if (c.isDark) 0.08f else 0.07f)
    val softSurface = MaterialTheme.colorScheme.background

    // For non-Home screens that still call CurvedHeroWaveHeader with a screenTitle,
    // render a sleek compact tinted banner so screens feel distinct and breathe!
    if (!screenTitle.isNullOrBlank()) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(bgColor, bgColor.copy(alpha = 0.92f))
                    )
                )
                drawCircle(
                    color = waveOverlay,
                    radius = w * 0.30f,
                    center = Offset(w * 0.95f, h * 0.10f)
                )
                // Crisp subtle dashed road accent along top right
                drawLine(
                    color = fgColor.copy(alpha = 0.10f),
                    start = Offset(w * 0.55f, h * 0.80f),
                    end = Offset(w * 0.95f, h * 0.80f),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f), 0f)
                )
                val scoop = Path().apply {
                    moveTo(0f, h - 18.dp.toPx())
                    quadraticTo(w * 0.5f, h + 10.dp.toPx(), w, h - 18.dp.toPx())
                    lineTo(w, h + 2f)
                    lineTo(0f, h + 2f)
                    close()
                }
                drawPath(path = scoop, color = softSurface)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = extraBottomPadding.coerceAtMost(24.dp)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (screenIcon != null) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(fgColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = screenIcon,
                            contentDescription = null,
                            tint = fgColor,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = screenTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.4).sp
                        ),
                        color = fgColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!screenSubtitle.isNullOrBlank()) {
                        Text(
                            text = screenSubtitle,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = fgColor.copy(alpha = 0.80f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (onBadgeClick != null && badgeIcon != null) {
                    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Surface(
                            onClick = onBadgeClick,
                            shape = CircleShape,
                            color = fgColor.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, fgColor.copy(alpha = 0.18f)),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = badgeIcon,
                                    contentDescription = badgeContentDescription,
                                    tint = fgColor,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        if (badgeCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-2).dp, y = 2.dp)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(c.red),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                if (trailingActions != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        content = trailingActions
                    )
                }
            }
        }
        return
    }

    // Full Home Brand Hero Wave Banner
    Box(modifier = Modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(bgColor, bgColor.copy(alpha = 0.94f))
                )
            )
            // Soft geometric atmosphere orbs
            drawCircle(
                color = waveOverlay,
                radius = w * 0.44f,
                center = Offset(w * 0.90f, h * 0.10f)
            )
            drawCircle(
                color = waveOverlay,
                radius = w * 0.28f,
                center = Offset(w * 0.08f, h * 0.85f)
            )
            // Subtle curved road dash motif across mid-right
            drawLine(
                color = fgColor.copy(alpha = 0.10f),
                start = Offset(w * 0.08f, h * 0.72f),
                end = Offset(w * 0.92f, h * 0.72f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f)
            )
            // Crisp bottom concave wave scoop
            val scoop = Path().apply {
                moveTo(0f, h - 24.dp.toPx())
                quadraticTo(w * 0.5f, h + 16.dp.toPx(), w, h - 24.dp.toPx())
                lineTo(w, h + 2f)
                lineTo(0f, h + 2f)
                close()
            }
            drawPath(path = scoop, color = softSurface)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = extraBottomPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(15.dp),
                    color = fgColor.copy(alpha = 0.10f),
                    border = BorderStroke(1.5.dp, fgColor.copy(alpha = 0.18f)),
                    modifier = Modifier.size(46.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_auto_hero_1797938750239),
                        contentDescription = brandName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    val splitIdx = if (brandName.equals("AutoSaathi", ignoreCase = true)) 4 else -1
                    val titleText = if (splitIdx > 0) {
                        buildAnnotatedString {
                            withStyle(SpanStyle(color = fgColor, fontWeight = FontWeight.ExtraBold)) {
                                append(brandName.substring(0, splitIdx))
                            }
                            withStyle(
                                SpanStyle(
                                    color = if (c.heroBanner == c.accent) fgColor.copy(alpha = 0.80f) else c.accent,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            ) {
                                append(brandName.substring(splitIdx))
                            }
                        }
                    } else {
                        buildAnnotatedString {
                            withStyle(SpanStyle(color = fgColor, fontWeight = FontWeight.ExtraBold)) {
                                append(brandName)
                            }
                        }
                    }
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 22.sp,
                            letterSpacing = (-0.5).sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tagline,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = fgColor.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (onBadgeClick != null && badgeIcon != null) {
                    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Surface(
                            onClick = onBadgeClick,
                            shape = CircleShape,
                            color = fgColor.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, fgColor.copy(alpha = 0.18f)),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = badgeIcon,
                                    contentDescription = badgeContentDescription,
                                    tint = fgColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        if (badgeCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-2).dp, y = 2.dp)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(c.red),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (trailingActions != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        content = trailingActions
                    )
                }
            }
        }
    }
}

/**
 * Refined pastel KPI tile with crisp tabular numerals and subtle tinted border.
 */
@Composable
fun PastelKpiCard(
    value: String,
    label: String,
    icon: ImageVector,
    tint: Color,
    background: Color,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(18.dp),
            color = background,
            border = BorderStroke(1.dp, tint.copy(alpha = 0.18f)),
            modifier = modifier
        ) {
            content()
        }
    } else {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = background,
            border = BorderStroke(1.dp, tint.copy(alpha = 0.18f)),
            modifier = modifier
        ) {
            content()
        }
    }
}

/**
 * Crisp icon-in-badge tile for Quick Actions grids.
 */
@Composable
fun QuickActionPastelTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    background: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = background,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.16f)),
        modifier = modifier.height(82.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(tint.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Compact pill button placed inside CurvedHeroWaveHeader trailing slot (min 48dp touch target).
 */
@Composable
fun HeroPillButton(
    text: String,
    onClick: () -> Unit,
    icon: ImageVector? = null
) {
    val c = LocalSchoolAutoColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = c.heroContent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, c.heroContent.copy(alpha = 0.18f)),
        modifier = Modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = c.heroContent, modifier = Modifier.size(16.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = c.heroContent,
                maxLines = 1
            )
        }
    }
}
