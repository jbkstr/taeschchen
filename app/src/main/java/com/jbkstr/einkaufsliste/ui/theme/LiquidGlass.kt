package com.jbkstr.einkaufsliste.ui.theme

import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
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

/** Every action the floating button offers. All of them share one button of exactly the same size. */
enum class FabAction(val label: String, val icon: ImageVector) {
    NewList("Neue Liste", Icons.Rounded.Add),
    AddItems("Hinzufügen", Icons.Rounded.Add),
    Done("Fertig", Icons.Rounded.Check)
}

private val FabIconSize = 22.dp
private val FabVerticalPadding = 16.dp

/** Height of [LiquidGlassFab]; grows with the system font size. */
@Composable
fun liquidGlassFabHeight(): Dp {
    val lineHeight = with(LocalDensity.current) { MaterialTheme.typography.labelLarge.lineHeight.toDp() }
    return maxOf(FabIconSize, lineHeight) + FabVerticalPadding * 2
}

/**
 * Liquid Glass floating action button using warm terracotta (secondary accent).
 *
 * The labels of all actions are laid out on top of each other, so the button is always as wide as the
 * longest one and keeps its size while the visible label fades from one [action] to the next.
 */
@Composable
fun LiquidGlassFab(
    action: FabAction,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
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

    Box(
        modifier = modifier
            .height(liquidGlassFabHeight())
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = colors.secondary.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.22f)
            )
            .clip(shape)
            .background(fillBrush)
            .border(1.1.dp, rimBrush, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(start = 18.dp, end = 22.dp),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.onSecondary) {
            // Actions with the same icon share it, so it stands still while only the text next to it changes
            FabAction.entries.groupBy { it.icon }.forEach { (icon, actions) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier
                            .size(FabIconSize)
                            .softlyVisible(action in actions)
                    )
                    Box {
                        actions.forEach { entry ->
                            Text(
                                text = entry.label,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                modifier = Modifier
                                    .softlyVisible(entry == action)
                                    .then(if (entry == action) Modifier else Modifier.clearAndSetSemantics {})
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Fades in or out as slowly as the screens behind the button; both directions overlap, so it never looks empty. */
@Composable
private fun Modifier.softlyVisible(visible: Boolean): Modifier {
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (visible) {
            tween(durationMillis = 420, delayMillis = 80, easing = EaseInOut)
        } else {
            tween(durationMillis = 320, easing = EaseInOut)
        },
        label = "fabLabel"
    )
    return graphicsLayer { this.alpha = alpha }
}
