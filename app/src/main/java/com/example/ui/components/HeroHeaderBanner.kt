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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
 * Reusable curved hero wave header inspired by the reference design,
 * strictly rendered with the app's active Theme.kt colors (never hardcoded blue).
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

    Box(modifier = Modifier.fillMaxWidth()) {
        // Curved background wave canvas matching active theme heroBanner
        Canvas(
            modifier = Modifier
                .matchParentSize()
        ) {
            val w = size.width
            val h = size.height
            drawRect(color = bgColor)

            // Decorative subtle curved wave arcs inside hero banner
            drawCircle(
                color = waveOverlay,
                radius = w * 0.42f,
                center = Offset(w * 0.88f, h * 0.14f)
            )
            drawCircle(
                color = waveOverlay,
                radius = w * 0.28f,
                center = Offset(w * 0.12f, h * 0.88f)
            )

            // Crisp bottom concave wave scoop blending seamlessly into screen background
            val scoop = Path().apply {
                moveTo(0f, h - 26.dp.toPx())
                quadraticTo(w * 0.5f, h + 18.dp.toPx(), w, h - 26.dp.toPx())
                lineTo(w, h + 2f)
                lineTo(0f, h + 2f)
                close()
            }
            drawPath(path = scoop, color = softSurface)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = extraBottomPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Brand Row: Auto Illustration + Brand Name + Right Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = fgColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, fgColor.copy(alpha = 0.16f)),
                    modifier = Modifier.size(46.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_auto_hero_1797938750239),
                        contentDescription = brandName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    val splitIdx = if (brandName.equals("AutoSaathi", ignoreCase = true)) 4 else -1
                    val titleText = if (splitIdx > 0) {
                        buildAnnotatedString {
                            withStyle(SpanStyle(color = fgColor, fontWeight = FontWeight.ExtraBold)) {
                                append(brandName.substring(0, splitIdx))
                            }
                            withStyle(
                                SpanStyle(
                                    color = if (c.heroBanner == c.accent) fgColor.copy(alpha = 0.85f) else c.accent,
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
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 21.sp,
                            letterSpacing = (-0.4).sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tagline,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = fgColor.copy(alpha = 0.82f),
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
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = badgeIcon,
                                    contentDescription = badgeContentDescription,
                                    tint = fgColor,
                                    modifier = Modifier.size(21.dp)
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

            // Optional Secondary Screen Title Row (Students / Attendance / Fees / More)
            if (!screenTitle.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (screenIcon != null) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(fgColor.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = screenIcon,
                                contentDescription = null,
                                tint = fgColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = screenTitle,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = fgColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!screenSubtitle.isNullOrBlank()) {
                            Text(
                                text = screenSubtitle,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = fgColor.copy(alpha = 0.82f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact soft pastel KPI card matching the 3-up / 4-up strips in the reference mockups.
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
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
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
            border = BorderStroke(1.dp, tint.copy(alpha = 0.16f)),
            modifier = modifier
        ) {
            content()
        }
    } else {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = background,
            border = BorderStroke(1.dp, tint.copy(alpha = 0.16f)),
            modifier = modifier
        ) {
            content()
        }
    }
}

/**
 * Centered icon-above-label pastel card for Home's 3x2 Quick Actions grid.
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
        border = BorderStroke(1.dp, tint.copy(alpha = 0.14f)),
        modifier = modifier.height(84.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(26.dp)
            )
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
