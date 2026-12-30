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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jbkstr.einkaufsliste.data.local.CatalogItemEntity
import com.jbkstr.einkaufsliste.data.local.PriceCalculator
import com.jbkstr.einkaufsliste.data.local.ShoppingItemEntity
import com.jbkstr.einkaufsliste.data.repository.ShoppingRepository
import com.jbkstr.einkaufsliste.ui.theme.AppDimens
import com.jbkstr.einkaufsliste.ui.theme.AppShapes
import com.jbkstr.einkaufsliste.ui.theme.GeologicaFeatureSettings
import com.jbkstr.einkaufsliste.ui.theme.LiquidGlassFab
import com.jbkstr.einkaufsliste.ui.theme.LiquidGlassSurface
import com.jbkstr.einkaufsliste.ui.theme.LocalSemanticColors
import com.jbkstr.einkaufsliste.ui.theme.TaeschchenDropdownMenu
import com.jbkstr.einkaufsliste.ui.theme.TaeschchenFieldUnitSuffix
import com.jbkstr.einkaufsliste.ui.theme.TaeschchenModalBottomSheet
import com.jbkstr.einkaufsliste.ui.theme.TaeschchenPrimaryButton
import com.jbkstr.einkaufsliste.ui.theme.TaeschchenSecondaryButton
import com.jbkstr.einkaufsliste.ui.theme.TaeschchenSignTogglePill
import com.jbkstr.einkaufsliste.ui.theme.TaeschchenTonalTextField
import com.jbkstr.einkaufsliste.ui.theme.TaeschchenUnitModeToggle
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
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    var editCatalogTarget by remember { mutableStateOf<CatalogItemEntity?>(null) }
    var deleteCatalogTarget by remember { mutableStateOf<CatalogItemEntity?>(null) }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        delay(180)
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    val activeItemByName = remember(currentItems) {
        currentItems.associateBy { ShoppingRepository.normalizeName(it.name) }
    }

    val filteredFrequent = remember(frequentCatalog, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.GERMANY)
        if (q.isEmpty()) frequentCatalog
        else frequentCatalog.filter { it.normalizedName.contains(q) }
    }

    val filteredRecent = remember(recentCatalog, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.GERMANY)
        if (q.isEmpty()) recentCatalog
        else recentCatalog.filter { it.normalizedName.contains(q) }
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
                            contentDescription = "Zurück",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Hinzufügen",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                SearchCard(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    onSubmit = addQuickFromQuery,
                    focusRequester = focusRequester,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("search_card")
                )

                TabRow(
                    selectedTabIndex = pagerState.currentPage,
                    // Transparent, so the tabs do not cut off the soft shadow of the search card
                    containerColor = Color.Transparent
                ) {
                    Tab(
                        selected = pagerState.currentPage == 0,
                        onClick = { scope.launch { pagerState.animateScrollToPage(0) } },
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
                        selected = pagerState.currentPage == 1,
                        onClick = { scope.launch { pagerState.animateScrollToPage(1) } },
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
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("add_items_pager")
        ) { page ->
            val pageCatalog = if (page == 0) frequentCatalog else recentCatalog
            val pageFiltered = if (page == 0) filteredFrequent else filteredRecent
            val exactMatchExists = remember(pageCatalog, searchQuery) {
                val norm = ShoppingRepository.normalizeName(searchQuery)
                norm.isNotEmpty() && pageCatalog.any { it.normalizedName == norm }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 112.dp)
            ) {
                if (searchQuery.isNotBlank() && !exactMatchExists) {
                    item(key = "create_new_query") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = addQuickFromQuery)
                                .padding(horizontal = 18.dp, vertical = 14.dp),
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
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = "„${searchQuery.trim()}“ hinzufügen",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }

                items(pageFiltered, key = { it.id }) { catalogItem ->
                    val listItem = activeItemByName[catalogItem.normalizedName]
                    CatalogItemRow(
                        item = catalogItem,
                        activeListItem = listItem,
                        showPurchaseBadge = page == 0 && catalogItem.purchaseCount > 0,
                        onIncrement = {
                            // A new entry completes the search; quantity changes keep it for further taps
                            if (listItem == null) searchQuery = ""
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
    }

    editCatalogTarget?.let { target ->
        EditCatalogItemBottomSheet(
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

/** Matches the height of the price summary card in the list detail screen at default font size. */
private val SearchCardMinHeight = 64.dp

/**
 * Search input styled like the price summary card in the list detail screen (same glass, size, and position).
 */
@Composable
private fun SearchCard(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier
) {
    val textStyle = MaterialTheme.typography.bodyLarge.copy(
        color = MaterialTheme.colorScheme.onSurface
    )
    LiquidGlassSurface(
        modifier = modifier,
        shape = AppShapes.Card,
        tinted = true,
        elevation = 10.dp,
        opaqueBase = MaterialTheme.colorScheme.background
    ) {
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = textStyle,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            // The decoration spans the whole card, so a tap anywhere on it focuses the input
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = SearchCardMinHeight)
                        .padding(start = 14.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    // Puts the text in line with the screen title and the item names below
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Suchen",
                                style = textStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        innerTextField()
                    }
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Leeren",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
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

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
            ) {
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
                            fontFeatureSettings = GeologicaFeatureSettings
                        ),
                        color = if ((item.lastUnitPrice ?: 0.0) < 0.0) semantic.negativePrice
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Quantity stepper (- / count / +) shown once the item is on the list
            if (activeListItem != null) {
                Spacer(modifier = Modifier.width(10.dp))
                Row(
                    modifier = Modifier
                        .clip(AppShapes.Pill)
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
                            fontFeatureSettings = GeologicaFeatureSettings
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier
                            .widthIn(min = 24.dp)
                            .padding(horizontal = 4.dp)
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
                TaeschchenDropdownMenu(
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditCatalogItemBottomSheet(
    item: CatalogItemEntity,
    onDismiss: () -> Unit,
    onSave: (name: String, lastUnitPrice: Double?, lastDiscountPercent: Double, isByWeight: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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

    val submitSave = {
        if (name.isNotBlank()) {
            val parsedPrice = PriceCalculator.parseGermanDecimal(priceText)
            val parsedDiscount = (PriceCalculator.parseGermanDecimal(discountText) ?: 0.0)
                .coerceIn(0.0, 100.0)
            onSave(name.trim(), parsedPrice, parsedDiscount, isByWeight)
        }
    }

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
            Text(
                text = "Artikel bearbeiten",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            TaeschchenTonalTextField(
                value = name,
                onValueChange = { name = it },
                label = "Artikel",
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            TaeschchenTonalTextField(
                value = priceText,
                onValueChange = { priceText = it },
                label = if (isByWeight) "Letzter KG-Preis (€/kg)" else "Letzter Preis (€)",
                placeholder = if (isByWeight) "z. B. 2,99" else "z. B. 1,99 oder -0,25",
                tabularNumbers = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { submitSave() }),
                leadingSlot = {
                    TaeschchenSignTogglePill(
                        isNegative = priceText.startsWith("-"),
                        onToggle = {
                            priceText = if (priceText.startsWith("-")) {
                                priceText.removePrefix("-")
                            } else {
                                "-$priceText"
                            }
                        }
                    )
                },
                trailingSlot = {
                    TaeschchenFieldUnitSuffix(text = if (isByWeight) "€/kg" else "€")
                },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(AppDimens.ControlGap)
            ) {
                TaeschchenTonalTextField(
                    value = discountText,
                    onValueChange = { discountText = it },
                    label = "Standard-Rabatt (%)",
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
