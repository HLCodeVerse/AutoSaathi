package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.R
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.LocalStrings
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private data class WalkthroughPageData(
    val imageRes: Int,
    val title: String,
    val subtitle: String,
    val stepNumber: Int
)

/**
 * Minimal modern onboarding screen inspired by Reference Image 1:
 *  - Ultra-clean warm white canvas with subtle orange & obsidian geometric arcs
 *  - Crisp top-right Skip action
 *  - Floating photo/driver hero card with smooth GPU pager parallax
 *  - Left-aligned bold headline + muted subtitle + pill dots
 *  - Signature bold Obsidian circular Next button displaying current step / arrow
 */
@Composable
fun WalkthroughScreen(
    onFinish: () -> Unit
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val reduced = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val pages = listOf(
        WalkthroughPageData(
            imageRes = R.drawable.dvr,
            title = s.walkTitle1,
            subtitle = s.walkSub1,
            stepNumber = 1
        ),
        WalkthroughPageData(
            imageRes = R.drawable.img_walkthrough_route_1797938750582,
            title = s.walkTitle2,
            subtitle = s.walkSub2,
            stepNumber = 2
        ),
        WalkthroughPageData(
            imageRes = R.drawable.img_walkthrough_fees_1797938750620,
            title = s.walkTitle3,
            subtitle = s.walkSub3,
            stepNumber = 3
        ),
        WalkthroughPageData(
            imageRes = R.drawable.img_pro_crown_1797938749535,
            title = s.walkTitle4,
            subtitle = s.walkSub4,
            stepNumber = 4
        )
    )

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val isLastPage = pagerState.currentPage == pages.lastIndex

    val outlineArcColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        // Minimal geometric line arcs matching Reference Image 1
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = c.accent.copy(alpha = 0.25f),
                radius = size.minDimension * 0.24f,
                center = Offset(size.width * 1.06f, size.height * 0.56f),
                style = Stroke(width = 1.6.dp.toPx())
            )
            drawCircle(
                color = outlineArcColor,
                radius = size.minDimension * 0.20f,
                center = Offset(-size.width * 0.08f, size.height * 0.16f),
                style = Stroke(width = 1.4.dp.toPx())
            )
            // Signature corner obsidian decorative blob cradling bottom-right Next button
            drawCircle(
                color = c.obsidian,
                radius = 104.dp.toPx(),
                center = Offset(size.width - 28.dp.toPx(), size.height - 26.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .align(Alignment.Center)
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = c.accentSoft
                ) {
                    Text(
                        text = s.appName,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = c.accent,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
                if (!isLastPage) {
                    TextButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onFinish()
                        },
                        modifier = Modifier.testTag("walkthrough_skip_button")
                    ) {
                        Text(
                            text = s.walkSkip,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Spacer(Modifier.width(48.dp))
                }
            }

            // Swipeable Hero Pages with GPU parallax
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("walkthrough_pager")
            ) { page ->
                val item = pages[page]
                val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
                val scale = if (reduced) 1f else lerp(1f, 0.90f, pageOffset.coerceIn(0f, 1f))
                val alpha = if (reduced) 1f else lerp(1f, 0.42f, pageOffset.coerceIn(0f, 1f))
                val shiftY = if (reduced) 0f else lerp(0f, 28f, pageOffset.coerceIn(0f, 1f))

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            this.alpha = alpha
                            translationY = shiftY
                        },
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(32.dp),
                            color = c.accentSoft,
                            shadowElevation = if (c.isDark) 0.dp else 10.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                        ) {
                            Image(
                                painter = painterResource(item.imageRes),
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                alignment = if (page == 0) Alignment.TopCenter else Alignment.Center,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Spacer(Modifier.height(34.dp))

                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 28.sp,
                            lineHeight = 34.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Start
                    )

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Start
                    )
                }
            }

            // Bottom Row: Pill indicator dots left + bold circular white/obsidian Next button right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(pages.size) { idx ->
                        val selected = idx == pagerState.currentPage
                        val dotWidth by animateDpAsState(
                            targetValue = if (selected) 26.dp else 8.dp,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "walkDotW"
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (selected) c.accent else MaterialTheme.colorScheme.outline,
                            animationSpec = tween(220),
                            label = "walkDotC"
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }

                // Signature bold circular button perched inside the obsidian corner blob
                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (isLastPage) {
                            onFinish()
                        } else {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    },
                    shape = CircleShape,
                    color = if (isLastPage) c.accent else Color.White,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(72.dp)
                        .testTag(if (isLastPage) "walkthrough_start_button" else "walkthrough_next_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isLastPage) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = s.walkStart,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "${pagerState.currentPage + 1}",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = c.obsidian
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = s.walkNext,
                                    tint = c.obsidian,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
