package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.AppLanguage

val AnekLatinFamily = FontFamily(
    Font(R.font.anek_latin, FontWeight.Normal),
    Font(R.font.anek_latin, FontWeight.Medium),
    Font(R.font.anek_latin, FontWeight.SemiBold),
    Font(R.font.anek_latin, FontWeight.Bold),
    Font(R.font.anek_latin, FontWeight.ExtraBold)
)

val AnekOdiaFamily = FontFamily(
    Font(R.font.anek_odia, FontWeight.Normal),
    Font(R.font.anek_odia, FontWeight.Medium),
    Font(R.font.anek_odia, FontWeight.SemiBold),
    Font(R.font.anek_odia, FontWeight.Bold),
    Font(R.font.anek_odia, FontWeight.ExtraBold)
)

val NotoSansDevanagariFamily = FontFamily(
    Font(R.font.noto_sans_devanagari, FontWeight.Normal),
    Font(R.font.noto_sans_devanagari, FontWeight.Medium),
    Font(R.font.noto_sans_devanagari, FontWeight.SemiBold),
    Font(R.font.noto_sans_devanagari, FontWeight.Bold)
)

// Backwards-compatible aliases
val OutfitDisplayFamily = AnekLatinFamily
val PlusJakartaSansFamily = AnekLatinFamily
val NotoSansFamily = AnekLatinFamily
val NotoSansOriyaFamily = AnekOdiaFamily

fun fontFamilyFor(language: AppLanguage): FontFamily = when (language) {
    AppLanguage.ODIA -> AnekOdiaFamily
    AppLanguage.HINDI -> NotoSansDevanagariFamily
    AppLanguage.ENGLISH -> AnekLatinFamily
}

fun displayFontFamilyFor(language: AppLanguage): FontFamily = fontFamilyFor(language)

/**
 * AutoSaathi Design System Typography (Anek Latin + Anek Odia):
 * Scale anchored strictly at: 32sp amount · 20sp title · 16sp body · 13sp caption.
 * All numeric display styles enforce tabular numerals (`tnum`) for clean right-alignment.
 */
fun schoolAutoTypography(language: AppLanguage): Typography {
    val family = fontFamilyFor(language)
    val numFamily = AnekLatinFamily
    val safePlatformStyle = PlatformTextStyle(includeFontPadding = language != AppLanguage.ENGLISH)
    return Typography(
        displayLarge = TextStyle(
            fontFamily = numFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 36.sp,
            lineHeight = 42.sp,
            letterSpacing = (-0.8).sp,
            fontFeatureSettings = "tnum",
            platformStyle = safePlatformStyle
        ),
        displayMedium = TextStyle(
            fontFamily = numFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp, // Hero amount
            lineHeight = 38.sp,
            letterSpacing = (-0.6).sp,
            fontFeatureSettings = "tnum",
            platformStyle = safePlatformStyle
        ),
        displaySmall = TextStyle(
            fontFamily = numFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            lineHeight = 34.sp,
            letterSpacing = (-0.4).sp,
            fontFeatureSettings = "tnum",
            platformStyle = safePlatformStyle
        ),
        headlineLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = 30.sp,
            letterSpacing = (-0.3).sp,
            platformStyle = safePlatformStyle
        ),
        headlineMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp, // Screen title
            lineHeight = 28.sp,
            letterSpacing = (-0.2).sp,
            platformStyle = safePlatformStyle
        ),
        headlineSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp, // Title
            lineHeight = 26.sp,
            letterSpacing = (-0.15).sp,
            platformStyle = safePlatformStyle
        ),
        titleLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp, // Section title
            lineHeight = 26.sp,
            letterSpacing = (-0.1).sp,
            platformStyle = safePlatformStyle
        ),
        titleMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp, // Row title / body strong
            lineHeight = 24.sp,
            platformStyle = safePlatformStyle
        ),
        titleSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            platformStyle = safePlatformStyle
        ),
        bodyLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp, // Body
            lineHeight = 24.sp,
            platformStyle = safePlatformStyle
        ),
        bodyMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            platformStyle = safePlatformStyle
        ),
        bodySmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp, // Caption
            lineHeight = 18.sp,
            platformStyle = safePlatformStyle
        ),
        labelLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp, // Button label
            lineHeight = 20.sp,
            platformStyle = safePlatformStyle
        ),
        labelMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp, // Chip / badge caption
            lineHeight = 18.sp,
            platformStyle = safePlatformStyle
        ),
        labelSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            platformStyle = safePlatformStyle
        )
    )
}
