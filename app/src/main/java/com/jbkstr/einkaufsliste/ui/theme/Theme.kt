package com.jbkstr.einkaufsliste.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.jbkstr.einkaufsliste.data.preferences.ThemeMode

/**
 * Moss & Terracotta theme:
 * Calm neutral backgrounds (warm paper white / warm stone gray)
 * paired with two soft accents: moss green (primary) and terracotta (secondary).
 */
internal val MossClayLightColors = lightColorScheme(
    primary = Color(0xFF557845),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDDECD4),
    onPrimaryContainer = Color(0xFF13260B),
    secondary = Color(0xFFB55D43),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF8DDD4),
    onSecondaryContainer = Color(0xFF361207),
    tertiary = Color(0xFF6B705C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE7E8DF),
    onTertiaryContainer = Color(0xFF21241A),
    background = Color(0xFFF8F7F4),
    onBackground = Color(0xFF1D1C19),
    surface = Color(0xFFF8F7F4),
    onSurface = Color(0xFF1D1C19),
    surfaceVariant = Color(0xFFE7E5DF),
    onSurfaceVariant = Color(0xFF65625B),
    surfaceContainerLow = Color(0xFFFCFBF9),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFEFECE6),
    outline = Color(0xFF837F77),
    outlineVariant = Color(0xFFD5D2CA),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B)
)

internal val MossClayDarkColors = darkColorScheme(
    primary = Color(0xFF91B57D),
    onPrimary = Color(0xFF14220D),
    primaryContainer = Color(0xFF27391E),
    onPrimaryContainer = Color(0xFFD8ECCB),
    secondary = Color(0xFFDC8F77),
    onSecondary = Color(0xFF2C130B),
    secondaryContainer = Color(0xFF4B271C),
    onSecondaryContainer = Color(0xFFFBE0D7),
    tertiary = Color(0xFFB7B9A8),
    onTertiary = Color(0xFF25271D),
    tertiaryContainer = Color(0xFF3B3D32),
    onTertiaryContainer = Color(0xFFE5E6DA),
    background = Color(0xFF141413),
    onBackground = Color(0xFFEFEEEA),
    surface = Color(0xFF141413),
    onSurface = Color(0xFFEFEEEA),
    surfaceVariant = Color(0xFF2B2A27),
    onSurfaceVariant = Color(0xFFA8A59E),
    surfaceContainerLow = Color(0xFF1A1A18),
    surfaceContainer = Color(0xFF1E1E1C),
    surfaceContainerHigh = Color(0xFF272624),
    outline = Color(0xFF7D7A73),
    outlineVariant = Color(0xFF3B3A36),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC)
)

data class SemanticColors(
    val discountAccent: Color,
    val negativePrice: Color,
    val checkedRowTint: Color,
    val checkedText: Color,
    val isDark: Boolean
)

val LocalSemanticColors = staticCompositionLocalOf {
    SemanticColors(
        discountAccent = Color(0xFFB55D43),
        negativePrice = Color(0xFF557845),
        checkedRowTint = Color(0x0A000000),
        checkedText = Color(0xFF75726A),
        isDark = false
    )
}

@Composable
fun EinkaufslisteTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (isDark) MossClayDarkColors else MossClayLightColors

    val semanticColors = if (isDark) {
        SemanticColors(
            discountAccent = Color(0xFFDC8F77),
            negativePrice = Color(0xFF91B57D),
            checkedRowTint = Color.White.copy(alpha = 0.035f),
            checkedText = colorScheme.onSurfaceVariant.copy(alpha = 0.58f),
            isDark = true
        )
    } else {
        SemanticColors(
            discountAccent = Color(0xFFB55D43),
            negativePrice = Color(0xFF557845),
            checkedRowTint = Color.Black.copy(alpha = 0.035f),
            checkedText = colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            isDark = false
        )
    }

    CompositionLocalProvider(LocalSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EinkaufslisteTypography,
            shapes = EinkaufslisteShapes,
            content = content
        )
    }
}
