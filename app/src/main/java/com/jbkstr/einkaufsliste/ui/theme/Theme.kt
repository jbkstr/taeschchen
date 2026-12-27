package com.jbkstr.einkaufsliste.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.jbkstr.einkaufsliste.data.preferences.ThemeMode

private val FallbackLightColors = lightColorScheme(
    primary = Color(0xFF0E6B5C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCFF2EA),
    onPrimaryContainer = Color(0xFF00201A),
    secondary = Color(0xFF47635D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDAE9E5),
    onSecondaryContainer = Color(0xFF0A201C),
    tertiary = Color(0xFF3A5F8A),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF4F7F6),
    onBackground = Color(0xFF141B19),
    surface = Color(0xFFF4F7F6),
    onSurface = Color(0xFF141B19),
    surfaceVariant = Color(0xFFE3EAE8),
    onSurfaceVariant = Color(0xFF3E4A47),
    surfaceContainerLow = Color(0xFFFAFCFB),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFEBF1EF),
    outline = Color(0xFF6F7C79),
    outlineVariant = Color(0xFFC8D3D0),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val FallbackDarkColors = darkColorScheme(
    primary = Color(0xFF7ADAC8),
    onPrimary = Color(0xFF00382F),
    primaryContainer = Color(0xFF005145),
    onPrimaryContainer = Color(0xFFCFF2EA),
    secondary = Color(0xFFB3CCC6),
    onSecondary = Color(0xFF1E3530),
    secondaryContainer = Color(0xFF334B46),
    onSecondaryContainer = Color(0xFFDAE9E5),
    tertiary = Color(0xFFA7C8F2),
    onTertiary = Color(0xFF0B3156),
    background = Color(0xFF0E1312),
    onBackground = Color(0xFFE4ECE9),
    surface = Color(0xFF0E1312),
    onSurface = Color(0xFFE4ECE9),
    surfaceVariant = Color(0xFF222B29),
    onSurfaceVariant = Color(0xFFBFCBC8),
    surfaceContainerLow = Color(0xFF141B19),
    surfaceContainer = Color(0xFF1A2220),
    surfaceContainerHigh = Color(0xFF242E2B),
    outline = Color(0xFF8A9693),
    outlineVariant = Color(0xFF394542),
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
        positiveAccent = Color(0xFF1B8A5A),
        negativePrice = Color(0xFF1B8A5A),
        checkedRowTint = Color(0x14000000),
        checkedText = Color(0xFF6B7280),
        isDark = false
    )
}

@Composable
fun EinkaufslisteTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDark -> FallbackDarkColors
        else -> FallbackLightColors
    }

    val semanticColors = if (isDark) {
        SemanticColors(
            positiveAccent = Color(0xFF6EE7B7),
            negativePrice = Color(0xFF6EE7B7),
            checkedRowTint = colorScheme.surfaceVariant.copy(alpha = 0.35f),
            checkedText = colorScheme.onSurfaceVariant.copy(alpha = 0.62f),
            isDark = true
        )
    } else {
        SemanticColors(
            positiveAccent = Color(0xFF0F7B4E),
            negativePrice = Color(0xFF0F7B4E),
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
