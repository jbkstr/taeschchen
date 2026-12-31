package com.jbkstr.einkaufsliste.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

private val FabMargin = 20.dp

/**
 * The one floating button shared by all screens. It sits above the navigation host, so it stays exactly
 * where it is while the screens below it animate; only its label changes. Screens without an action
 * ([action] is null) fade it out in place.
 *
 * With [followsKeyboard] it rides on top of the on-screen keyboard. Keyboards that belong to dialogs and
 * sheets above the other screens do not move it.
 */
@Composable
fun PersistentFab(
    action: FabAction?,
    followsKeyboard: Boolean,
    onClick: (FabAction) -> Unit,
    enter: EnterTransition,
    exit: ExitTransition,
    modifier: Modifier = Modifier
) {
    // Keeps the last label while the button fades out
    var shownAction by remember { mutableStateOf(action ?: FabAction.NewList) }
    if (action != null) shownAction = action

    // The action changes right under the finger, so the second half of a double tap must not trigger the next one
    var acceptsTaps by remember(action) { mutableStateOf(false) }
    val doubleTapTimeout = LocalViewConfiguration.current.doubleTapTimeoutMillis
    LaunchedEffect(action) {
        delay(doubleTapTimeout)
        acceptsTaps = true
    }

    // Once the screen is left, the button accompanies the closing keyboard down instead of jumping
    var ridesKeyboard by remember { mutableStateOf(followsKeyboard) }
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(followsKeyboard) {
        if (followsKeyboard) {
            ridesKeyboard = true
        } else if (ridesKeyboard) {
            keyboardController?.hide()
            snapshotFlow { ime.getBottom(density) }.first { it == 0 }
            ridesKeyboard = false
        }
    }

    // Rests one extra navigation bar height above the bottom, clear of the system gesture area
    val restingInsets = WindowInsets.navigationBars
        .add(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))

    AnimatedVisibility(
        visible = action != null,
        modifier = modifier.windowInsetsPadding(if (ridesKeyboard) restingInsets.union(ime) else restingInsets),
        enter = enter,
        exit = exit
    ) {
        LiquidGlassFab(
            action = shownAction,
            onClick = { if (acceptsTaps) onClick(shownAction) },
            enabled = action != null,
            // Inside the fading layer, which would otherwise cut off the shadow
            modifier = Modifier
                .padding(FabMargin)
                .testTag("fab")
        )
    }
}

/** Reserves the space of [PersistentFab] in a `Scaffold`, so that snackbars appear above the button. */
@Composable
fun PersistentFabSpace() {
    Spacer(
        modifier = Modifier
            .navigationBarsPadding()
            .padding(bottom = 4.dp)
            .size(liquidGlassFabHeight())
    )
}
