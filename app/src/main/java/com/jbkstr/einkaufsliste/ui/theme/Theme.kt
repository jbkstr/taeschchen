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

private val GreenLightColors = lightColorScheme(
    primary = Color(0xFF1B7A43),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC8F2D6),
    onPrimaryContainer = Color(0xFF042110),
    secondary = Color(0xFF3E664D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD5EBD9),
    onSecondaryContainer = Color(0xFF0C2214),
    tertiary = Color(0xFF28685B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFBCECE0),
    onTertiaryContainer = Color(0xFF00201A),
    background = Color(0xFFF3F8F4),
    onBackground = Color(0xFF111C15),
    surface = Color(0xFFF3F8F4),
    onSurface = Color(0xFF111C15),
    surfaceVariant = Color(0xFFE0ECE3),
    onSurfaceVariant = Color(0xFF3B4B40),
    surfaceContainerLow = Color(0xFFF9FCF9),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFE8F2EA),
    outline = Color(0xFF6B7D70),
    outlineVariant = Color(0xFFC2D4C6),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val GreenDarkColors = darkColorScheme(
    primary = Color(0xFF6EE09A),
    onPrimary = Color(0xFF00391B),
    primaryContainer = Color(0xFF10522B),
    onPrimaryContainer = Color(0xFFC8F2D6),
    secondary = Color(0xFFACD1B7),
    onSecondary = Color(0xFF173724),
    secondaryContainer = Color(0xFF2B4D38),
    onSecondaryContainer = Color(0xFFD5EBD9),
    tertiary = Color(0xFF8FD6C7),
    onTertiary = Color(0xFF00382F),
    tertiaryContainer = Color(0xFF0F4F44),
    onTertiaryContainer = Color(0xFFBCECE0),
    background = Color(0xFF0C140F),
    onBackground = Color(0xFFE3EFE6),
    surface = Color(0xFF0C140F),
    onSurface = Color(0xFFE3EFE6),
    surfaceVariant = Color(0xFF1E2B22),
    onSurfaceVariant = Color(0xFFB7C8BC),
    surfaceContainerLow = Color(0xFF121C15),
    surfaceContainer = Color(0xFF17231B),
    surfaceContainerHigh = Color(0xFF202F25),
    outline = Color(0xFF849689),
    outlineVariant = Color(0xFF334438),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

data class SemanticColors(
    val positiveAccent: Color,
    val negativePrice: Color,
    val checkedRowTint: Color,
    val checkedText: Color,
    val isDark: Boolean
)

val LocalSemanticColors = staticCompositionLocalOf {
    SemanticColors(
        positiveAccent = Color(0xFF1B7A43),
        negativePrice = Color(0xFF1B7A43),
        checkedRowTint = Color(0x14000000),
        checkedText = Color(0xFF5D6F63),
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

    val colorScheme = if (isDark) GreenDarkColors else GreenLightColors

    val semanticColors = if (isDark) {
        SemanticColors(
            positiveAccent = Color(0xFF6EE09A),
            negativePrice = Color(0xFF6EE09A),
            checkedRowTint = colorScheme.surfaceVariant.copy(alpha = 0.42f),
            checkedText = colorScheme.onSurfaceVariant.copy(alpha = 0.62f),
            isDark = true
        )
    } else {
        SemanticColors(
            positiveAccent = Color(0xFF156E3A),
            negativePrice = Color(0xFF156E3A),
            checkedRowTint = colorScheme.surfaceVariant.copy(alpha = 0.55f),
            checkedText = colorScheme.onSurfaceVariant.copy(alpha = 0.68f),
            isDark = false
        )
    }

    CompositionLocalProvider(LocalSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EinkaufslisteTypography,
            content = content
        )
    }
}
