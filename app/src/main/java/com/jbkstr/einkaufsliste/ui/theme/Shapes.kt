package com.jbkstr.einkaufsliste.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Single source of truth for corner radii and shapes in Täschchen.
 *
 * Nested-radius rule: elements nested inside a 16dp container with 4dp–5dp padding
 * use 12dp (`AppShapes.Inner`) so corners remain optically concentric.
 *
 * Production UI code outside `ui/theme/Shapes.kt` MUST reference [AppShapes]
 * (or [CircleShape]) instead of instantiating ad-hoc `RoundedCornerShape(...)` values.
 */
object AppShapes {
    /** 12dp — inner nested segments, suggestion chips & embedded controls inside 16dp containers. */
    val Inner: RoundedCornerShape = RoundedCornerShape(12.dp)

    /** 16dp — all form fields, steppers, toggles, modal action buttons, snackbars & compact tiles. */
    val Control: RoundedCornerShape = RoundedCornerShape(16.dp)

    /** 20dp — all dropdown / popup menus across lists, overview cards, saved lists & catalog. */
    val Menu: RoundedCornerShape = RoundedCornerShape(20.dp)

    /** 24dp — all cards, price summary bar, search card & Liquid Glass surfaces. */
    val Card: RoundedCornerShape = RoundedCornerShape(24.dp)

    /** 28dp — modal dialogs & floating hero actions (Liquid Glass FAB). */
    val Modal: RoundedCornerShape = RoundedCornerShape(28.dp)

    /** Top-only 28dp — all modal bottom sheets. */
    val Sheet: RoundedCornerShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

    /** Full pill / circular — checkboxes, circular badges, progress tracks. */
    val Pill: Shape = CircleShape
}

/**
 * Shared layout dimensions for controls and modal sheets so sibling elements
 * align on an identical vertical rhythm and height.
 */
object AppDimens {
    val ControlHeight = 52.dp
    val InnerControlSize = 40.dp
    val ActionButtonHeight = 48.dp
    val FieldSpacing = 12.dp
    val ControlGap = 10.dp
    val SheetHorizontalPadding = 20.dp
}

/**
 * Material 3 shape scale bound to [AppShapes] inside [EinkaufslisteTheme].
 */
val EinkaufslisteShapes = Shapes(
    extraSmall = AppShapes.Inner,
    small = AppShapes.Control,
    medium = AppShapes.Menu,
    large = AppShapes.Card,
    extraLarge = AppShapes.Modal
)
