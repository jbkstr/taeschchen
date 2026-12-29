package com.jbkstr.einkaufsliste.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.LineHeightStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Verifies that all key foreground/background color pairs in the
 * "Moss & Terracotta" theme (light & dark) meet at least WCAG AA (>= 4.5:1).
 */
class ThemeContrastTest {

    private fun relativeLuminance(color: Color): Double {
        fun channel(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) +
            0.7152 * channel(color.green) +
            0.0722 * channel(color.blue)
    }

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private fun assertContrastAtLeast(label: String, fg: Color, bg: Color, minRatio: Double) {
        val actual = contrastRatio(fg, bg)
        assertTrue(
            "Contrast for $label too low: ${"%.2f".format(actual)}:1 (expected >= $minRatio:1)",
            actual >= minRatio
        )
    }

    @Test
    fun lightThemeMeetsWcagContrastStandards() {
        val c = MossClayLightColors
        assertContrastAtLeast("Light onBackground/background", c.onBackground, c.background, 10.0)
        assertContrastAtLeast("Light onSurface/surfaceContainer", c.onSurface, c.surfaceContainer, 10.0)
        assertContrastAtLeast("Light onSurfaceVariant/surfaceContainer", c.onSurfaceVariant, c.surfaceContainer, 4.5)
        assertContrastAtLeast("Light onPrimary/primary", c.onPrimary, c.primary, 4.5)
        assertContrastAtLeast("Light onPrimaryContainer/primaryContainer", c.onPrimaryContainer, c.primaryContainer, 7.0)
        assertContrastAtLeast("Light onSecondary/secondary", c.onSecondary, c.secondary, 4.5)
        assertContrastAtLeast("Light onError/error", c.onError, c.error, 4.5)
    }

    @Test
    fun darkThemeMeetsWcagContrastStandards() {
        val c = MossClayDarkColors
        assertContrastAtLeast("Dark onBackground/background", c.onBackground, c.background, 10.0)
        assertContrastAtLeast("Dark onSurface/surfaceContainer", c.onSurface, c.surfaceContainer, 10.0)
        assertContrastAtLeast("Dark onSurfaceVariant/surfaceContainer", c.onSurfaceVariant, c.surfaceContainer, 4.5)
        assertContrastAtLeast("Dark onPrimary/primary", c.onPrimary, c.primary, 4.5)
        assertContrastAtLeast("Dark onPrimaryContainer/primaryContainer", c.onPrimaryContainer, c.primaryContainer, 7.0)
        assertContrastAtLeast("Dark onSecondary/secondary", c.onSecondary, c.secondary, 4.5)
        assertContrastAtLeast("Dark onError/error", c.onError, c.error, 4.5)
    }

    @Test
    fun allTypographyStylesUseOpticalVerticalCentering() {
        val t = EinkaufslisteTypography
        val allStyles = listOf(
            "displayLarge" to t.displayLarge,
            "displayMedium" to t.displayMedium,
            "displaySmall" to t.displaySmall,
            "headlineLarge" to t.headlineLarge,
            "headlineMedium" to t.headlineMedium,
            "headlineSmall" to t.headlineSmall,
            "titleLarge" to t.titleLarge,
            "titleMedium" to t.titleMedium,
            "titleSmall" to t.titleSmall,
            "bodyLarge" to t.bodyLarge,
            "bodyMedium" to t.bodyMedium,
            "bodySmall" to t.bodySmall,
            "labelLarge" to t.labelLarge,
            "labelMedium" to t.labelMedium,
            "labelSmall" to t.labelSmall
        )

        for ((name, style) in allStyles) {
            assertEquals("$name must use Geologica", Geologica, style.fontFamily)
            assertEquals(
                "$name must enable global tnum and ss01 OpenType features",
                GeologicaFeatureSettings,
                style.fontFeatureSettings
            )
            val platformStyle = style.platformStyle
            assertNotNull("$name must define platformStyle", platformStyle)
            assertEquals(
                "$name must disable includeFontPadding",
                false,
                platformStyle?.paragraphStyle?.includeFontPadding
            )
            val lineHeightStyle = style.lineHeightStyle
            assertNotNull("$name must define lineHeightStyle", lineHeightStyle)
            assertEquals(
                "$name must use LineHeightStyle.Alignment.Center for Geologica symmetric metrics",
                LineHeightStyle.Alignment.Center,
                lineHeightStyle?.alignment
            )
            assertEquals(
                "$name must use LineHeightStyle.Trim.None for optical vertical centering",
                LineHeightStyle.Trim.None,
                lineHeightStyle?.trim
            )
            assertTrue(
                "$name lineHeight (${style.lineHeight.value}) must exceed natural Geologica height (${style.fontSize.value * 1.25f})",
                style.lineHeight.value > style.fontSize.value * 1.25f
            )
        }
    }
}
