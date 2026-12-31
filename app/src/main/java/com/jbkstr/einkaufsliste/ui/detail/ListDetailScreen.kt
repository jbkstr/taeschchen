package com.jbkstr.einkaufsliste.ui.detail

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.MoneyOff
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RemoveDone
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxDefaults
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jbkstr.einkaufsliste.data.local.PriceCalculator
import com.jbkstr.einkaufsliste.data.local.PriceSummary
import com.jbkstr.einkaufsliste.data.local.ShoppingItemEntity
import com.jbkstr.einkaufsliste.data.repository.ShoppingRepository
import com.jbkstr.einkaufsliste.ui.theme.AppDimens
import com.jbkstr.einkaufsliste.ui.theme.AppShapes
import com.jbkstr.einkaufsliste.ui.theme.GeologicaFeatureSettings
import com.jbkstr.einkaufsliste.ui.theme.LiquidGlassSurface
import com.jbkstr.einkaufsliste.ui.theme.LocalSemanticColors
import com.jbkstr.einkaufsliste.ui.theme.PersistentFabSpace
import com.jbkstr.einkaufsliste.ui.theme.TaeschchenDropdownMenu
import com.jbkstr.einkaufsliste.ui.theme.TaeschchenFieldUnitSuffix
import com.jbkstr.einkaufsliste.ui.theme.TaeschchenModalBottomSheet
import com.jbkstr.einkaufsliste.ui.theme.TaeschchenPrimaryButton
import com.jbkstr.einkaufsliste.ui.theme.TaeschchenQuantityStepperField
import com.jbkstr.einkaufsliste.ui.theme.TaeschchenSecondaryButton
import com.jbkstr.einkaufsliste.ui.theme.TaeschchenSignTogglePill
import com.jbkstr.einkaufsliste.ui.theme.TaeschchenSummaryCard
import com.jbkstr.einkaufsliste.ui.theme.TaeschchenTonalTextField
import com.jbkstr.einkaufsliste.ui.theme.TaeschchenUnitModeToggle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListDetailScreen(
    listId: Long,
    repository: ShoppingRepository,
    onBack: () -> Unit
) {
    val list by repository.observeListById(listId).collectAsStateWithLifecycle(initialValue = null)
    val items by repository.observeItemsForList(listId).collectAsStateWithLifecycle(initialValue = emptyList())
    val summary = remember(items) { PriceCalculator.calculateSummary(items) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()

    val uncheckedFromDb = remember(items) { items.filter { !it.isChecked } }
    val checkedItems = remember(items) { items.filter { it.isChecked } }

    // Temporary local ID order while dragging unchecked items (or briefly until Room emits the persisted order).
    // Deriving displayedUnchecked synchronously from uncheckedFromDb guarantees that an item can never
    // appear in both the unchecked and checked LazyColumn sections within the same composition frame.
    var localUncheckedOrder by remember { mutableStateOf<List<Long>?>(null) }
    var draggedItemId by remember { mutableStateOf<Long?>(null) }
    var draggedOffsetY by remember { mutableFloatStateOf(0f) }
    val itemHeights = remember { mutableStateMapOf<Long, Int>() }

    LaunchedEffect(uncheckedFromDb) {
        if (draggedItemId == null) {
            localUncheckedOrder = null
        }
    }

    val displayedUnchecked = remember(uncheckedFromDb, localUncheckedOrder) {
        val order = localUncheckedOrder
        if (order == null) {
            uncheckedFromDb
        } else {
            val byId = uncheckedFromDb.associateBy { it.id }
            val ordered = order.mapNotNull { byId[it] }
            val orderedIds = ordered.mapTo(HashSet()) { it.id }
            ordered + uncheckedFromDb.filter { it.id !in orderedIds }
        }
    }

    val currentDisplayedUnchecked by rememberUpdatedState(displayedUnchecked)
    val currentUncheckedFromDb by rememberUpdatedState(uncheckedFromDb)

    var editingItem by remember { mutableStateOf<ShoppingItemEntity?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showConfirmDeleteAllItems by remember { mutableStateOf(false) }
    var showConfirmClearPrices by remember { mutableStateOf(false) }
    var showSaveListDialog by remember { mutableStateOf(false) }

    val hasAnyPrices = remember(items) { items.any { it.unitPrice != null } }

    fun showInfoSnackbar(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    fun showUndoSnackbar(message: String, onUndo: suspend () -> Unit) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "Rückgängig",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                onUndo()
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = AppShapes.Control,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    actionColor = MaterialTheme.colorScheme.primary
                )
            }
        },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    // The list scrolls behind this header: keep touches from reaching rows hidden there
                    .pointerInput(Unit) {}
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Zurück",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = list?.name ?: "Einkaufsliste",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Listen-Optionen",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        TaeschchenDropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Alle Artikel markieren") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.DoneAll, contentDescription = null)
                                },
                                enabled = uncheckedFromDb.isNotEmpty(),
                                onClick = {
                                    menuExpanded = false
                                    scope.launch {
                                        val changed = repository.setAllItemsChecked(listId, true)
                                        if (changed.isNotEmpty()) {
                                            showUndoSnackbar("Alle Artikel markiert") {
                                                repository.restoreItemsCheckedState(listId, changed)
                                            }
                                        }
                                    }
                                }
                            )

                            DropdownMenuItem(
                                text = { Text("Alle Haken entfernen") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.RemoveDone, contentDescription = null)
                                },
                                enabled = checkedItems.isNotEmpty(),
                                onClick = {
                                    menuExpanded = false
                                    scope.launch {
                                        val changed = repository.setAllItemsChecked(listId, false)
                                        if (changed.isNotEmpty()) {
                                            showUndoSnackbar("Alle Haken entfernt") {
                                                repository.restoreItemsCheckedState(listId, changed)
                                            }
                                        }
                                    }
                                }
                            )

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            )

                            DropdownMenuItem(
                                text = { Text("Liste speichern") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                                },
                                enabled = items.isNotEmpty(),
                                onClick = {
                                    menuExpanded = false
                                    showSaveListDialog = true
                                }
                            )

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            )

                            DropdownMenuItem(
                                text = { Text("Alle Preise löschen") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.MoneyOff, contentDescription = null)
                                },
                                enabled = hasAnyPrices,
                                onClick = {
                                    menuExpanded = false
                                    showConfirmClearPrices = true
                                }
                            )

                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Alle Artikel löschen",
                                        color = if (items.isNotEmpty()) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                        }
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = if (items.isNotEmpty()) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                        }
                                    )
                                },
                                enabled = items.isNotEmpty(),
                                onClick = {
                                    menuExpanded = false
                                    showConfirmDeleteAllItems = true
                                }
                            )
                        }
                    }
                }

                // Permanently visible price summary bar, floating above the scrolling list
                PriceSummaryBar(
                    summary = summary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("price_summary_card")
                )
            }
        },
        floatingActionButton = { PersistentFabSpace() }
    ) { innerPadding ->
        if (items.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Diese Liste ist noch leer",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Tippe auf „+ Hinzufügen“, um Artikel anzulegen oder aus deinen häufigen Artikeln zu wählen.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            KeepScrollPositionOnCheck(
                listState = listState,
                rows = remember(displayedUnchecked, checkedItems) { displayedUnchecked + checkedItems }
            )
            val layoutDirection = LocalLayoutDirection.current
            val headerHeight = innerPadding.calculateTopPadding()
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = innerPadding.calculateStartPadding(layoutDirection),
                        end = innerPadding.calculateEndPadding(layoutDirection),
                        bottom = innerPadding.calculateBottomPadding()
                    )
                    .fadeBehindHeader(
                        listState = listState,
                        headerHeight = headerHeight,
                        color = MaterialTheme.colorScheme.background
                    ),
                contentPadding = PaddingValues(
                    top = headerHeight + 8.dp,
                    bottom = 112.dp
                )
            ) {
                // Unchecked items — reorderable via long-press drag & drop
                items(displayedUnchecked, key = { it.id }) { item ->
                    val isDragging = draggedItemId == item.id
                    val isAnyDragging = draggedItemId != null

                    Box(
                        modifier = Modifier
                            .then(if (isDragging) Modifier else Modifier.animateItem())
                            .zIndex(if (isDragging) 10f else 0f)
                            .onSizeChanged { itemHeights[item.id] = it.height }
                            .graphicsLayer {
                                if (isDragging) {
                                    translationY = draggedOffsetY
                                    scaleX = 1.02f
                                    scaleY = 1.02f
                                    shadowElevation = 18f
                                }
                            }
                            .pointerInput(item.id) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        localUncheckedOrder = currentDisplayedUnchecked.map { it.id }
                                        draggedItemId = item.id
                                        draggedOffsetY = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        draggedOffsetY += dragAmount.y

                                        val currentList = currentDisplayedUnchecked
                                        val currentIdx = currentList.indexOfFirst { it.id == item.id }
                                        if (currentIdx == -1) return@detectDragGesturesAfterLongPress

                                        // Swap downward
                                        if (draggedOffsetY > 0f && currentIdx < currentList.lastIndex) {
                                            val nextItem = currentList[currentIdx + 1]
                                            val nextHeight = (itemHeights[nextItem.id] ?: 140).toFloat()
                                            if (draggedOffsetY > nextHeight * 0.5f) {
                                                val mutableIds = currentList.map { it.id }.toMutableList()
                                                mutableIds[currentIdx] = nextItem.id
                                                mutableIds[currentIdx + 1] = currentList[currentIdx].id
                                                localUncheckedOrder = mutableIds
                                                draggedOffsetY -= nextHeight
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }

                                        // Swap upward
                                        if (draggedOffsetY < 0f && currentIdx > 0) {
                                            val prevItem = currentList[currentIdx - 1]
                                            val prevHeight = (itemHeights[prevItem.id] ?: 140).toFloat()
                                            if (draggedOffsetY < -prevHeight * 0.5f) {
                                                val mutableIds = currentList.map { it.id }.toMutableList()
                                                mutableIds[currentIdx] = prevItem.id
                                                mutableIds[currentIdx - 1] = currentList[currentIdx].id
                                                localUncheckedOrder = mutableIds
                                                draggedOffsetY += prevHeight
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }

                                        // Gentle auto-scroll near top/bottom viewport edges
                                        val layoutInfo = listState.layoutInfo
                                        val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == item.id }
                                        if (itemInfo != null) {
                                            val draggedCenter = itemInfo.offset + itemInfo.size / 2f + draggedOffsetY
                                            // Item offsets start below the floating header, so measure from there
                                            val viewportHeight = layoutInfo.viewportEndOffset
                                            val edgeThreshold = viewportHeight * 0.14f
                                            when {
                                                draggedCenter > viewportHeight - edgeThreshold -> {
                                                    scope.launch { listState.scrollBy(18f) }
                                                }
                                                draggedCenter < edgeThreshold -> {
                                                    scope.launch { listState.scrollBy(-18f) }
                                                }
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        val finalSnapshot = currentDisplayedUnchecked
                                        val finalIndex = finalSnapshot.indexOfFirst { it.id == item.id }
                                        draggedItemId = null
                                        draggedOffsetY = 0f
                                        if (finalIndex != -1) {
                                            if (finalSnapshot.map { it.id } == currentUncheckedFromDb.map { it.id }) {
                                                localUncheckedOrder = null
                                            }
                                            scope.launch {
                                                repository.persistReorderedUncheckedItems(
                                                    listId = listId,
                                                    reorderedUnchecked = finalSnapshot,
                                                    movedIndex = finalIndex
                                                )
                                            }
                                        } else {
                                            localUncheckedOrder = null
                                        }
                                    },
                                    onDragCancel = {
                                        draggedItemId = null
                                        draggedOffsetY = 0f
                                        localUncheckedOrder = null
                                    }
                                )
                            }
                    ) {
                        SwipeableShoppingItemRow(
                            item = item,
                            isDragging = isDragging,
                            swipeEnabled = !isAnyDragging,
                            onToggleCheckedByTap = {
                                scope.launch { repository.toggleItemChecked(item) }
                            },
                            onToggleCheckedBySwipe = {
                                scope.launch {
                                    val nextChecked = repository.toggleItemChecked(item)
                                    val msg = if (nextChecked) {
                                        "„${item.name}“ im Einkaufswagen"
                                    } else {
                                        "„${item.name}“ wieder offen"
                                    }
                                    showUndoSnackbar(msg) {
                                        repository.setItemChecked(
                                            item.copy(isChecked = nextChecked),
                                            !nextChecked
                                        )
                                    }
                                }
                            },
                            onDeleteBySwipe = {
                                val deletedSnapshot = item
                                scope.launch {
                                    repository.deleteItem(deletedSnapshot)
                                    showUndoSnackbar("„${deletedSnapshot.name}“ gelöscht") {
                                        repository.restoreItem(deletedSnapshot)
                                    }
                                }
                            },
                            onClick = { editingItem = item }
                        )
                    }
                }

                // Checked items (in cart) — automatically sorted to the bottom
                items(checkedItems, key = { it.id }) { item ->
                    SwipeableShoppingItemRow(
                        item = item,
                        isDragging = false,
                        swipeEnabled = draggedItemId == null,
                        onToggleCheckedByTap = {
                            scope.launch { repository.toggleItemChecked(item) }
                        },
                        onToggleCheckedBySwipe = {
                            scope.launch {
                                val nextChecked = repository.toggleItemChecked(item)
                                val msg = if (nextChecked) {
                                    "„${item.name}“ im Einkaufswagen"
                                } else {
                                    "„${item.name}“ wieder offen"
                                }
                                showUndoSnackbar(msg) {
                                    repository.setItemChecked(
                                        item.copy(isChecked = nextChecked),
                                        !nextChecked
                                    )
                                }
                            }
                        },
                        onDeleteBySwipe = {
                            val deletedSnapshot = item
                            scope.launch {
                                repository.deleteItem(deletedSnapshot)
                                showUndoSnackbar("„${deletedSnapshot.name}“ gelöscht") {
                                    repository.restoreItem(deletedSnapshot)
                                }
                            }
                        },
                        onClick = { editingItem = item },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }

    editingItem?.let { current ->
        EditItemBottomSheet(
            item = current,
            onDismiss = { editingItem = null },
            onSave = { updated ->
                editingItem = null
                scope.launch { repository.updateItem(updated) }
            },
            onDelete = { toDelete ->
                editingItem = null
                scope.launch {
                    repository.deleteItem(toDelete)
                    showUndoSnackbar("„${toDelete.name}“ gelöscht") {
                        repository.restoreItem(toDelete)
                    }
                }
            }
        )
    }

    if (showConfirmClearPrices) {
        AlertDialog(
            onDismissRequest = { showConfirmClearPrices = false },
            title = { Text("Alle Preise löschen?") },
            text = {
                Text("Alle eingetragenen Preise in dieser Liste werden entfernt. Dein Artikel-Verlauf bleibt erhalten.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmClearPrices = false
                        scope.launch {
                            val previous = repository.clearAllPricesInList(listId)
                            if (previous.isNotEmpty()) {
                                showUndoSnackbar("Alle Preise gelöscht") {
                                    repository.restoreItemPrices(listId, previous)
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Löschen")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClearPrices = false }) {
                    Text("Abbrechen")
                }
            }
        )
    }

    if (showConfirmDeleteAllItems) {
        val listName = list?.name ?: "dieser Liste"
        AlertDialog(
            onDismissRequest = { showConfirmDeleteAllItems = false },
            title = { Text("Alle Artikel löschen?") },
            text = {
                Text("Alle Artikel in „$listName“ werden entfernt. Dein Artikel-Verlauf bleibt erhalten.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDeleteAllItems = false
                        scope.launch {
                            val deleted = repository.deleteAllItemsInList(listId)
                            if (deleted.isNotEmpty()) {
                                showUndoSnackbar("Alle Artikel gelöscht") {
                                    repository.restoreItems(listId, deleted)
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Löschen")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDeleteAllItems = false }) {
                    Text("Abbrechen")
                }
            }
        )
    }

    if (showSaveListDialog) {
        SaveListDialog(
            initialName = list?.name ?: "Einkaufsliste",
            onDismiss = { showSaveListDialog = false },
            onConfirm = { savedName ->
                showSaveListDialog = false
                scope.launch {
                    val trimmed = savedName.trim()
                    if (trimmed.isNotEmpty()) {
                        repository.saveListSnapshot(listId = listId, savedName = trimmed)
                        showInfoSnackbar("Liste „$trimmed“ gespeichert")
                    }
                }
            }
        )
    }
}

/**
 * Keeps the list where it is when rows are checked or unchecked, so only the affected rows move.
 *
 * LazyColumn follows the first visible row by its key. Without this, checking off that row would scroll the
 * whole list down to its new place among the checked items.
 */
@Composable
private fun KeepScrollPositionOnCheck(listState: LazyListState, rows: List<ShoppingItemEntity>) {
    val previousRows = remember { mutableListOf<ShoppingItemEntity>() }
    // Runs after the new rows are composed but before they are measured, so the list never visibly jumps
    SideEffect {
        if (previousRows != rows) {
            val wasChecked = previousRows.associate { it.id to it.isChecked }
            val index = listState.firstVisibleItemIndex
            val firstVisibleRowChanges = previousRows.getOrNull(index)?.id != rows.getOrNull(index)?.id
            if (firstVisibleRowChanges && rows.any { wasChecked[it.id] == !it.isChecked }) {
                listState.requestScrollToItem(index, listState.firstVisibleItemScrollOffset)
            }
            previousRows.clear()
            previousRows.addAll(rows)
        }
    }
}

/**
 * Lets rows dissolve softly into the background [color] while they scroll behind the floating header.
 *
 * The fade starts just below the price summary bar and is complete behind its lower half, so nothing
 * shows up around the title. It eases in with the first bit of scrolling: at rest the top row is untouched.
 */
private fun Modifier.fadeBehindHeader(
    listState: LazyListState,
    headerHeight: Dp,
    color: Color
): Modifier = drawWithCache {
    val fadeStart = (headerHeight + 32.dp).toPx()
    val fadeEnd = (headerHeight - 24.dp).toPx().coerceAtLeast(0f)
    val easeInDistance = 32.dp.toPx()
    val steps = 8
    val fade = Brush.verticalGradient(
        colorStops = Array(steps + 1) { step ->
            val t = step / steps.toFloat()
            // Smoothstep: no visible edge where the fade begins or ends
            t to color.copy(alpha = 1f - t * t * (3f - 2f * t))
        },
        startY = fadeEnd,
        endY = fadeStart
    )
    onDrawWithContent {
        drawContent()
        // Read while drawing, so scrolling only redraws and never recomposes
        val strength = if (listState.firstVisibleItemIndex > 0) {
            1f
        } else {
            (listState.firstVisibleItemScrollOffset / easeInDistance).coerceAtMost(1f)
        }
        if (strength > 0f) {
            drawRect(brush = fade, size = Size(size.width, fadeStart), alpha = strength)
        }
    }
}

@Composable
private fun PriceSummaryBar(
    summary: PriceSummary,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticColors.current
    LiquidGlassSurface(
        modifier = modifier,
        shape = AppShapes.Card,
        tinted = true,
        elevation = 10.dp,
        // Keeps rows scrolling behind the bar from showing through the prices
        opaqueBase = MaterialTheme.colorScheme.background
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PriceSummaryColumn(
                label = "Nicht markiert",
                amount = summary.uncheckedTotal,
                emphasized = false,
                positiveColor = semantic.negativePrice,
                modifier = Modifier.weight(1f)
            )
            PriceSummaryColumn(
                label = "Markiert",
                amount = summary.checkedTotal,
                emphasized = true,
                positiveColor = semantic.negativePrice,
                modifier = Modifier.weight(1f)
            )
            PriceSummaryColumn(
                label = "Gesamt",
                amount = summary.grandTotal,
                emphasized = false,
                positiveColor = semantic.negativePrice,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PriceSummaryColumn(
    label: String,
    amount: Double,
    emphasized: Boolean,
    positiveColor: Color,
    modifier: Modifier = Modifier
) {
    val amountColor = when {
        amount < 0.0 -> positiveColor
        emphasized -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = PriceCalculator.formatEuro(amount),
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (emphasized) FontWeight.Bold else FontWeight.SemiBold,
                fontFeatureSettings = GeologicaFeatureSettings
            ),
            color = amountColor,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

/** Space between a swiped row, its action tile, and the screen edge. */
private val SwipeTileGap = 8.dp

/** Swipe distance over which a row turns into a rounded, lifted tile. */
private val SwipeLiftDistance = 24.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableShoppingItemRow(
    item: ShoppingItemEntity,
    isDragging: Boolean,
    swipeEnabled: Boolean,
    onToggleCheckedByTap: () -> Unit,
    onToggleCheckedBySwipe: () -> Unit,
    onDeleteBySwipe: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnToggleCheckedBySwipe by rememberUpdatedState(onToggleCheckedBySwipe)
    val currentOnDeleteBySwipe by rememberUpdatedState(onDeleteBySwipe)

    // Material 3 may ask confirmValueChange several times per swipe, e.g. when the row is dragged all the
    // way to the edge. The action must run only once, or a single purchase would be counted repeatedly.
    var swipeActionDone by remember { mutableStateOf(false) }
    fun runSwipeActionOnce(action: () -> Unit) {
        if (!swipeActionDone) {
            swipeActionDone = true
            action()
        }
    }

    // Deliberately not rememberSwipeToDismissBoxState(): it is saveable, and LazyColumn restores saved
    // state per item key. An item brought back by undo keeps its id, so its row would come back dismissed.
    val density = LocalDensity.current
    val positionalThreshold = SwipeToDismissBoxDefaults.positionalThreshold
    val dismissState = remember {
        SwipeToDismissBoxState(
            initialValue = SwipeToDismissBoxValue.Settled,
            density = density,
            confirmValueChange = { value ->
                when (value) {
                    SwipeToDismissBoxValue.StartToEnd -> {
                        runSwipeActionOnce { currentOnToggleCheckedBySwipe() }
                        false
                    }
                    SwipeToDismissBoxValue.EndToStart -> {
                        runSwipeActionOnce { currentOnDeleteBySwipe() }
                        true
                    }
                    SwipeToDismissBoxValue.Settled -> false
                }
            },
            positionalThreshold = positionalThreshold
        )
    }

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = swipeEnabled,
        enableDismissFromEndToStart = swipeEnabled,
        modifier = modifier.pointerInput(Unit) {
            awaitEachGesture {
                // Initial pass: only observes the start of a new gesture, never consumes it
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                swipeActionDone = false
            }
        },
        backgroundContent = {
            SwipeActionTile(
                direction = dismissState.dismissDirection,
                isChecked = item.isChecked,
                swipeOffset = { dismissState.currentOffset() }
            )
        }
    ) {
        ShoppingItemRowContent(
            item = item,
            isDragging = isDragging,
            swipeOffset = { dismissState.currentOffset() },
            onToggleChecked = onToggleCheckedByTap,
            onClick = onClick
        )
    }
}

/** Current swipe distance in px, `0` at rest (`requireOffset()` throws before the first layout). */
@OptIn(ExperimentalMaterial3Api::class)
private fun SwipeToDismissBoxState.currentOffset(): Float =
    if (dismissDirection == SwipeToDismissBoxValue.Settled) 0f else requireOffset()

/**
 * Rounded action tile that grows out of the screen edge while a row is swiped aside.
 *
 * It only fills the space the row has already uncovered, minus [SwipeTileGap] on both sides, so the tile and
 * the row sit next to each other as two separate rounded shapes. [swipeOffset] is read during layout only.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeActionTile(
    direction: SwipeToDismissBoxValue,
    isChecked: Boolean,
    swipeOffset: () -> Float
) {
    if (direction == SwipeToDismissBoxValue.Settled) return

    val isDelete = direction == SwipeToDismissBoxValue.EndToStart
    val containerColor =
        if (isDelete) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
    val contentColor =
        if (isDelete) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = if (isDelete) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = SwipeTileGap)
                .layout { measurable, constraints ->
                    val width = (abs(swipeOffset()) - 2 * SwipeTileGap.toPx())
                        .roundToInt()
                        .coerceIn(0, constraints.maxWidth)
                    val placeable = measurable.measure(Constraints.fixed(width, constraints.maxHeight))
                    layout(width, constraints.maxHeight) { placeable.place(0, 0) }
                }
                .testTag("swipe_action_tile")
                .clip(AppShapes.Control)
                .background(containerColor),
            contentAlignment = if (isDelete) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier
                    // Keeps icon and label at full size; the growing tile uncovers them
                    .wrapContentWidth(
                        align = if (isDelete) Alignment.End else Alignment.Start,
                        unbounded = true
                    )
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isDelete) {
                    Icon(
                        imageVector = Icons.Rounded.ShoppingCart,
                        contentDescription = null,
                        tint = contentColor
                    )
                }
                Text(
                    text = when {
                        isDelete -> "Löschen"
                        isChecked -> "Aus Wagen"
                        else -> "In den Wagen"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false
                )
                if (isDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = contentColor
                    )
                }
            }
        }
    }
}

@Composable
private fun ShoppingItemRowContent(
    item: ShoppingItemEntity,
    isDragging: Boolean,
    swipeOffset: () -> Float,
    onToggleChecked: () -> Unit,
    onClick: () -> Unit
) {
    val semantic = LocalSemanticColors.current
    val totalPrice = PriceCalculator.calculateItemTotal(item)
    val amountLabel = PriceCalculator.formatAmountLabel(item.quantity, item.isByWeight)
    val rowBg by animateColorAsState(
        targetValue = when {
            isDragging -> MaterialTheme.colorScheme.surfaceContainerHigh
            item.isChecked -> semantic.checkedRowTint
            else -> MaterialTheme.colorScheme.background
        },
        label = "rowBg"
    )
    val liftedBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val textColor = if (item.isChecked) semantic.checkedText else MaterialTheme.colorScheme.onBackground

    // 0 at rest, 1 once the row is swiped aside: eases the row into the same rounded, lifted tile as while
    // dragging. Only read while drawing, so swiping never recomposes the row.
    fun Density.swipeLift(): Float = (abs(swipeOffset()) / SwipeLiftDistance.toPx()).coerceAtMost(1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                shape = AppShapes.Control
                clip = swipeOffset() != 0f
            }
            .then(
                if (isDragging) {
                    Modifier
                        .clip(AppShapes.Control)
                        .border(
                            width = 1.2.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                            shape = AppShapes.Control
                        )
                } else {
                    Modifier
                }
            )
            .drawBehind { drawRect(lerp(rowBg, liftedBg, swipeLift())) }
            .clickable(enabled = !isDragging, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(
                        if (item.isChecked) MaterialTheme.colorScheme.primary
                        else Color.Transparent
                    )
                    .border(
                        width = 2.dp,
                        color = if (item.isChecked) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        shape = CircleShape
                    )
                    .semantics {
                        contentDescription = if (item.isChecked) {
                            "${item.name} aus Einkaufswagen entfernen"
                        } else {
                            "${item.name} in den Einkaufswagen"
                        }
                    }
                    .clickable(
                        enabled = !isDragging,
                        role = Role.Checkbox,
                        onClick = onToggleChecked
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (item.isChecked) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = textColor,
                    textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (item.discountPercent > 0.0) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Rabatt ${PriceCalculator.formatDiscount(item.discountPercent)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.isChecked) semantic.checkedText else semantic.discountAccent
                    )
                }
            }

            if (amountLabel != null || totalPrice != null) {
                Spacer(modifier = Modifier.width(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (amountLabel != null) {
                        Text(
                            text = amountLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFeatureSettings = GeologicaFeatureSettings
                            ),
                            color = if (item.isChecked) semantic.checkedText else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }

                    if (totalPrice != null) {
                        val priceColor = when {
                            item.isChecked -> semantic.checkedText
                            totalPrice < 0.0 -> semantic.negativePrice
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Text(
                            text = PriceCalculator.formatEuro(totalPrice),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = GeologicaFeatureSettings
                            ),
                            color = priceColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (!isDragging) {
            HorizontalDivider(
                modifier = Modifier.graphicsLayer { alpha = 1f - swipeLift() },
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                thickness = 0.6.dp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditItemBottomSheet(
    item: ShoppingItemEntity,
    onDismiss: () -> Unit,
    onSave: (ShoppingItemEntity) -> Unit,
    onDelete: (ShoppingItemEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember { mutableStateOf(item.name) }
    var isByWeight by remember { mutableStateOf(item.isByWeight) }
    var quantityText by remember { mutableStateOf(PriceCalculator.formatQuantity(item.quantity)) }
    val initialPriceText = remember(item.id, item.unitPrice) {
        item.unitPrice?.let { String.format(Locale.GERMANY, "%.2f", it) } ?: ""
    }
    var unitPriceValue by remember(item.id) {
        mutableStateOf(
            TextFieldValue(
                text = initialPriceText,
                selection = TextRange(0, initialPriceText.length)
            )
        )
    }
    var discountText by remember {
        mutableStateOf(
            if (item.discountPercent > 0.0) PriceCalculator.formatQuantity(item.discountPercent) else ""
        )
    }

    val priceFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(item.id) {
        delay(150)
        runCatching { priceFocusRequester.requestFocus() }
        keyboardController?.show()
    }

    val parsedQty = (PriceCalculator.parseGermanDecimal(quantityText) ?: 1.0).coerceAtLeast(0.001)
    val parsedPrice = PriceCalculator.parseGermanDecimal(unitPriceValue.text)
    val parsedDiscount = (PriceCalculator.parseGermanDecimal(discountText) ?: 0.0).coerceIn(0.0, 100.0)
    val previewTotal = PriceCalculator.calculateItemTotal(parsedPrice, parsedQty, parsedDiscount)

    val submitSave = {
        if (name.isNotBlank()) {
            onSave(
                item.copy(
                    name = name.trim(),
                    quantity = parsedQty,
                    unitPrice = parsedPrice,
                    discountPercent = parsedDiscount,
                    isByWeight = isByWeight
                )
            )
        }
    }

    val isDark = LocalSemanticColors.current.isDark

    TaeschchenModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = AppDimens.SheetHorizontalPadding, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(AppDimens.FieldSpacing)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Artikel bearbeiten",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(AppShapes.Pill)
                        .background(
                            MaterialTheme.colorScheme.errorContainer.copy(
                                alpha = if (isDark) 0.55f else 0.75f
                            )
                        )
                        .clickable(role = Role.Button, onClick = { onDelete(item) }),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Löschen",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            TaeschchenTonalTextField(
                value = name,
                onValueChange = { name = it },
                label = "Artikel",
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            // Unit / per-kg price input (auto-focused on open) with integrated +/- sign toggle
            TaeschchenTonalTextField(
                value = unitPriceValue,
                onValueChange = { unitPriceValue = it },
                label = if (isByWeight) "KG-Preis (€/kg)" else "Einzelpreis (€)",
                placeholder = if (isByWeight) "z. B. 2,99" else "z. B. 1,99 oder -0,25",
                tabularNumbers = true,
                focusRequester = priceFocusRequester,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { submitSave() }),
                leadingSlot = {
                    TaeschchenSignTogglePill(
                        isNegative = unitPriceValue.text.startsWith("-"),
                        onToggle = {
                            val currentText = unitPriceValue.text
                            val nextText = if (currentText.startsWith("-")) {
                                currentText.removePrefix("-")
                            } else {
                                "-$currentText"
                            }
                            unitPriceValue = TextFieldValue(
                                text = nextText,
                                selection = TextRange(nextText.length)
                            )
                        }
                    )
                },
                trailingSlot = {
                    TaeschchenFieldUnitSuffix(text = if (isByWeight) "€/kg" else "€")
                },
                modifier = Modifier.fillMaxWidth()
            )

            // Unified quantity stepper capsule (- | qty | +) or weight input (kg)
            TaeschchenQuantityStepperField(
                value = quantityText,
                onValueChange = { quantityText = it },
                isByWeight = isByWeight,
                onDecrement = {
                    val next = (parsedQty - 1.0).coerceAtLeast(1.0)
                    quantityText = PriceCalculator.formatQuantity(next)
                },
                onIncrement = {
                    val next = parsedQty + 1.0
                    quantityText = PriceCalculator.formatQuantity(next)
                },
                modifier = Modifier.fillMaxWidth()
            )

            // Half width: discount (%) | other half: quantity / weight (kg) toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(AppDimens.ControlGap)
            ) {
                TaeschchenTonalTextField(
                    value = discountText,
                    onValueChange = { discountText = it },
                    label = "Rabatt (%)",
                    placeholder = "0",
                    tabularNumbers = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    trailingSlot = { TaeschchenFieldUnitSuffix(text = "%") },
                    modifier = Modifier.weight(1f)
                )

                TaeschchenUnitModeToggle(
                    isByWeight = isByWeight,
                    onSelect = { isByWeight = it },
                    modifier = Modifier.weight(1f)
                )
            }

            // Calm tonal live total preview
            TaeschchenSummaryCard(
                label = "Artikel gesamt",
                value = previewTotal?.let { PriceCalculator.formatEuro(it) } ?: "—"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(AppDimens.ControlGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TaeschchenSecondaryButton(
                    text = "Abbrechen",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                TaeschchenPrimaryButton(
                    text = "Speichern",
                    onClick = submitSave,
                    enabled = name.isNotBlank(),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SaveListDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var nameValue by remember {
        mutableStateOf(
            TextFieldValue(
                text = initialName,
                selection = TextRange(0, initialName.length)
            )
        )
    }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        delay(120)
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    val submit = {
        val trimmed = nameValue.text.trim()
        if (trimmed.isNotEmpty()) {
            onConfirm(trimmed)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Liste speichern") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Die gespeicherte Liste bleibt in den Einstellungen abrufbar und kann jederzeit als neue Einkaufsliste geladen werden.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = nameValue,
                    onValueChange = { nameValue = it },
                    label = { Text("Name") },
                    singleLine = true,
                    shape = AppShapes.Control,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = submit,
                enabled = nameValue.text.isNotBlank()
            ) {
                Text("Speichern")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        }
    )
}
