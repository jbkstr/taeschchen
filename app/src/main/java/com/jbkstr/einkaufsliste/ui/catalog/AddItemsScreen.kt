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
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jbkstr.einkaufsliste.data.local.CatalogItemEntity
import com.jbkstr.einkaufsliste.data.local.PriceCalculator
import com.jbkstr.einkaufsliste.data.repository.ShoppingRepository
import com.jbkstr.einkaufsliste.ui.theme.LiquidGlassFab
import com.jbkstr.einkaufsliste.ui.theme.LocalSemanticColors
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
    val alphabeticalCatalog by repository.observeCatalogAlphabetical().collectAsStateWithLifecycle(initialValue = emptyList())

    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) }
    var editCatalogTarget by remember { mutableStateOf<CatalogItemEntity?>(null) }
    var deleteCatalogTarget by remember { mutableStateOf<CatalogItemEntity?>(null) }

    val activeNames = remember(currentItems) {
        currentItems.map { ShoppingRepository.normalizeName(it.name) }.toSet()
    }

    val activeCatalog = when (selectedTab) {
        0 -> frequentCatalog
        1 -> recentCatalog
        else -> alphabeticalCatalog
    }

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
                repository.addItemToList(listId = listId, name = trimmed)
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
                        icon = { Icon(Icons.Rounded.StarOutline, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Aktuell") },
                        icon = { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Katalog") },
                        icon = { Icon(Icons.Rounded.SortByAlpha, contentDescription = null, modifier = Modifier.size(18.dp)) }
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
                            text = "Tippe oben einen Artikel ein (z. B. „Bananen“ oder „Flaschenpfand“). Jeder Artikel & sein letzter Preis werden automatisch hier gemerkt und lassen sich jederzeit bearbeiten oder löschen.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            items(filteredCatalog, key = { it.id }) { catalogItem ->
                val isOnList = activeNames.contains(catalogItem.normalizedName)
                CatalogItemRow(
                    item = catalogItem,
                    isOnList = isOnList,
                    onAddToList = {
                        scope.launch {
                            repository.addItemToList(
                                listId = listId,
                                name = catalogItem.name,
                                unitPrice = catalogItem.lastUnitPrice,
                                discountPercent = catalogItem.lastDiscountPercent
                            )
                        }
                    },
                    onRemoveFromList = {
                        scope.launch {
                            repository.removeItemFromListByName(listId, catalogItem.name)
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
            onSave = { newName, newPrice, newDiscount ->
                editCatalogTarget = null
                scope.launch {
                    repository.updateCatalogItem(target, newName, newPrice, newDiscount)
                }
            }
        )
    }

    deleteCatalogTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCatalogTarget = null },
            title = { Text("Gespeicherten Artikel löschen?") },
            text = {
                Text("„${target.name}“ und der gemerkte letzte Preis werden aus deinem lokalen Katalog entfernt.")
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
    isOnList: Boolean,
    onAddToList: () -> Unit,
    onRemoveFromList: () -> Unit,
    onEditCatalog: () -> Unit,
    onDeleteCatalog: () -> Unit
) {
    val semantic = LocalSemanticColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onAddToList)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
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
                if (item.lastUnitPrice != null || item.lastDiscountPercent > 0.0) {
                    val pricePart = item.lastUnitPrice?.let { PriceCalculator.formatEuro(it) } ?: "Kein Preis"
                    val discountPart = if (item.lastDiscountPercent > 0.0) {
                        " · ${PriceCalculator.formatDiscount(item.lastDiscountPercent)}"
                    } else ""
                    Text(
                        text = "$pricePart$discountPart",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = if ((item.lastUnitPrice ?: 0.0) < 0.0) semantic.negativePrice
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isOnList) {
                IconButton(onClick = onRemoveFromList) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Von Liste entfernen",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            IconButton(onClick = onEditCatalog) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Gespeicherten Artikel bearbeiten",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(onClick = onDeleteCatalog) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Aus Katalog löschen",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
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
    onSave: (name: String, lastUnitPrice: Double?, lastDiscountPercent: Double) -> Unit
) {
    var name by remember { mutableStateOf(item.name) }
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
        title = { Text("Katalog-Artikel bearbeiten") },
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
                        label = { Text("Letzter Preis (€)") },
                        placeholder = { Text("z. B. 1,99 oder -0,25") },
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
                    onSave(name.trim(), parsedPrice, parsedDiscount)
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
