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
 * Bundled custom Geologica sans-serif typography (Monokrom Skriftforlag, SIL OFL 1.1)
 * applied consistently across all 15 Material 3 text styles (including tabs, dialogs, and buttons).
 *
 * Static weights (400–700) are instantiated from the official variable release at
 * `SHRP = 100` (sharpened terminals), `CRSV = 0` (upright geometry), `slnt = 0`,
 * with OpenType `ss01` (cleaner single-story `a`/`ä` and `g` alternates) and `tnum`
 * (tabular figures with uniform `1296` UPM advance across `0–9` and `€`) frozen into the
 * default `cmap` and additionally enabled via [GeologicaFeatureSettings].
 */
val Geologica = FontFamily(
    Font(R.font.geologica_regular, FontWeight.Normal),
    Font(R.font.geologica_medium, FontWeight.Medium),
    Font(R.font.geologica_semibold, FontWeight.SemiBold),
    Font(R.font.geologica_bold, FontWeight.Bold)
)

/**
 * Global OpenType features enabled across all 15 Material 3 typography styles:
 * - `tnum`: Tabular figures for crisp vertical alignment of prices, quantities, and counters.
 * - `ss01`: Stylistic Set 01 alternates (`a`, `ä`, `g`).
 */
const val GeologicaFeatureSettings = "tnum, ss01"

/**
 * Geologica has symmetric vertical metrics (`UPM = 2000`, `ascent = 1950`, `descent = -550`,
 * `capHeight = 1400`), giving an identical 27.5% em above cap-height and below the baseline.
 * Disabling legacy Android font padding and centering line-height leading (`Alignment.Center`,
 * `Trim.None`) aligns text optically inside tiles, pills, buttons, and rows alongside icons
 * and circular checkboxes.
 */
private val OpticalPlatformStyle = PlatformTextStyle(includeFontPadding = false)

private val OpticalLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

val EinkaufslisteTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = Geologica,
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        lineHeight = 61.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = GeologicaFeatureSettings,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    displayMedium = TextStyle(
        fontFamily = Geologica,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 50.sp,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = GeologicaFeatureSettings,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    displaySmall = TextStyle(
        fontFamily = Geologica,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = GeologicaFeatureSettings,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    headlineLarge = TextStyle(
        fontFamily = Geologica,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = GeologicaFeatureSettings,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    headlineMedium = TextStyle(
        fontFamily = Geologica,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 39.sp,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = GeologicaFeatureSettings,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    headlineSmall = TextStyle(
        fontFamily = Geologica,
        fontWeight = FontWeight.SemiBold,
        fontSize = 23.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = GeologicaFeatureSettings,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    titleLarge = TextStyle(
        fontFamily = Geologica,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = GeologicaFeatureSettings,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    titleMedium = TextStyle(
        fontFamily = Geologica,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.1).sp,
        fontFeatureSettings = GeologicaFeatureSettings,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    titleSmall = TextStyle(
        fontFamily = Geologica,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = GeologicaFeatureSettings,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    bodyLarge = TextStyle(
        fontFamily = Geologica,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = GeologicaFeatureSettings,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    bodyMedium = TextStyle(
        fontFamily = Geologica,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
        fontFeatureSettings = GeologicaFeatureSettings,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    bodySmall = TextStyle(
        fontFamily = Geologica,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.15.sp,
        fontFeatureSettings = GeologicaFeatureSettings,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    labelLarge = TextStyle(
        fontFamily = Geologica,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = GeologicaFeatureSettings,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    labelMedium = TextStyle(
        fontFamily = Geologica,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.15.sp,
        fontFeatureSettings = GeologicaFeatureSettings,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    ),
    labelSmall = TextStyle(
        fontFamily = Geologica,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = GeologicaFeatureSettings,
        platformStyle = OpticalPlatformStyle,
        lineHeightStyle = OpticalLineHeightStyle
    )
)
