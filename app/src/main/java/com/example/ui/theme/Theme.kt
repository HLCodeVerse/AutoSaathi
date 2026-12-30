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
    val navBarInactiveContent: Color,
    val action: Color = EmberOrange,
    val onAction: Color = Color.White,
    val emberBright: Color = EmberOrangeBright,
    val emberDeep: Color = EmberOrangeDeep,
    val obsidian: Color = ObsidianInk,
    val obsidianSurface: Color = ObsidianSurface,
    val warmGlow: Color = WarmTopGlowLight,
    val violet: Color = SoftViolet,
    val violetBg: Color = SoftVioletBgLight
)

val LocalSchoolAutoColors = staticCompositionLocalOf {
    SchoolAutoColors(
        isDark = false,
        accent = EmberOrange,
        onAccent = Color.White,
        accentSoft = EmberOrangeSoftLight,
        accentBorder = EmberOrange.copy(alpha = 0.22f),
        green = PresentPaidGreen,
        greenBg = PresentPaidGreenBgLight,
        red = AbsentDueRed,
        redBg = AbsentDueRedBgLight,
        amber = WarningAmber,
        amberBg = WarningAmberBgLight,
        blue = InfoBlue,
        blueBg = InfoBlueBgLight,
        cardBorder = SoftBorderLight,
        heroBanner = ObsidianInk,
        heroContent = Color.White,
        shadowColor = Color(0x0D141413),
        navBarBg = CrispCardLight,
        navBarIndicator = EmberOrange,
        navBarActiveContent = EmberOrange,
        navBarInactiveContent = TextSecondaryLight,
        action = EmberOrange,
        onAction = Color.White,
        emberBright = EmberOrangeBright,
        emberDeep = EmberOrangeDeep,
        obsidian = ObsidianInk,
        obsidianSurface = ObsidianSurface,
        warmGlow = WarmTopGlowLight,
        violet = SoftViolet,
        violetBg = SoftVioletBgLight
    )
}

val LocalReducedMotion = staticCompositionLocalOf { false }
val LocalCardStyle = staticCompositionLocalOf { CardStyle.SOFT_ROUNDED }
val LocalSoundEnabled = staticCompositionLocalOf { true }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ODIA }

private fun buildLightScheme(style: AppThemeStyle): ColorScheme = when (style) {
    AppThemeStyle.CLASSIC_AUTO -> lightColorScheme(
        primary = EmberOrange,
        onPrimary = Color.White,
        primaryContainer = EmberOrangeSoftLight,
        onPrimaryContainer = EmberOrangeDeep,
        secondary = ObsidianInk,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFEBEAE6),
        onSecondaryContainer = ObsidianInk,
        tertiary = PresentPaidGreen,
        onTertiary = Color.White,
        background = WarmWhiteBg,
        onBackground = TextPrimaryLight,
        surface = CrispCardLight,
        onSurface = TextPrimaryLight,
        surfaceVariant = Color(0xFFF0EFEA),
        onSurfaceVariant = TextSecondaryLight,
        surfaceContainerLowest = CrispCardLight,
        surfaceContainerLow = CrispCardLight,
        surfaceContainer = CrispCardLight,
        surfaceContainerHigh = Color(0xFFF2F1EC),
        surfaceContainerHighest = Color(0xFFE8E7E1),
        outline = SoftBorderLight,
        outlineVariant = DividerLight,
        error = AbsentDueRed,
        onError = Color.White,
        errorContainer = AbsentDueRedBgLight,
        onErrorContainer = AbsentDueRed
    )
    AppThemeStyle.AUTO_YELLOW -> lightColorScheme(
        primary = AutoYellowThemePrimary,
        onPrimary = ObsidianInk,
        primaryContainer = AutoYellowThemeContainerLight,
        onPrimaryContainer = AutoYellowThemeOnContainerLight,
        secondary = ObsidianInk,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFF6EED0),
        onSecondaryContainer = ObsidianInk,
        tertiary = PresentPaidGreen,
        onTertiary = Color.White,
        background = Color(0xFFFFFCF2),
        onBackground = TextPrimaryLight,
        surface = CrispCardLight,
        onSurface = TextPrimaryLight,
        surfaceVariant = Color(0xFFF7F2DF),
        onSurfaceVariant = TextSecondaryLight,
        surfaceContainerLowest = CrispCardLight,
        surfaceContainerLow = CrispCardLight,
        surfaceContainer = CrispCardLight,
        surfaceContainerHigh = Color(0xFFF9F4E2),
        surfaceContainerHighest = Color(0xFFF0E8CC),
        outline = Color(0xFFE8DFBE),
        outlineVariant = Color(0xFFF1EBD6),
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
        secondary = ObsidianInk,
        onSecondary = Color.White,
        secondaryContainer = EmeraldContainerLight,
        onSecondaryContainer = Color(0xFF064E3B),
        tertiary = InfoBlue,
        onTertiary = Color.White,
        background = Color(0xFFF5F9F7),
        onBackground = TextPrimaryLight,
        surface = CrispCardLight,
        onSurface = TextPrimaryLight,
        surfaceVariant = Color(0xFFEAF2EE),
        onSurfaceVariant = TextSecondaryLight,
        surfaceContainerLowest = CrispCardLight,
        surfaceContainerLow = CrispCardLight,
        surfaceContainer = CrispCardLight,
        surfaceContainerHigh = Color(0xFFEDF5F1),
        surfaceContainerHighest = Color(0xFFE1ECE7),
        outline = Color(0xFFD5E4DC),
        outlineVariant = Color(0xFFE4EEE9),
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
        secondary = ObsidianInk,
        onSecondary = Color.White,
        secondaryContainer = IndigoContainerLight,
        onSecondaryContainer = Color(0xFF1E3A8A),
        tertiary = PresentPaidGreen,
        onTertiary = Color.White,
        background = Color(0xFFF5F7FC),
        onBackground = TextPrimaryLight,
        surface = CrispCardLight,
        onSurface = TextPrimaryLight,
        surfaceVariant = Color(0xFFECEFF8),
        onSurfaceVariant = TextSecondaryLight,
        surfaceContainerLowest = CrispCardLight,
        surfaceContainerLow = CrispCardLight,
        surfaceContainer = CrispCardLight,
        surfaceContainerHigh = Color(0xFFEDF1FA),
        surfaceContainerHighest = Color(0xFFE1E8F6),
        outline = Color(0xFFD8E0F2),
        outlineVariant = Color(0xFFE6ECF7),
        error = AbsentDueRed,
        onError = Color.White,
        errorContainer = AbsentDueRedBgLight,
        onErrorContainer = AbsentDueRed
    )
    AppThemeStyle.SUNSET_SAFFRON -> lightColorScheme(
        primary = EmberOrange,
        onPrimary = Color.White,
        primaryContainer = EmberOrangeSoftLight,
        onPrimaryContainer = EmberOrangeDeep,
        secondary = ObsidianInk,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFEBEAE6),
        onSecondaryContainer = ObsidianInk,
        tertiary = PresentPaidGreen,
        onTertiary = Color.White,
        background = Color(0xFFFBF8F4),
        onBackground = TextPrimaryLight,
        surface = CrispCardLight,
        onSurface = TextPrimaryLight,
        surfaceVariant = Color(0xFFF6EFE7),
        onSurfaceVariant = TextSecondaryLight,
        surfaceContainerLowest = CrispCardLight,
        surfaceContainerLow = CrispCardLight,
        surfaceContainer = CrispCardLight,
        surfaceContainerHigh = Color(0xFFF9F1E8),
        surfaceContainerHighest = Color(0xFFF2E6D9),
        outline = Color(0xFFECE2D7),
        outlineVariant = Color(0xFFF3ECE4),
        error = AbsentDueRed,
        onError = Color.White,
        errorContainer = AbsentDueRedBgLight,
        onErrorContainer = AbsentDueRed
    )
}

private fun buildDarkScheme(style: AppThemeStyle): ColorScheme = when (style) {
    AppThemeStyle.CLASSIC_AUTO, AppThemeStyle.SUNSET_SAFFRON -> darkColorScheme(
        primary = EmberOrangeDarkPrimary,
        onPrimary = ObsidianInk,
        primaryContainer = EmberOrangeSoftDark,
        onPrimaryContainer = Color(0xFFFFD0B5),
        secondary = Color(0xFFF5F4F0),
        onSecondary = ObsidianInk,
        secondaryContainer = Color(0xFF282824),
        onSecondaryContainer = Color(0xFFF5F4F0),
        tertiary = PresentPaidGreenDarkText,
        onTertiary = ObsidianInk,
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
        surfaceContainerHighest = Color(0xFF2F2F2B),
        outline = SoftBorderDark,
        outlineVariant = Color(0xFF242421),
        error = AbsentDueRedDarkText,
        onError = ObsidianInk,
        errorContainer = AbsentDueRedBgDark,
        onErrorContainer = AbsentDueRedDarkText
    )
    AppThemeStyle.AUTO_YELLOW -> darkColorScheme(
        primary = AutoYellowThemeDarkPrimary,
        onPrimary = Color(0xFF171204),
        primaryContainer = AutoYellowThemeContainerDark,
        onPrimaryContainer = AutoYellowThemeOnContainerDark,
        secondary = Color(0xFFFBF7E6),
        onSecondary = ObsidianInk,
        secondaryContainer = Color(0xFF2B2514),
        onSecondaryContainer = Color(0xFFFBF7E6),
        tertiary = PresentPaidGreenDarkText,
        onTertiary = ObsidianInk,
        background = Color(0xFF110F08),
        onBackground = TextPrimaryDark,
        surface = Color(0xFF1A160C),
        onSurface = TextPrimaryDark,
        surfaceVariant = Color(0xFF252012),
        onSurfaceVariant = TextSecondaryDark,
        surfaceContainerLowest = Color(0xFF110F08),
        surfaceContainerLow = Color(0xFF1A160C),
        surfaceContainer = Color(0xFF1A160C),
        surfaceContainerHigh = Color(0xFF252012),
        surfaceContainerHighest = Color(0xFF332C18),
        outline = Color(0xFF3B331C),
        outlineVariant = Color(0xFF2A2413),
        error = AbsentDueRedDarkText,
        onError = ObsidianInk,
        errorContainer = AbsentDueRedBgDark,
        onErrorContainer = AbsentDueRedDarkText
    )
    AppThemeStyle.EMERALD_MINT -> darkColorScheme(
        primary = EmeraldDarkPrimary,
        onPrimary = Color(0xFF022C22),
        primaryContainer = EmeraldContainerDark,
        onPrimaryContainer = Color(0xFFA7F3D0),
        secondary = TextPrimaryDark,
        onSecondary = ObsidianInk,
        secondaryContainer = EmeraldDarkPrimary,
        onSecondaryContainer = Color(0xFF022C22),
        tertiary = InfoBlueDarkText,
        onTertiary = ObsidianInk,
        background = Color(0xFF0E1412),
        onBackground = TextPrimaryDark,
        surface = Color(0xFF151E1B),
        onSurface = TextPrimaryDark,
        surfaceVariant = Color(0xFF1F2B26),
        onSurfaceVariant = TextSecondaryDark,
        surfaceContainerLowest = Color(0xFF0E1412),
        surfaceContainerLow = Color(0xFF151E1B),
        surfaceContainer = Color(0xFF151E1B),
        surfaceContainerHigh = Color(0xFF1F2B26),
        surfaceContainerHighest = Color(0xFF283630),
        outline = Color(0xFF2B3E36),
        outlineVariant = Color(0xFF21302A),
        error = AbsentDueRedDarkText,
        onError = ObsidianInk,
        errorContainer = AbsentDueRedBgDark,
        onErrorContainer = AbsentDueRedDarkText
    )
    AppThemeStyle.ROYAL_INDIGO -> darkColorScheme(
        primary = IndigoDarkPrimary,
        onPrimary = Color(0xFF0F1F47),
        primaryContainer = IndigoContainerDark,
        onPrimaryContainer = Color(0xFFDBEAFE),
        secondary = TextPrimaryDark,
        onSecondary = ObsidianInk,
        secondaryContainer = IndigoDarkPrimary,
        onSecondaryContainer = Color(0xFF0F1F47),
        tertiary = PresentPaidGreenDarkText,
        onTertiary = ObsidianInk,
        background = Color(0xFF0E121A),
        onBackground = TextPrimaryDark,
        surface = Color(0xFF151B26),
        onSurface = TextPrimaryDark,
        surfaceVariant = Color(0xFF20293A),
        onSurfaceVariant = TextSecondaryDark,
        surfaceContainerLowest = Color(0xFF0E121A),
        surfaceContainerLow = Color(0xFF151B26),
        surfaceContainer = Color(0xFF151B26),
        surfaceContainerHigh = Color(0xFF20293A),
        surfaceContainerHighest = Color(0xFF29354B),
        outline = Color(0xFF2F3C54),
        outlineVariant = Color(0xFF232D40),
        error = AbsentDueRedDarkText,
        onError = ObsidianInk,
        errorContainer = AbsentDueRedBgDark,
        onErrorContainer = AbsentDueRedDarkText
    )
}

private fun buildShapes(cardStyle: CardStyle): Shapes = Shapes(
    small = RoundedCornerShape(10.dp),   // Inputs
    medium = RoundedCornerShape(18.dp),  // Cards
    large = RoundedCornerShape(28.dp),   // Bottom sheets
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SchoolAutoTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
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
        AppThemeStyle.CLASSIC_AUTO, AppThemeStyle.SUNSET_SAFFRON -> ObsidianInk
        AppThemeStyle.AUTO_YELLOW -> Color(0xFF1E1908)
        AppThemeStyle.EMERALD_MINT -> Color(0xFF0D231C)
        AppThemeStyle.ROYAL_INDIGO -> Color(0xFF0F1B33)
    }
    val heroBannerDark = when (themeStyle) {
        AppThemeStyle.CLASSIC_AUTO, AppThemeStyle.SUNSET_SAFFRON -> Color(0xFF171715)
        AppThemeStyle.AUTO_YELLOW -> Color(0xFF1B170A)
        AppThemeStyle.EMERALD_MINT -> Color(0xFF10241E)
        AppThemeStyle.ROYAL_INDIGO -> Color(0xFF131D30)
    }
    val emberPair = when (themeStyle) {
        AppThemeStyle.CLASSIC_AUTO, AppThemeStyle.SUNSET_SAFFRON -> EmberOrangeBright to EmberOrangeDeep
        AppThemeStyle.AUTO_YELLOW -> AutoYellowThemeBright to AutoYellowThemeDeep
        AppThemeStyle.EMERALD_MINT -> Color(0xFF18B884) to Color(0xFF0B5C41)
        AppThemeStyle.ROYAL_INDIGO -> Color(0xFF4F82FF) to Color(0xFF183FB3)
    }

    val borderLight = when (cardStyle) {
        CardStyle.CRISP_OUTLINED -> Color(0xFFDAD8D2)
        else -> SoftBorderLight
    }
    val borderDark = when (cardStyle) {
        CardStyle.CRISP_OUTLINED -> Color(0xFF3A3A36)
        else -> SoftBorderDark
    }

    val extendedColors = if (darkTheme) {
        SchoolAutoColors(
            isDark = true,
            accent = scheme.primary,
            onAccent = scheme.onPrimary,
            accentSoft = scheme.primaryContainer,
            accentBorder = scheme.primary.copy(alpha = 0.35f),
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
            heroContent = Color.White,
            shadowColor = Color(0x40000000),
            navBarBg = Color(0xFF141413),
            navBarIndicator = scheme.primary,
            navBarActiveContent = scheme.primary,
            navBarInactiveContent = scheme.onSurfaceVariant,
            action = scheme.primary,
            onAction = scheme.onPrimary,
            emberBright = emberPair.first,
            emberDeep = emberPair.second,
            obsidian = Color(0xFF141413),
            obsidianSurface = Color(0xFF21211E),
            warmGlow = Color(0xFF1E1713),
            violet = Color(0xFFA78BFA),
            violetBg = SoftVioletBgDark
        )
    } else {
        SchoolAutoColors(
            isDark = false,
            accent = scheme.primary,
            onAccent = scheme.onPrimary,
            accentSoft = scheme.primaryContainer,
            accentBorder = scheme.primary.copy(alpha = 0.22f),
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
            heroContent = Color.White,
            shadowColor = Color(0x0D141413),
            navBarBg = CrispCardLight,
            navBarIndicator = scheme.primary,
            navBarActiveContent = scheme.primary,
            navBarInactiveContent = TextSecondaryLight,
            action = scheme.primary,
            onAction = scheme.onPrimary,
            emberBright = emberPair.first,
            emberDeep = emberPair.second,
            obsidian = ObsidianInk,
            obsidianSurface = ObsidianSurface,
            warmGlow = WarmTopGlowLight,
            violet = SoftViolet,
            violetBg = SoftVioletBgLight
        )
    }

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
