package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.domain.AppLanguage
import com.example.domain.AppThemeStyle
import com.example.domain.CardStyle
import com.example.domain.ThemeMode

data class SchoolAutoColors(
    val isDark: Boolean,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val accentBorder: Color,
    val green: Color,
    val greenBg: Color,
    val red: Color,
    val redBg: Color,
    val amber: Color,
    val amberBg: Color,
    val blue: Color,
    val blueBg: Color,
    val cardBorder: Color,
    val heroBanner: Color,
    val heroContent: Color,
    val shadowColor: Color,
    val navBarBg: Color,
    val navBarIndicator: Color,
    val navBarActiveContent: Color,
    val navBarInactiveContent: Color
)

val LocalSchoolAutoColors = staticCompositionLocalOf {
    SchoolAutoColors(
        isDark = false,
        accent = AutoYellow,
        onAccent = DeepCharcoal,
        accentSoft = AutoYellowContainerLight,
        accentBorder = AutoYellow.copy(alpha = 0.45f),
        green = PresentPaidGreen,
        greenBg = PresentPaidGreenBgLight,
        red = AbsentDueRed,
        redBg = AbsentDueRedBgLight,
        amber = WarningAmber,
        amberBg = WarningAmberBgLight,
        blue = InfoBlue,
        blueBg = InfoBlueBgLight,
        cardBorder = SoftBorderLight,
        heroBanner = AutoYellow,
        heroContent = DeepCharcoal,
        shadowColor = Color(0x1417191F),
        navBarBg = CrispCardLight,
        navBarIndicator = AutoYellow,
        navBarActiveContent = DeepCharcoal,
        navBarInactiveContent = TextSecondaryLight
    )
}

val LocalReducedMotion = staticCompositionLocalOf { false }
val LocalCardStyle = staticCompositionLocalOf { CardStyle.SOFT_ROUNDED }
val LocalSoundEnabled = staticCompositionLocalOf { true }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ODIA }

private fun buildLightScheme(style: AppThemeStyle): ColorScheme = when (style) {
    AppThemeStyle.CLASSIC_AUTO -> lightColorScheme(
        primary = AutoYellow,
        onPrimary = DeepCharcoal,
        primaryContainer = AutoYellowContainerLight,
        onPrimaryContainer = DeepCharcoal,
        secondary = DeepCharcoal,
        onSecondary = AutoYellow,
        secondaryContainer = AutoYellow,
        onSecondaryContainer = DeepCharcoal,
        tertiary = PresentPaidGreen,
        onTertiary = Color.White,
        background = WarmWhiteBg,
        onBackground = TextPrimaryLight,
        surface = CrispCardLight,
        onSurface = TextPrimaryLight,
        surfaceVariant = Color(0xFFF1EDE4),
        onSurfaceVariant = TextSecondaryLight,
        surfaceContainerLowest = CrispCardLight,
        surfaceContainerLow = CrispCardLight,
        surfaceContainer = CrispCardLight,
        surfaceContainerHigh = Color(0xFFF6F3EC),
        surfaceContainerHighest = Color(0xFFEDE8DC),
        outline = SoftBorderLight,
        outlineVariant = Color(0xFFEEE9DD),
        error = AbsentDueRed,
        onError = Color.White,
        errorContainer = AbsentDueRedBgLight,
        onErrorContainer = AbsentDueRed
    )
    AppThemeStyle.EMERALD_MINT -> lightColorScheme(
        primary = EmeraldPrimary,
        onPrimary = Color.White,
        primaryContainer = EmeraldContainerLight,
        onPrimaryContainer = Color(0xFF064E3B),
        secondary = DeepCharcoal,
        onSecondary = Color.White,
        secondaryContainer = EmeraldContainerLight,
        onSecondaryContainer = Color(0xFF064E3B),
        tertiary = InfoBlue,
        onTertiary = Color.White,
        background = Color(0xFFF5FAF7),
        onBackground = TextPrimaryLight,
        surface = CrispCardLight,
        onSurface = TextPrimaryLight,
        surfaceVariant = Color(0xFFE9F3ED),
        onSurfaceVariant = TextSecondaryLight,
        surfaceContainerLowest = CrispCardLight,
        surfaceContainerLow = CrispCardLight,
        surfaceContainer = CrispCardLight,
        surfaceContainerHigh = Color(0xFFEDF6F1),
        surfaceContainerHighest = Color(0xFFE1EFE7),
        outline = Color(0xFFD1E5DA),
        outlineVariant = Color(0xFFE0EEE6),
        error = AbsentDueRed,
        onError = Color.White,
        errorContainer = AbsentDueRedBgLight,
        onErrorContainer = AbsentDueRed
    )
    AppThemeStyle.ROYAL_INDIGO -> lightColorScheme(
        primary = IndigoPrimary,
        onPrimary = Color.White,
        primaryContainer = IndigoContainerLight,
        onPrimaryContainer = Color(0xFF1E3A8A),
        secondary = DeepCharcoal,
        onSecondary = Color.White,
        secondaryContainer = IndigoContainerLight,
        onSecondaryContainer = Color(0xFF1E3A8A),
        tertiary = PresentPaidGreen,
        onTertiary = Color.White,
        background = Color(0xFFF5F8FD),
        onBackground = TextPrimaryLight,
        surface = CrispCardLight,
        onSurface = TextPrimaryLight,
        surfaceVariant = Color(0xFFEBF0FA),
        onSurfaceVariant = TextSecondaryLight,
        surfaceContainerLowest = CrispCardLight,
        surfaceContainerLow = CrispCardLight,
        surfaceContainer = CrispCardLight,
        surfaceContainerHigh = Color(0xFFEDF2FC),
        surfaceContainerHighest = Color(0xFFE1E9F8),
        outline = Color(0xFFD5E0F5),
        outlineVariant = Color(0xFFE4EBF8),
        error = AbsentDueRed,
        onError = Color.White,
        errorContainer = AbsentDueRedBgLight,
        onErrorContainer = AbsentDueRed
    )
    AppThemeStyle.SUNSET_SAFFRON -> lightColorScheme(
        primary = SaffronPrimary,
        onPrimary = Color.White,
        primaryContainer = SaffronContainerLight,
        onPrimaryContainer = Color(0xFF7C2D12),
        secondary = DeepCharcoal,
        onSecondary = Color.White,
        secondaryContainer = SaffronContainerLight,
        onSecondaryContainer = Color(0xFF7C2D12),
        tertiary = PresentPaidGreen,
        onTertiary = Color.White,
        background = Color(0xFFFFF9F4),
        onBackground = TextPrimaryLight,
        surface = CrispCardLight,
        onSurface = TextPrimaryLight,
        surfaceVariant = Color(0xFFF9EFE5),
        onSurfaceVariant = TextSecondaryLight,
        surfaceContainerLowest = CrispCardLight,
        surfaceContainerLow = CrispCardLight,
        surfaceContainer = CrispCardLight,
        surfaceContainerHigh = Color(0xFFFDF2E7),
        surfaceContainerHighest = Color(0xFFF6E7D7),
        outline = Color(0xFFEBDDD0),
        outlineVariant = Color(0xFFF2E6DA),
        error = AbsentDueRed,
        onError = Color.White,
        errorContainer = AbsentDueRedBgLight,
        onErrorContainer = AbsentDueRed
    )
}

private fun buildDarkScheme(style: AppThemeStyle): ColorScheme = when (style) {
    AppThemeStyle.CLASSIC_AUTO -> darkColorScheme(
        primary = AutoYellow,
        onPrimary = DeepCharcoal,
        primaryContainer = AutoYellowContainerDark,
        onPrimaryContainer = AutoYellow,
        secondary = TextPrimaryDark,
        onSecondary = DeepCharcoal,
        secondaryContainer = AutoYellow,
        onSecondaryContainer = DeepCharcoal,
        tertiary = PresentPaidGreenDarkText,
        onTertiary = DeepCharcoal,
        background = CharcoalBgDark,
        onBackground = TextPrimaryDark,
        surface = CharcoalSurfaceDark,
        onSurface = TextPrimaryDark,
        surfaceVariant = CharcoalElevatedDark,
        onSurfaceVariant = TextSecondaryDark,
        surfaceContainerLowest = CharcoalBgDark,
        surfaceContainerLow = CharcoalSurfaceDark,
        surfaceContainer = CharcoalSurfaceDark,
        surfaceContainerHigh = CharcoalElevatedDark,
        surfaceContainerHighest = Color(0xFF2D323D),
        outline = SoftBorderDark,
        outlineVariant = Color(0xFF252A33),
        error = AbsentDueRedDarkText,
        onError = DeepCharcoal,
        errorContainer = AbsentDueRedBgDark,
        onErrorContainer = AbsentDueRedDarkText
    )
    AppThemeStyle.EMERALD_MINT -> darkColorScheme(
        primary = EmeraldDarkPrimary,
        onPrimary = Color(0xFF022C22),
        primaryContainer = EmeraldContainerDark,
        onPrimaryContainer = Color(0xFFA7F3D0),
        secondary = TextPrimaryDark,
        onSecondary = DeepCharcoal,
        secondaryContainer = EmeraldDarkPrimary,
        onSecondaryContainer = Color(0xFF022C22),
        tertiary = InfoBlueDarkText,
        onTertiary = DeepCharcoal,
        background = Color(0xFF0E1512),
        onBackground = TextPrimaryDark,
        surface = Color(0xFF15201B),
        onSurface = TextPrimaryDark,
        surfaceVariant = Color(0xFF1F2D27),
        onSurfaceVariant = TextSecondaryDark,
        surfaceContainerLowest = Color(0xFF0E1512),
        surfaceContainerLow = Color(0xFF15201B),
        surfaceContainer = Color(0xFF15201B),
        surfaceContainerHigh = Color(0xFF1F2D27),
        surfaceContainerHighest = Color(0xFF283931),
        outline = Color(0xFF2C4239),
        outlineVariant = Color(0xFF22332C),
        error = AbsentDueRedDarkText,
        onError = DeepCharcoal,
        errorContainer = AbsentDueRedBgDark,
        onErrorContainer = AbsentDueRedDarkText
    )
    AppThemeStyle.ROYAL_INDIGO -> darkColorScheme(
        primary = IndigoDarkPrimary,
        onPrimary = Color(0xFF0F1F47),
        primaryContainer = IndigoContainerDark,
        onPrimaryContainer = Color(0xFFDBEAFE),
        secondary = TextPrimaryDark,
        onSecondary = DeepCharcoal,
        secondaryContainer = IndigoDarkPrimary,
        onSecondaryContainer = Color(0xFF0F1F47),
        tertiary = PresentPaidGreenDarkText,
        onTertiary = DeepCharcoal,
        background = Color(0xFF0F141D),
        onBackground = TextPrimaryDark,
        surface = Color(0xFF171E2B),
        onSurface = TextPrimaryDark,
        surfaceVariant = Color(0xFF222C3E),
        onSurfaceVariant = TextSecondaryDark,
        surfaceContainerLowest = Color(0xFF0F141D),
        surfaceContainerLow = Color(0xFF171E2B),
        surfaceContainer = Color(0xFF171E2B),
        surfaceContainerHigh = Color(0xFF222C3E),
        surfaceContainerHighest = Color(0xFF2B374D),
        outline = Color(0xFF313F58),
        outlineVariant = Color(0xFF253044),
        error = AbsentDueRedDarkText,
        onError = DeepCharcoal,
        errorContainer = AbsentDueRedBgDark,
        onErrorContainer = AbsentDueRedDarkText
    )
    AppThemeStyle.SUNSET_SAFFRON -> darkColorScheme(
        primary = SaffronDarkPrimary,
        onPrimary = Color(0xFF431407),
        primaryContainer = SaffronContainerDark,
        onPrimaryContainer = Color(0xFFFFEDD5),
        secondary = TextPrimaryDark,
        onSecondary = DeepCharcoal,
        secondaryContainer = SaffronDarkPrimary,
        onSecondaryContainer = Color(0xFF431407),
        tertiary = PresentPaidGreenDarkText,
        onTertiary = DeepCharcoal,
        background = Color(0xFF16110D),
        onBackground = TextPrimaryDark,
        surface = Color(0xFF201812),
        onSurface = TextPrimaryDark,
        surfaceVariant = Color(0xFF2E231A),
        onSurfaceVariant = TextSecondaryDark,
        surfaceContainerLowest = Color(0xFF16110D),
        surfaceContainerLow = Color(0xFF201812),
        surfaceContainer = Color(0xFF201812),
        surfaceContainerHigh = Color(0xFF2E231A),
        surfaceContainerHighest = Color(0xFF392B21),
        outline = Color(0xFF47372B),
        outlineVariant = Color(0xFF35281F),
        error = AbsentDueRedDarkText,
        onError = DeepCharcoal,
        errorContainer = AbsentDueRedBgDark,
        onErrorContainer = AbsentDueRedDarkText
    )
}

private fun buildShapes(cardStyle: CardStyle): Shapes = when (cardStyle) {
    CardStyle.SOFT_ROUNDED -> Shapes(
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(28.dp)
    )
    CardStyle.CRISP_OUTLINED -> Shapes(
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(14.dp),
        large = RoundedCornerShape(18.dp),
        extraLarge = RoundedCornerShape(24.dp)
    )
    CardStyle.ELEVATED_MODERN -> Shapes(
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(28.dp)
    )
}

@Composable
fun SchoolAutoTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    themeStyle: AppThemeStyle = AppThemeStyle.CLASSIC_AUTO,
    cardStyle: CardStyle = CardStyle.SOFT_ROUNDED,
    soundEnabled: Boolean = true,
    language: AppLanguage = AppLanguage.ODIA,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val scheme = if (darkTheme) buildDarkScheme(themeStyle) else buildLightScheme(themeStyle)

    val heroBannerLight = when (themeStyle) {
        AppThemeStyle.CLASSIC_AUTO -> AutoYellow
        AppThemeStyle.EMERALD_MINT -> EmeraldPrimary
        AppThemeStyle.ROYAL_INDIGO -> IndigoPrimary
        AppThemeStyle.SUNSET_SAFFRON -> SaffronPrimary
    }
    val heroContentLight = when (themeStyle) {
        AppThemeStyle.CLASSIC_AUTO -> DeepCharcoal
        else -> Color.White
    }
    val heroBannerDark = when (themeStyle) {
        AppThemeStyle.CLASSIC_AUTO -> AutoYellow
        AppThemeStyle.EMERALD_MINT -> Color(0xFF142D23)
        AppThemeStyle.ROYAL_INDIGO -> Color(0xFF162447)
        AppThemeStyle.SUNSET_SAFFRON -> Color(0xFF2D1B10)
    }
    val heroContentDark = when (themeStyle) {
        AppThemeStyle.CLASSIC_AUTO -> DeepCharcoal // Always dark text on yellow
        AppThemeStyle.EMERALD_MINT -> EmeraldDarkPrimary
        AppThemeStyle.ROYAL_INDIGO -> IndigoDarkPrimary
        AppThemeStyle.SUNSET_SAFFRON -> SaffronDarkPrimary
    }
    val borderLight = when (cardStyle) {
        CardStyle.CRISP_OUTLINED -> Color(0xFFD6CFC0)
        else -> SoftBorderLight
    }
    val borderDark = when (cardStyle) {
        CardStyle.CRISP_OUTLINED -> Color(0xFF3E4552)
        else -> SoftBorderDark
    }

    val extendedColors = if (darkTheme) {
        SchoolAutoColors(
            isDark = true,
            accent = scheme.primary,
            onAccent = scheme.onPrimary,
            accentSoft = scheme.primaryContainer,
            accentBorder = scheme.primary.copy(alpha = 0.45f),
            green = PresentPaidGreenDarkText,
            greenBg = PresentPaidGreenBgDark,
            red = AbsentDueRedDarkText,
            redBg = AbsentDueRedBgDark,
            amber = WarningAmberDarkText,
            amberBg = WarningAmberBgDark,
            blue = InfoBlueDarkText,
            blueBg = InfoBlueBgDark,
            cardBorder = borderDark,
            heroBanner = heroBannerDark,
            heroContent = heroContentDark,
            shadowColor = Color(0x33000000),
            navBarBg = scheme.surface,
            navBarIndicator = scheme.primary,
            navBarActiveContent = scheme.onPrimary,
            navBarInactiveContent = scheme.onSurfaceVariant
        )
    } else {
        SchoolAutoColors(
            isDark = false,
            accent = scheme.primary,
            onAccent = scheme.onPrimary,
            accentSoft = scheme.primaryContainer,
            accentBorder = scheme.primary.copy(alpha = 0.40f),
            green = PresentPaidGreen,
            greenBg = PresentPaidGreenBgLight,
            red = AbsentDueRed,
            redBg = AbsentDueRedBgLight,
            amber = WarningAmber,
            amberBg = WarningAmberBgLight,
            blue = InfoBlue,
            blueBg = InfoBlueBgLight,
            cardBorder = borderLight,
            heroBanner = heroBannerLight,
            heroContent = heroContentLight,
            shadowColor = Color(0x1417191F),
            navBarBg = CrispCardLight,
            navBarIndicator = scheme.primary,
            navBarActiveContent = scheme.onPrimary,
            navBarInactiveContent = TextSecondaryLight
        )
    }

    // Keep system status bar & navigation bar icons (clock, battery, network) legible on every theme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(
        LocalSchoolAutoColors provides extendedColors,
        LocalStrings provides stringsFor(language),
        LocalReducedMotion provides reducedMotion,
        LocalCardStyle provides cardStyle,
        LocalSoundEnabled provides soundEnabled,
        LocalAppLanguage provides language
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = schoolAutoTypography(language),
            shapes = buildShapes(cardStyle),
            content = content
        )
    }
}

/**
 * Temporarily overrides status/navigation bar icon brightness for full-bleed dark-hero screens
 * (such as the native Login screen) and restores theme defaults when leaving.
 */
@Composable
fun OverrideSystemBarIcons(
    darkStatusIcons: Boolean,
    darkNavIcons: Boolean
) {
    val view = LocalView.current
    val fallbackDark = !LocalSchoolAutoColors.current.isDark
    if (!view.isInEditMode) {
        DisposableEffect(view, darkStatusIcons, darkNavIcons, fallbackDark) {
            val window = view.context.findActivity()?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            controller?.isAppearanceLightStatusBars = darkStatusIcons
            controller?.isAppearanceLightNavigationBars = darkNavIcons
            onDispose {
                controller?.isAppearanceLightStatusBars = fallbackDark
                controller?.isAppearanceLightNavigationBars = fallbackDark
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
