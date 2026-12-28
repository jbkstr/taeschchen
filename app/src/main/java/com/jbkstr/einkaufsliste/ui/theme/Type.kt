package com.jbkstr.einkaufsliste.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.jbkstr.einkaufsliste.R

/**
 * Bundled modern sans-serif typography (Plus Jakarta Sans)
 * applied consistently across all 15 Material 3 text styles (including tabs, dialogs, and buttons).
 */
val PlusJakartaSans = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold)
)

/**
 * Plus Jakarta Sans has tall ascent metrics relative to descent (`ascent = 1038`, `descent = -222`,
 * `capHeight = 745` per 1000 UPM), leaving 29.3% em above cap-height vs 22.2% below the baseline.
 * Disabling legacy Android font padding and placing most extra line-height leading below the
 * baseline (`topRatio = 0.10f`, `Trim.None`) restores optical vertical centering inside tiles,
 * pills, buttons, and rows alongside icons and circular checkboxes.
 */
private val OpticalPlatformStyle = PlatformTextStyle(includeFontPadding = false)

private val OpticalLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment(topRatio = 0.10f),
    trim = LineHeightStyle.Trim.None
)

val EinkaufslisteTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        lineHeight = 61.sp,
        letterSpacing = (-0.5).sp,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    displayMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 50.sp,
        letterSpacing = (-0.4).sp,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    displaySmall = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.3).sp,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    headlineLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.4).sp,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    headlineMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 39.sp,
        letterSpacing = (-0.4).sp,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    headlineSmall = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 23.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.2).sp,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    titleLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.2).sp,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.1).sp,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    titleSmall = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    bodySmall = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.15.sp,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.sp,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    labelMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.15.sp,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    labelSmall = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.2.sp,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    )
)
