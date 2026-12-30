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
 * Liquid Glass surface with neutral base tones and a subtle specular border.
 * When tinted=true (e.g., price summary bar), adds a soft moss green tint.
 * The glass is translucent; pass opaqueBase when content scrolls behind the surface.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = AppShapes.Card,
    tinted: Boolean = false,
    elevation: Dp = 6.dp,
    opaqueBase: Color = Color.Transparent,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalSemanticColors.current.isDark
    val colors = MaterialTheme.colorScheme

    val backgroundBrush = if (tinted) {
        Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    colors.primary.copy(alpha = 0.16f),
                    colors.surfaceContainerHigh.copy(alpha = 0.90f)
                )
            } else {
                listOf(
                    colors.primary.copy(alpha = 0.11f),
                    Color.White.copy(alpha = 0.95f)
                )
            }
        )
    } else {
        Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    colors.surfaceContainerHigh.copy(alpha = 0.90f),
                    colors.surfaceContainer.copy(alpha = 0.84f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.96f),
                    colors.surfaceContainerLow.copy(alpha = 0.90f)
                )
            }
        )
    }

    val specularBorder = Brush.linearGradient(
        colors = if (isDark) {
            listOf(
                Color.White.copy(alpha = 0.18f),
                Color.White.copy(alpha = 0.05f),
                Color.White.copy(alpha = 0.10f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.98f),
                colors.outlineVariant.copy(alpha = 0.55f),
                colors.outlineVariant.copy(alpha = 0.30f)
            )
        }
    )

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.08f),
                spotColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.10f)
            )
            .clip(shape)
            .background(opaqueBase)
            .background(backgroundBrush)
            .border(width = 1.dp, brush = specularBorder, shape = shape),
        content = content
    )
}

/**
 * Liquid Glass floating action button using warm terracotta (secondary accent).
 */
@Composable
fun LiquidGlassFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val isDark = LocalSemanticColors.current.isDark
    val colors = MaterialTheme.colorScheme
    val shape = AppShapes.Modal

    val fillBrush = Brush.linearGradient(
        colors = if (isDark) {
            listOf(
                colors.secondary.copy(alpha = 0.96f),
                colors.secondary.copy(alpha = 0.84f)
            )
        } else {
            listOf(
                colors.secondary.copy(alpha = 0.97f),
                Color(0xFF9F4D35).copy(alpha = 0.93f)
            )
        }
    )

    val rimBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isDark) 0.45f else 0.62f),
            Color.White.copy(alpha = 0.12f)
        )
    )

    Row(
        modifier = modifier
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = colors.secondary.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.22f)
            )
            .clip(shape)
            .background(fillBrush)
            .border(1.1.dp, rimBrush, shape)
            .clickable(onClick = onClick)
            .padding(start = 18.dp, end = 22.dp, top = 16.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.onSecondary) {
            content()
        }
    }
}
