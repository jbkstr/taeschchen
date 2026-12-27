package com.jbkstr.einkaufsliste.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Liquid-Glass-Oberfläche kombiniert mit Material You Farbtönen.
 * Nutzt transluzenten Farbverlauf + feine spiegelnde Lichtkante (Specular Border)
 * für hohe Lesbarkeit im Hell- und Dunkelmodus.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    tinted: Boolean = false,
    elevation: Dp = 8.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalSemanticColors.current.isDark
    val colors = MaterialTheme.colorScheme

    val backgroundBrush = if (tinted) {
        Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    colors.primaryContainer.copy(alpha = 0.78f),
                    colors.surfaceContainerHigh.copy(alpha = 0.84f)
                )
            } else {
                listOf(
                    colors.primaryContainer.copy(alpha = 0.72f),
                    colors.surfaceContainer.copy(alpha = 0.88f)
                )
            }
        )
    } else {
        Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    colors.surfaceContainerHigh.copy(alpha = 0.84f),
                    colors.surfaceContainer.copy(alpha = 0.74f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.88f),
                    colors.surfaceContainerLow.copy(alpha = 0.76f)
                )
            }
        )
    }

    val specularBorder = Brush.linearGradient(
        colors = if (isDark) {
            listOf(
                Color.White.copy(alpha = 0.24f),
                Color.White.copy(alpha = 0.06f),
                colors.primary.copy(alpha = 0.16f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.95f),
                colors.outlineVariant.copy(alpha = 0.45f),
                colors.primary.copy(alpha = 0.18f)
            )
        }
    )

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.12f),
                spotColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.16f)
            )
            .clip(shape)
            .background(backgroundBrush)
            .border(width = 1.dp, brush = specularBorder, shape = shape),
        content = content
    )
}

/**
 * Floating Action Button im Liquid-Glass + Material-You Stil.
 */
@Composable
fun LiquidGlassFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val isDark = LocalSemanticColors.current.isDark
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(28.dp)

    val fillBrush = Brush.linearGradient(
        colors = if (isDark) {
            listOf(
                colors.primary.copy(alpha = 0.92f),
                colors.primary.copy(alpha = 0.76f)
            )
        } else {
            listOf(
                colors.primary.copy(alpha = 0.95f),
                colors.primary.copy(alpha = 0.82f)
            )
        }
    )

    val rimBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isDark) 0.45f else 0.70f),
            Color.White.copy(alpha = 0.12f)
        )
    )

    Row(
        modifier = modifier
            .shadow(
                elevation = 12.dp,
                shape = shape,
                ambientColor = colors.primary.copy(alpha = 0.35f),
                spotColor = colors.primary.copy(alpha = 0.40f)
            )
            .clip(shape)
            .background(fillBrush)
            .border(1.2.dp, rimBrush, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.onPrimary) {
            content()
        }
    }
}
