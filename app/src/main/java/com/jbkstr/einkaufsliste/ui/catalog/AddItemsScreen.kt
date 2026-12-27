package com.jbkstr.einkaufsliste.ui.catalog

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jbkstr.einkaufsliste.data.local.CatalogItemEntity
import com.jbkstr.einkaufsliste.data.local.PriceCalculator
import com.jbkstr.einkaufsliste.data.local.ShoppingItemEntity
import com.jbkstr.einkaufsliste.data.repository.ShoppingRepository
import com.jbkstr.einkaufsliste.ui.theme.LiquidGlassFab
import com.jbkstr.einkaufsliste.ui.theme.LocalSemanticColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun AddItemsScreen(
    listId: Long,
    repository: ShoppingRepository,
    onDone: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val currentItems by repository.observeItemsForList(listId).collectAsStateWithLifecycle(initialValue = emptyList())
    val frequentCatalog by repository.observeCatalogFrequent().collectAsStateWithLifecycle(initialValue = emptyList())
    val recentCatalog by repository.observeCatalogRecent().collectAsStateWithLifecycle(initialValue = emptyList())

    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) }
    var editCatalogTarget by remember { mutableStateOf<CatalogItemEntity?>(null) }
    var deleteCatalogTarget by remember { mutableStateOf<CatalogItemEntity?>(null) }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        delay(120)
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    val activeItemByName = remember(currentItems) {
        currentItems.associateBy { ShoppingRepository.normalizeName(it.name) }
    }

    val activeCatalog = if (selectedTab == 0) frequentCatalog else recentCatalog

    val filteredCatalog = remember(activeCatalog, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.GERMANY)
        if (q.isEmpty()) activeCatalog
        else activeCatalog.filter { it.normalizedName.contains(q) }
    }

    val exactMatchExists = remember(activeCatalog, searchQuery) {
        val norm = ShoppingRepository.normalizeName(searchQuery)
        norm.isNotEmpty() && activeCatalog.any { it.normalizedName == norm }
    }

    val addQuickFromQuery = {
        val trimmed = searchQuery.trim()
        if (trimmed.isNotEmpty()) {
            scope.launch {
                repository.addOrIncrementItemInList(listId = listId, name = trimmed)
            }
            searchQuery = ""
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDone) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Zurück"
                        )
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Neuer Artikel oder suchen") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Leeren")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(999.dp),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { addQuickFromQuery() }),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp)
                            .focusRequester(focusRequester)
                    )
                }

                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.background
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Häufig") },
                        icon = {
                            Icon(
                                Icons.Rounded.StarOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Aktuell") },
                        icon = {
                            Icon(
                                Icons.Rounded.History,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }
            }
        },
        floatingActionButton = {
            LiquidGlassFab(
                onClick = onDone,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(end = 4.dp, bottom = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Fertig",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 112.dp)
        ) {
            if (searchQuery.isNotBlank() && !exactMatchExists) {
                item(key = "create_new_query") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = addQuickFromQuery)
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "„${searchQuery.trim()}“ hinzufügen",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Wird auf die Liste gesetzt & lokal gespeichert",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }

            if (filteredCatalog.isEmpty() && searchQuery.isBlank()) {
                item(key = "empty_catalog") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Noch keine gespeicherten Artikel",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Tippe oben einen Artikel ein (z. B. „Bananen“ oder „Flaschenpfand“). Häufig gekaufte Artikel wandern hier automatisch nach oben.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            items(filteredCatalog, key = { it.id }) { catalogItem ->
                val listItem = activeItemByName[catalogItem.normalizedName]
                CatalogItemRow(
                    item = catalogItem,
                    activeListItem = listItem,
                    showPurchaseBadge = selectedTab == 0 && catalogItem.purchaseCount > 0,
                    onIncrement = {
                        scope.launch {
                            repository.addOrIncrementItemInList(
                                listId = listId,
                                name = catalogItem.name,
                                unitPrice = catalogItem.lastUnitPrice,
                                discountPercent = catalogItem.lastDiscountPercent,
                                isByWeight = catalogItem.lastIsByWeight
                            )
                        }
                    },
                    onDecrement = {
                        scope.launch {
                            repository.decrementItemInList(listId, catalogItem.name)
                        }
                    },
                    onEditCatalog = { editCatalogTarget = catalogItem },
                    onDeleteCatalog = { deleteCatalogTarget = catalogItem }
                )
            }
        }
    }

    editCatalogTarget?.let { target ->
        EditCatalogItemDialog(
            item = target,
            onDismiss = { editCatalogTarget = null },
            onSave = { newName, newPrice, newDiscount, newIsByWeight ->
                editCatalogTarget = null
                scope.launch {
                    repository.updateCatalogItem(
                        target,
                        newName,
                        newPrice,
                        newDiscount,
                        newIsByWeight
                    )
                }
            }
        )
    }

    deleteCatalogTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCatalogTarget = null },
            title = { Text("Gespeicherten Artikel löschen?") },
            text = {
                Text("„${target.name}“ und der gemerkte letzte Preis werden aus deinem lokalen Verlauf entfernt.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        deleteCatalogTarget = null
                        scope.launch { repository.deleteCatalogItem(target) }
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
                TextButton(onClick = { deleteCatalogTarget = null }) {
                    Text("Abbrechen")
                }
            }
        )
    }
}

@Composable
private fun CatalogItemRow(
    item: CatalogItemEntity,
    activeListItem: ShoppingItemEntity?,
    showPurchaseBadge: Boolean,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onEditCatalog: () -> Unit,
    onDeleteCatalog: () -> Unit
) {
    val semantic = LocalSemanticColors.current
    val isOnList = activeListItem != null
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onIncrement)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(
                        if (isOnList) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Zur Liste hinzufügen",
                    tint = if (isOnList) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (isOnList) MaterialTheme.colorScheme.onBackground
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val subtitleParts = buildList {
                    item.lastUnitPrice?.let { price ->
                        val suffix = if (item.lastIsByWeight) "/kg" else ""
                        add("${PriceCalculator.formatEuro(price)}$suffix")
                    }
                    if (item.lastDiscountPercent > 0.0) {
                        add(PriceCalculator.formatDiscount(item.lastDiscountPercent))
                    }
                    if (showPurchaseBadge) {
                        add("${item.purchaseCount}× gekauft")
                    }
                }
                if (subtitleParts.isNotEmpty()) {
                    Text(
                        text = subtitleParts.joinToString(" · "),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = if ((item.lastUnitPrice ?: 0.0) < 0.0) semantic.negativePrice
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Mengen-Stepper (- / Anzahl / +), sobald der Artikel auf der Liste ist
            if (activeListItem != null) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onDecrement,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Anzahl verringern",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    val qtyLabel = if (activeListItem.isByWeight) {
                        "${PriceCalculator.formatQuantity(activeListItem.quantity)} kg"
                    } else {
                        PriceCalculator.formatQuantity(activeListItem.quantity)
                    }
                    Text(
                        text = qtyLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    IconButton(
                        onClick = onIncrement,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Anzahl erhöhen",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Artikel-Optionen",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Bearbeiten") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onEditCatalog()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text("Löschen", color = MaterialTheme.colorScheme.error)
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDeleteCatalog()
                        }
                    )
                }
            }
        }

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
            thickness = 0.6.dp
        )
    }
}

@Composable
private fun EditCatalogItemDialog(
    item: CatalogItemEntity,
    onDismiss: () -> Unit,
    onSave: (name: String, lastUnitPrice: Double?, lastDiscountPercent: Double, isByWeight: Boolean) -> Unit
) {
    var name by remember { mutableStateOf(item.name) }
    var isByWeight by remember { mutableStateOf(item.lastIsByWeight) }
    var priceText by remember {
        mutableStateOf(
            item.lastUnitPrice?.let { String.format(Locale.GERMANY, "%.2f", it) } ?: ""
        )
    }
    var discountText by remember {
        mutableStateOf(
            if (item.lastDiscountPercent > 0.0) PriceCalculator.formatQuantity(item.lastDiscountPercent) else ""
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Artikel bearbeiten") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isByWeight,
                        onClick = { isByWeight = false },
                        label = { Text("Stück / Menge") }
                    )
                    FilterChip(
                        selected = isByWeight,
                        onClick = { isByWeight = true },
                        label = { Text("Gewicht (kg)") }
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            priceText = if (priceText.startsWith("-")) {
                                priceText.removePrefix("-")
                            } else {
                                "-$priceText"
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
                    ) {
                        Text(if (priceText.startsWith("-")) "−" else "+/−")
                    }

                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text(if (isByWeight) "Letzter KG-Preis (€/kg)" else "Letzter Preis (€)") },
                        placeholder = { Text(if (isByWeight) "z. B. 2,99" else "z. B. 1,99 oder -0,25") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = discountText,
                    onValueChange = { discountText = it },
                    label = { Text("Standard-Rabatt (%)") },
                    placeholder = { Text("0") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedPrice = PriceCalculator.parseGermanDecimal(priceText)
                    val parsedDiscount = (PriceCalculator.parseGermanDecimal(discountText) ?: 0.0)
                        .coerceIn(0.0, 100.0)
                    onSave(name.trim(), parsedPrice, parsedDiscount, isByWeight)
                },
                enabled = name.isNotBlank()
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
