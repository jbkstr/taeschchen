package com.jbkstr.einkaufsliste.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/**
 * Unified rounded dropdown menu used across all screens (list options, card options, catalog options).
 * Replaces Material 3's boxy 4dp default with [AppShapes.Menu] (20dp) and theme-matched elevation.
 */
@Composable
fun TaeschchenDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 4.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = LocalSemanticColors.current.isDark
    val colors = MaterialTheme.colorScheme
    val containerColor = if (isDark) colors.surfaceContainerHigh else colors.surfaceContainer

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        offset = offset,
        shape = AppShapes.Menu,
        containerColor = containerColor,
        tonalElevation = 0.dp,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.7f)),
        content = content
    )
}

/**
 * Unified modal bottom sheet with [AppShapes.Sheet] (top 28dp corners) and consistent surface styling.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaeschchenModalBottomSheet(
    onDismissRequest: () -> Unit,
    sheetState: SheetState,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        modifier = modifier,
        shape = AppShapes.Sheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = MaterialTheme.colorScheme.outlineVariant
            )
        },
        content = content
    )
}

/**
 * External field label placed cleanly above tonal inputs so side-by-side controls share
 * the exact same vertical baseline without floating-label misalignment.
 */
@Composable
fun TaeschchenFieldLabel(
    text: String,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false
) {
    val labelColor by animateColorAsState(
        targetValue = if (emphasized) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "fieldLabelColor"
    )
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = labelColor,
        modifier = modifier.padding(start = 4.dp, bottom = 5.dp)
    )
}

/**
 * Soft tonal text input (`AppShapes.Control`, 52dp height) with smooth focus highlight
 * and optional integrated leading/trailing slots.
 */
@Composable
fun TaeschchenTonalTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    tabularNumbers: Boolean = false,
    textAlign: TextAlign = TextAlign.Start,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    focusRequester: FocusRequester? = null,
    leadingSlot: (@Composable () -> Unit)? = null,
    trailingSlot: (@Composable () -> Unit)? = null
) {
    val internalRequester = remember { FocusRequester() }
    val activeRequester = focusRequester ?: internalRequester
    var isFocused by remember { mutableStateOf(false) }

    Column(modifier = modifier) {
        TaeschchenFieldLabel(text = label, emphasized = isFocused)
        TonalFieldContainer(
            isFocused = isFocused,
            hasLeadingSlot = leadingSlot != null,
            hasTrailingSlot = trailingSlot != null,
            onContainerClick = { runCatching { activeRequester.requestFocus() } },
            leadingSlot = leadingSlot,
            trailingSlot = trailingSlot
        ) {
            val baseStyle = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = if (tabularNumbers) FontWeight.Medium else FontWeight.Normal,
                textAlign = textAlign,
                fontFeatureSettings = GeologicaFeatureSettings
            )

            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = baseStyle,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(activeRequester)
                    .onFocusChanged { isFocused = it.isFocused },
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = when (textAlign) {
                            TextAlign.Center -> Alignment.Center
                            TextAlign.End -> Alignment.CenterEnd
                            else -> Alignment.CenterStart
                        }
                    ) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(
                                text = placeholder,
                                style = baseStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                maxLines = 1
                            )
                        }
                        innerTextField()
                    }
                }
            )
        }
    }
}

/**
 * [TextFieldValue] overload of [TaeschchenTonalTextField] for inputs that manage selection
 * ranges (e.g., auto-selecting an existing price on sheet open).
 */
@Composable
fun TaeschchenTonalTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    tabularNumbers: Boolean = false,
    textAlign: TextAlign = TextAlign.Start,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    focusRequester: FocusRequester? = null,
    leadingSlot: (@Composable () -> Unit)? = null,
    trailingSlot: (@Composable () -> Unit)? = null
) {
    val internalRequester = remember { FocusRequester() }
    val activeRequester = focusRequester ?: internalRequester
    var isFocused by remember { mutableStateOf(false) }

    Column(modifier = modifier) {
        TaeschchenFieldLabel(text = label, emphasized = isFocused)
        TonalFieldContainer(
            isFocused = isFocused,
            hasLeadingSlot = leadingSlot != null,
            hasTrailingSlot = trailingSlot != null,
            onContainerClick = { runCatching { activeRequester.requestFocus() } },
            leadingSlot = leadingSlot,
            trailingSlot = trailingSlot
        ) {
            val baseStyle = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = if (tabularNumbers) FontWeight.Medium else FontWeight.Normal,
                textAlign = textAlign,
                fontFeatureSettings = GeologicaFeatureSettings
            )

            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = baseStyle,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(activeRequester)
                    .onFocusChanged { isFocused = it.isFocused },
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = when (textAlign) {
                            TextAlign.Center -> Alignment.Center
                            TextAlign.End -> Alignment.CenterEnd
                            else -> Alignment.CenterStart
                        }
                    ) {
                        if (value.text.isEmpty() && placeholder != null) {
                            Text(
                                text = placeholder,
                                style = baseStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                maxLines = 1
                            )
                        }
                        innerTextField()
                    }
                }
            )
        }
    }
}

@Composable
private fun TonalFieldContainer(
    isFocused: Boolean,
    hasLeadingSlot: Boolean,
    hasTrailingSlot: Boolean,
    onContainerClick: () -> Unit,
    leadingSlot: (@Composable () -> Unit)?,
    trailingSlot: (@Composable () -> Unit)?,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) {
            colors.primary
        } else {
            colors.outlineVariant.copy(alpha = 0.45f)
        },
        label = "tonalFieldBorder"
    )
    val borderWidth = if (isFocused) 1.6.dp else 0.8.dp
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(AppDimens.ControlHeight)
            .clip(AppShapes.Control)
            .background(colors.surfaceContainerHigh)
            .border(width = borderWidth, color = borderColor, shape = AppShapes.Control)
            .padding(
                start = if (hasLeadingSlot) 6.dp else 14.dp,
                end = if (hasTrailingSlot) 6.dp else 14.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (leadingSlot != null) {
            leadingSlot()
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onContainerClick
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            content()
        }
        if (trailingSlot != null) {
            trailingSlot()
        }
    }
}

/**
 * Integrated sign toggle pill (`+/−` or `−`) placed inside the leading slot of a price input.
 * Uses [AppShapes.Inner] (12dp) for optical concentricity inside the 16dp tonal field.
 */
@Composable
fun TaeschchenSignTogglePill(
    isNegative: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val bgColor by animateColorAsState(
        targetValue = if (isNegative) colors.primary else colors.surfaceContainer,
        label = "signPillBg"
    )
    val fgColor by animateColorAsState(
        targetValue = if (isNegative) colors.onPrimary else colors.primary,
        label = "signPillFg"
    )

    Box(
        modifier = modifier
            .height(AppDimens.InnerControlSize)
            .widthIn(min = 48.dp)
            .clip(AppShapes.Inner)
            .background(bgColor)
            .clickable(role = Role.Button, onClick = onToggle)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (isNegative) "−" else "+/−",
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = GeologicaFeatureSettings
            ),
            color = fgColor,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

/**
 * Integrated quantity stepper capsule (`− | value | +`) with inward-positioned stepper buttons
 * inside the full-width tonal tile, seamlessly switching to a full-width weight input with
 * trailing `kg` unit badge when [isByWeight] is true.
 */
@Composable
fun TaeschchenQuantityStepperField(
    value: String,
    onValueChange: (String) -> Unit,
    isByWeight: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isByWeight) {
        TaeschchenTonalTextField(
            value = value,
            onValueChange = onValueChange,
            label = "Gewicht (kg)",
            placeholder = "z. B. 0,45",
            tabularNumbers = true,
            textAlign = TextAlign.Start,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            trailingSlot = { TaeschchenFieldUnitSuffix(text = "kg") },
            modifier = modifier
        )
        return
    }

    val colors = MaterialTheme.colorScheme
    val focusRequester = remember { FocusRequester() }
    var isFocused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) {
            colors.primary
        } else {
            colors.outlineVariant.copy(alpha = 0.45f)
        },
        label = "stepperFieldBorder"
    )
    val borderWidth = if (isFocused) 1.6.dp else 0.8.dp
    val focusTile = { runCatching { focusRequester.requestFocus() }; Unit }
    val leftInteraction = remember { MutableInteractionSource() }
    val centerInteraction = remember { MutableInteractionSource() }
    val rightInteraction = remember { MutableInteractionSource() }

    val baseStyle = MaterialTheme.typography.bodyLarge.copy(
        color = colors.onSurface,
        fontWeight = FontWeight.Medium,
        textAlign = TextAlign.Center,
        fontFeatureSettings = GeologicaFeatureSettings
    )

    Column(modifier = modifier) {
        TaeschchenFieldLabel(text = "Menge", emphasized = isFocused)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(AppDimens.ControlHeight)
                .clip(AppShapes.Control)
                .background(colors.surfaceContainerHigh)
                .border(width = borderWidth, color = borderColor, shape = AppShapes.Control),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = leftInteraction,
                        indication = null,
                        onClick = focusTile
                    )
            )

            TaeschchenInnerStepperButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "Weniger",
                onClick = onDecrement
            )

            Box(
                modifier = Modifier
                    .width(104.dp)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = centerInteraction,
                        indication = null,
                        onClick = focusTile
                    )
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = baseStyle,
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { isFocused = it.isFocused },
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            if (value.isEmpty()) {
                                Text(
                                    text = "1",
                                    style = baseStyle,
                                    color = colors.onSurfaceVariant.copy(alpha = 0.55f),
                                    maxLines = 1
                                )
                            }
                            innerTextField()
                        }
                    }
                )
            }

            TaeschchenInnerStepperButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Mehr",
                onClick = onIncrement
            )

            Spacer(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = rightInteraction,
                        indication = null,
                        onClick = focusTile
                    )
            )
        }
    }
}

@Composable
private fun TaeschchenInnerStepperButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(AppDimens.InnerControlSize)
            .clip(AppShapes.Inner)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Subtle trailing unit suffix (`€`, `€/kg`, `%`, `kg`) inside [TaeschchenTonalTextField].
 */
@Composable
fun TaeschchenFieldUnitSuffix(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        modifier = modifier.padding(end = 8.dp)
    )
}

/**
 * Unified segmented unit toggle (`Menge` / `kg`) matching [TaeschchenTonalTextField] height
 * and concentric [AppShapes.Control] / [AppShapes.Inner] radii.
 */
@Composable
fun TaeschchenUnitModeToggle(
    isByWeight: Boolean,
    onSelect: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = "Einheit"
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier) {
        if (label != null) {
            TaeschchenFieldLabel(text = label)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(AppDimens.ControlHeight)
                .clip(AppShapes.Control)
                .background(colors.surfaceContainerHigh)
                .border(0.8.dp, colors.outlineVariant.copy(alpha = 0.45f), AppShapes.Control)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UnitModeSegmentItem(
                label = "Menge",
                selected = !isByWeight,
                onClick = { onSelect(false) },
                modifier = Modifier.weight(1f)
            )
            UnitModeSegmentItem(
                label = "kg",
                selected = isByWeight,
                onClick = { onSelect(true) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun UnitModeSegmentItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        label = "unitToggleBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "unitToggleText"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(AppShapes.Inner)
            .background(bgColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

/**
 * Calm tonal summary row used inside bottom sheets (flat, high-contrast, no foreign drop shadow).
 */
@Composable
fun TaeschchenSummaryCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(AppShapes.Control)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = GeologicaFeatureSettings
            ),
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

/**
 * Primary modal/sheet action button aligned to [AppShapes.Control] (16dp) and [AppDimens.ActionButtonHeight].
 */
@Composable
fun TaeschchenPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = AppShapes.Control,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
        modifier = modifier.height(AppDimens.ActionButtonHeight)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1
        )
    }
}

/**
 * Secondary tonal modal/sheet action button aligned to [AppShapes.Control] (16dp) and [AppDimens.ActionButtonHeight].
 */
@Composable
fun TaeschchenSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = AppShapes.Control,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f),
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            focusedElevation = 0.dp,
            hoveredElevation = 0.dp
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
        modifier = modifier.height(AppDimens.ActionButtonHeight)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1
        )
    }
}
