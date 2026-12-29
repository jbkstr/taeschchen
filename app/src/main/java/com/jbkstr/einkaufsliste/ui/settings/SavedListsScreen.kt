package com.jbkstr.einkaufsliste.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jbkstr.einkaufsliste.data.local.PriceCalculator
import com.jbkstr.einkaufsliste.data.local.SavedListItemEntity
import com.jbkstr.einkaufsliste.data.local.SavedListWithItems
import com.jbkstr.einkaufsliste.data.repository.ShoppingRepository
import com.jbkstr.einkaufsliste.ui.theme.AppDimens
import com.jbkstr.einkaufsliste.ui.theme.AppShapes
import com.jbkstr.einkaufsliste.ui.theme.GeologicaFeatureSettings
import com.jbkstr.einkaufsliste.ui.theme.LiquidGlassSurface
import com.jbkstr.einkaufsliste.ui.theme.LocalSemanticColors
import com.jbkstr.einkaufsliste.ui.theme.TaeschchenDropdownMenu
import com.jbkstr.einkaufsliste.ui.theme.TaeschchenModalBottomSheet
import com.jbkstr.einkaufsliste.ui.theme.TaeschchenPrimaryButton
import com.jbkstr.einkaufsliste.ui.theme.TaeschchenSecondaryButton
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedListsScreen(
    repository: ShoppingRepository,
    onBack: () -> Unit,
    onOpenCreatedList: (Long) -> Unit
) {
    val savedLists by repository.observeSavedListsWithItems()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()

    var previewTarget by remember { mutableStateOf<SavedListWithItems?>(null) }
    var renameTarget by remember { mutableStateOf<SavedListWithItems?>(null) }
    var deleteTarget by remember { mutableStateOf<SavedListWithItems?>(null) }

    fun loadAsShoppingList(savedListId: Long) {
        scope.launch {
            val newListId = repository.createShoppingListFromSaved(savedListId)
            if (newListId != null) {
                onOpenCreatedList(newListId)
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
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
                    text = "Gespeicherte Listen",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    ) { innerPadding ->
        if (savedLists.isEmpty()) {
            EmptySavedListsState(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 8.dp,
                    bottom = 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(savedLists, key = { it.list.id }) { entry ->
                    SavedListCard(
                        entry = entry,
                        onClick = { previewTarget = entry },
                        onLoadAsList = { loadAsShoppingList(entry.list.id) },
                        onRename = { renameTarget = entry },
                        onDelete = { deleteTarget = entry },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }

    previewTarget?.let { entry ->
        SavedListPreviewBottomSheet(
            entry = entry,
            onDismiss = { previewTarget = null },
            onLoadAsList = {
                previewTarget = null
                loadAsShoppingList(entry.list.id)
            }
        )
    }

    renameTarget?.let { target ->
        RenameSavedListDialog(
            currentName = target.list.name,
            onDismiss = { renameTarget = null },
            onConfirm = { newName ->
                renameTarget = null
                scope.launch {
                    repository.renameSavedList(target.list.id, newName)
                }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Gespeicherte Liste löschen?") },
            text = {
                Text("„${target.list.name}“ wird dauerhaft aus den gespeicherten Listen entfernt.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        deleteTarget = null
                        scope.launch { repository.deleteSavedList(target.list.id) }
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
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Abbrechen")
                }
            }
        )
    }
}

@Composable
private fun SavedListCard(
    entry: SavedListWithItems,
    onClick: () -> Unit,
    onLoadAsList: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val semantic = LocalSemanticColors.current
    val sortedItems = remember(entry.items) { sortSavedItems(entry.items) }
    val totalAmount = remember(sortedItems) { calculateSavedListTotal(sortedItems) }
    val savedDateText = remember(entry.list.savedAt) { formatSavedDateShort(entry.list.savedAt) }
    val itemCountLabel = if (sortedItems.size == 1) "1 Artikel" else "${sortedItems.size} Artikel"
    val previewNames = remember(sortedItems) {
        val visible = sortedItems.take(4).map { it.name }
        if (sortedItems.size > 4) "${visible.joinToString(", ")} …" else visible.joinToString(", ")
    }

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = AppShapes.Card,
        elevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = entry.list.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Optionen für gespeicherte Liste",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    TaeschchenDropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Als Einkaufsliste laden") },
                            leadingIcon = {
                                Icon(Icons.Rounded.ShoppingCart, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onLoadAsList()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Umbenennen") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Edit, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onRename()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Löschen",
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (savedDateText != null) "$itemCountLabel · $savedDateText" else itemCountLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = GeologicaFeatureSettings
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (totalAmount != null) {
                    Text(
                        text = PriceCalculator.formatEuro(totalAmount),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = GeologicaFeatureSettings
                        ),
                        color = if (totalAmount < 0.0) semantic.negativePrice else MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (previewNames.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = previewNames,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SavedListPreviewBottomSheet(
    entry: SavedListWithItems,
    onDismiss: () -> Unit,
    onLoadAsList: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = LocalSemanticColors.current
    val sortedItems = remember(entry.items) { sortSavedItems(entry.items) }
    val totalAmount = remember(sortedItems) { calculateSavedListTotal(sortedItems) }
    val savedDateTime = remember(entry.list.savedAt) { formatSavedDateDetailed(entry.list.savedAt) }
    val itemCountLabel = if (sortedItems.size == 1) "1 Artikel" else "${sortedItems.size} Artikel"

    TaeschchenModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = AppDimens.SheetHorizontalPadding, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = entry.list.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (savedDateTime != null) "$itemCountLabel · $savedDateTime" else itemCountLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (totalAmount != null) {
                        Text(
                            text = PriceCalculator.formatEuro(totalAmount),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = GeologicaFeatureSettings
                            ),
                            color = if (totalAmount < 0.0) semantic.negativePrice else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )

            if (sortedItems.isEmpty()) {
                Text(
                    text = "Diese gespeicherte Liste enthält keine Artikel.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    sortedItems.forEachIndexed { index, item ->
                        val amountLabel = PriceCalculator.formatAmountLabel(item.quantity, item.isByWeight)
                        val itemTotal = PriceCalculator.calculateItemTotal(
                            unitPrice = item.unitPrice,
                            quantity = item.quantity,
                            discountPercent = item.discountPercent
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.discountPercent > 0.0) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Rabatt ${PriceCalculator.formatDiscount(item.discountPercent)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = semantic.discountAccent
                                    )
                                }
                            }

                            if (amountLabel != null) {
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = amountLabel,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFeatureSettings = GeologicaFeatureSettings
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }

                            if (itemTotal != null) {
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = PriceCalculator.formatEuro(itemTotal),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = GeologicaFeatureSettings
                                    ),
                                    color = if (itemTotal < 0.0) {
                                        semantic.negativePrice
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1
                                )
                            }
                        }

                        if (index < sortedItems.lastIndex) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                thickness = 0.6.dp
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(AppDimens.ControlGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TaeschchenSecondaryButton(
                    text = "Schließen",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                TaeschchenPrimaryButton(
                    text = "Als Einkaufsliste laden",
                    onClick = onLoadAsList,
                    modifier = Modifier.weight(1.4f)
                )
            }
        }
    }
}

@Composable
private fun RenameSavedListDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var nameValue by remember {
        mutableStateOf(
            TextFieldValue(
                text = currentName,
                selection = TextRange(0, currentName.length)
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
        title = { Text("Gespeicherte Liste umbenennen") },
        text = {
            OutlinedTextField(
                value = nameValue,
                onValueChange = { nameValue = it },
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

@Composable
private fun EmptySavedListsState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        LiquidGlassSurface(
            shape = CircleShape,
            tinted = true,
            modifier = Modifier.size(84.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Bookmarks,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "Noch keine gespeicherten Listen",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Öffne eine Einkaufsliste und tippe oben rechts auf das Menü (⋮) → „Liste speichern“, um sie hier abzulegen.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

private fun sortSavedItems(items: List<SavedListItemEntity>): List<SavedListItemEntity> =
    items.sortedWith(
        compareByDescending<SavedListItemEntity> { it.hasPreferredPosition }
            .thenBy { it.sortOrder }
            .thenBy { it.createdAt }
            .thenBy { it.id }
    )

private fun calculateSavedListTotal(items: List<SavedListItemEntity>): Double? {
    var hasPrice = false
    var sum = 0.0
    for (item in items) {
        val total = PriceCalculator.calculateItemTotal(
            unitPrice = item.unitPrice,
            quantity = item.quantity,
            discountPercent = item.discountPercent
        ) ?: continue
        hasPrice = true
        sum += total
    }
    return if (hasPrice) PriceCalculator.roundToCents(sum) else null
}

private fun formatSavedDateShort(epochMillis: Long): String? {
    if (epochMillis <= 0L) return null
    return runCatching {
        Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
    }.getOrNull()
}

private fun formatSavedDateDetailed(epochMillis: Long): String? {
    if (epochMillis <= 0L) return null
    return runCatching {
        Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm 'Uhr'"))
    }.getOrNull()
}
