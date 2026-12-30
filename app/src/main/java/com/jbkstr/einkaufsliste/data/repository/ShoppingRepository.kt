package com.jbkstr.einkaufsliste.data.repository

import com.jbkstr.einkaufsliste.data.backup.BackupData
import com.jbkstr.einkaufsliste.data.backup.BackupImportMode
import com.jbkstr.einkaufsliste.data.backup.BackupListEntry
import com.jbkstr.einkaufsliste.data.backup.BackupSavedListEntry
import com.jbkstr.einkaufsliste.data.backup.BackupSerializer
import com.jbkstr.einkaufsliste.data.local.CatalogItemEntity
import com.jbkstr.einkaufsliste.data.local.PositionLearner
import com.jbkstr.einkaufsliste.data.local.SavedListEntity
import com.jbkstr.einkaufsliste.data.local.SavedListItemEntity
import com.jbkstr.einkaufsliste.data.local.SavedListWithItems
import com.jbkstr.einkaufsliste.data.local.ShoppingDao
import com.jbkstr.einkaufsliste.data.local.ShoppingItemEntity
import com.jbkstr.einkaufsliste.data.local.ShoppingListEntity
import com.jbkstr.einkaufsliste.data.local.ShoppingListSummary
import kotlinx.coroutines.flow.Flow
import java.util.Locale
import kotlin.math.round

class ShoppingRepository(private val dao: ShoppingDao) {

    fun observeListSummaries(): Flow<List<ShoppingListSummary>> = dao.observeListSummaries()

    fun observeListById(listId: Long): Flow<ShoppingListEntity?> = dao.observeListById(listId)

    fun observeItemsForList(listId: Long): Flow<List<ShoppingItemEntity>> = dao.observeItemsForList(listId)

    fun observeCatalogFrequent(): Flow<List<CatalogItemEntity>> = dao.observeCatalogFrequent()

    fun observeCatalogRecent(): Flow<List<CatalogItemEntity>> = dao.observeCatalogRecent()

    fun observeSavedListsWithItems(): Flow<List<SavedListWithItems>> = dao.observeSavedListsWithItems()

    suspend fun createList(name: String): Long {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty())
        val now = System.currentTimeMillis()
        return dao.insertList(ShoppingListEntity(name = trimmed, createdAt = now, updatedAt = now))
    }

    suspend fun renameList(listId: Long, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        dao.renameList(listId, trimmed)
    }

    suspend fun deleteList(listId: Long) {
        dao.deleteListById(listId)
    }

    /**
     * Adds an item or increments its quantity if it is already on the list.
     * Items with a learned position are inserted automatically into the supermarket order;
     * items without a learned position land at the bottom of the unchecked items.
     */
    suspend fun addOrIncrementItemInList(
        listId: Long,
        name: String,
        unitPrice: Double? = null,
        discountPercent: Double = 0.0,
        isByWeight: Boolean? = null
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return

        val normalized = normalizeName(trimmed)
        val existingOnList = dao.findItemInListByNormalizedName(listId, normalized)
        val existingCatalog = dao.findCatalogByNormalizedName(normalized)

        if (existingOnList != null) {
            val nextQty = if (existingOnList.isByWeight) {
                round((existingOnList.quantity + 0.1) * 10.0) / 10.0
            } else {
                existingOnList.quantity + 1.0
            }
            dao.updateItem(
                existingOnList.copy(
                    quantity = nextQty,
                    isChecked = false
                )
            )
            dao.touchList(listId)
            upsertCatalogUsage(
                name = existingOnList.name,
                unitPrice = existingOnList.unitPrice ?: existingCatalog?.lastUnitPrice,
                discountPercent = existingOnList.discountPercent,
                isByWeight = existingOnList.isByWeight
            )
            return
        }

        val resolvedPrice = unitPrice ?: existingCatalog?.lastUnitPrice
        val resolvedDiscount = if (discountPercent > 0.0) {
            discountPercent
        } else {
            existingCatalog?.lastDiscountPercent ?: 0.0
        }
        val resolvedWeight = isByWeight ?: existingCatalog?.lastIsByWeight ?: false
        val learnedPos = existingCatalog?.preferredPosition

        dao.insertItem(
            ShoppingItemEntity(
                listId = listId,
                name = trimmed,
                quantity = 1.0,
                unitPrice = resolvedPrice,
                discountPercent = resolvedDiscount.coerceIn(0.0, 100.0),
                isChecked = false,
                isByWeight = resolvedWeight,
                sortOrder = learnedPos ?: 0.0,
                hasPreferredPosition = learnedPos != null
            )
        )
        dao.touchList(listId)

        upsertCatalogUsage(
            name = trimmed,
            unitPrice = resolvedPrice,
            discountPercent = resolvedDiscount,
            isByWeight = resolvedWeight
        )
    }

    /**
     * Decrements an item's quantity on the list (0.1 kg steps for weight items, otherwise 1).
     * Removes the item when quantity drops to 0 or below.
     */
    suspend fun decrementItemInList(listId: Long, name: String) {
        val normalized = normalizeName(name)
        val existing = dao.findItemInListByNormalizedName(listId, normalized) ?: return
        val nextQty = if (existing.isByWeight) {
            round((existing.quantity - 0.1) * 10.0) / 10.0
        } else {
            existing.quantity - 1.0
        }
        if (nextQty <= 0.001) {
            dao.deleteItem(existing)
        } else {
            dao.updateItem(existing.copy(quantity = nextQty))
        }
        dao.touchList(listId)
    }

    /**
     * Persists a drag-and-drop reorder of unchecked items and learns the new global position
     * of the dragged item for future lists. Positions learned in other lists stay untouched.
     */
    suspend fun persistReorderedUncheckedItems(
        listId: Long,
        reorderedUnchecked: List<ShoppingItemEntity>,
        movedIndex: Int
    ) {
        if (reorderedUnchecked.isEmpty() || movedIndex !in reorderedUnchecked.indices) return

        val result = PositionLearner.computeAfterDrag(
            reorderedUnchecked = reorderedUnchecked,
            movedIndex = movedIndex,
            catalogPositions = dao.getAllCatalogItemsWithPosition()
                .mapNotNull { item -> item.preferredPosition?.let { item.normalizedName to it } }
                .toMap(),
            normalizeName = ::normalizeName
        )

        dao.updateItems(result.updatedItems)
        dao.touchList(listId)

        val now = System.currentTimeMillis()
        for ((normalizedName, pos) in result.learnedCatalogPositions) {
            val matchingItem = result.updatedItems.firstOrNull { normalizeName(it.name) == normalizedName }
            val existing = dao.findCatalogByNormalizedName(normalizedName)
            if (existing != null) {
                dao.updateCatalogItem(existing.copy(preferredPosition = pos))
            } else if (matchingItem != null) {
                dao.upsertCatalogItem(
                    CatalogItemEntity(
                        name = matchingItem.name,
                        normalizedName = normalizedName,
                        lastUnitPrice = matchingItem.unitPrice,
                        lastDiscountPercent = matchingItem.discountPercent,
                        lastIsByWeight = matchingItem.isByWeight,
                        usageCount = 1,
                        purchaseCount = 0,
                        preferredPosition = pos,
                        lastUsedAt = now
                    )
                )
            }
        }

        if (result.needsGlobalRebalance) {
            rebalanceGlobalCatalogPositions()
        }
    }

    private suspend fun rebalanceGlobalCatalogPositions() {
        val allPositioned = dao.getAllCatalogItemsWithPosition()
        if (allPositioned.isEmpty()) return
        val rebalanced = allPositioned.mapIndexed { index, item ->
            item.copy(preferredPosition = (index + 1) * PositionLearner.STEP)
        }
        dao.updateCatalogItems(rebalanced)
    }

    suspend fun toggleItemChecked(item: ShoppingItemEntity): Boolean {
        val nextChecked = !item.isChecked
        setItemChecked(item, nextChecked)
        return nextChecked
    }

    suspend fun setItemChecked(item: ShoppingItemEntity, checked: Boolean) {
        if (item.isChecked == checked) return
        dao.setItemChecked(item.id, checked)
        dao.touchList(item.listId)
        recordPurchaseDelta(
            name = item.name,
            unitPrice = item.unitPrice,
            discountPercent = item.discountPercent,
            isByWeight = item.isByWeight,
            delta = if (checked) 1 else -1
        )
    }

    suspend fun updateItem(item: ShoppingItemEntity) {
        val trimmed = item.name.trim()
        if (trimmed.isEmpty()) return
        val sanitized = item.copy(
            name = trimmed,
            quantity = item.quantity.coerceAtLeast(0.001),
            discountPercent = item.discountPercent.coerceIn(0.0, 100.0)
        )
        dao.updateItem(sanitized)
        dao.touchList(sanitized.listId)

        upsertCatalogMetadataOnly(
            name = sanitized.name,
            unitPrice = sanitized.unitPrice,
            discountPercent = sanitized.discountPercent,
            isByWeight = sanitized.isByWeight
        )
    }

    suspend fun deleteItem(item: ShoppingItemEntity) {
        dao.deleteItem(item)
        dao.touchList(item.listId)
    }

    suspend fun restoreItem(item: ShoppingItemEntity) {
        dao.insertItem(item)
        dao.touchList(item.listId)
    }

    /**
     * Marks or unmarks all items in a list and returns the items whose checked state actually
     * changed (in their previous state) so the caller can provide exact Undo support.
     */
    suspend fun setAllItemsChecked(listId: Long, checked: Boolean): List<ShoppingItemEntity> {
        val current = dao.getItemsForListOnce(listId)
        val changed = current.filter { it.isChecked != checked }
        if (changed.isEmpty()) return emptyList()

        dao.setAllItemsChecked(listId, checked)
        dao.touchList(listId)

        val delta = if (checked) 1 else -1
        for (item in changed) {
            recordPurchaseDelta(
                name = item.name,
                unitPrice = item.unitPrice,
                discountPercent = item.discountPercent,
                isByWeight = item.isByWeight,
                delta = delta
            )
        }
        return changed
    }

    /**
     * Restores the previous checked states of items modified by a bulk check/uncheck action.
     */
    suspend fun restoreItemsCheckedState(listId: Long, previousItems: List<ShoppingItemEntity>) {
        if (previousItems.isEmpty()) return
        for (item in previousItems) {
            dao.setItemChecked(item.id, item.isChecked)
            recordPurchaseDelta(
                name = item.name,
                unitPrice = item.unitPrice,
                discountPercent = item.discountPercent,
                isByWeight = item.isByWeight,
                delta = if (item.isChecked) 1 else -1
            )
        }
        dao.touchList(listId)
    }

    /**
     * Clears all unit prices on a list (leaving catalog history intact) and returns the snapshot
     * of items that previously had a price for Undo support.
     */
    suspend fun clearAllPricesInList(listId: Long): List<ShoppingItemEntity> {
        val withPrices = dao.getItemsForListOnce(listId).filter { it.unitPrice != null }
        if (withPrices.isEmpty()) return emptyList()
        dao.clearAllPricesInList(listId)
        dao.touchList(listId)
        return withPrices
    }

    /**
     * Restores previously cleared unit prices on items still present in the list.
     */
    suspend fun restoreItemPrices(listId: Long, previousItems: List<ShoppingItemEntity>) {
        if (previousItems.isEmpty()) return
        val currentById = dao.getItemsForListOnce(listId).associateBy { it.id }
        val toRestore = previousItems.mapNotNull { prev ->
            currentById[prev.id]?.copy(unitPrice = prev.unitPrice)
        }
        if (toRestore.isNotEmpty()) {
            dao.updateItems(toRestore)
            dao.touchList(listId)
        }
    }

    /**
     * Removes all items from a list (leaving the list itself and catalog history intact) and
     * returns the deleted snapshot for Undo support.
     */
    suspend fun deleteAllItemsInList(listId: Long): List<ShoppingItemEntity> {
        val current = dao.getItemsForListOnce(listId)
        if (current.isEmpty()) return emptyList()
        dao.deleteAllItemsInList(listId)
        dao.touchList(listId)
        return current
    }

    suspend fun restoreItems(listId: Long, items: List<ShoppingItemEntity>) {
        if (items.isEmpty()) return
        dao.insertItems(items)
        dao.touchList(listId)
    }

    // --- Saved lists ---

    /**
     * Saves an independent snapshot of an existing shopping list and all of its items so it can
     * be viewed and re-loaded later from Settings.
     */
    suspend fun saveListSnapshot(listId: Long, savedName: String): Long {
        val trimmed = savedName.trim()
        require(trimmed.isNotEmpty())
        val items = dao.getItemsForListOnce(listId)
        val now = System.currentTimeMillis()
        val savedItems = items.map { item ->
            SavedListItemEntity(
                savedListId = 0L,
                name = item.name,
                quantity = item.quantity,
                unitPrice = item.unitPrice,
                discountPercent = item.discountPercent,
                isChecked = item.isChecked,
                isByWeight = item.isByWeight,
                sortOrder = item.sortOrder,
                hasPreferredPosition = item.hasPreferredPosition,
                createdAt = item.createdAt
            )
        }
        return dao.saveListWithItems(
            list = SavedListEntity(name = trimmed, savedAt = now),
            items = savedItems
        )
    }

    suspend fun renameSavedList(savedListId: Long, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        dao.renameSavedList(savedListId, trimmed)
    }

    suspend fun deleteSavedList(savedListId: Long) {
        dao.deleteSavedListById(savedListId)
    }

    /**
     * Creates a new active shopping list from a saved list snapshot, resetting checked states so
     * the list is ready for a fresh shopping trip while preserving prices, discounts, weights, and
     * learned supermarket aisle positions.
     */
    suspend fun createShoppingListFromSaved(savedListId: Long): Long? {
        val saved = dao.getSavedListWithItemsById(savedListId) ?: return null
        val now = System.currentTimeMillis()
        val newListId = dao.insertList(
            ShoppingListEntity(
                name = saved.list.name,
                createdAt = now,
                updatedAt = now
            )
        )
        if (saved.items.isNotEmpty()) {
            val orderedSavedItems = saved.items.sortedWith(
                compareByDescending<SavedListItemEntity> { it.hasPreferredPosition }
                    .thenBy { it.sortOrder }
                    .thenBy { it.createdAt }
                    .thenBy { it.id }
            )
            val restoredItems = orderedSavedItems.mapIndexed { index, item ->
                val catalog = dao.findCatalogByNormalizedName(normalizeName(item.name))
                val learnedPos = catalog?.preferredPosition
                val resolvedSortOrder = learnedPos ?: if (item.hasPreferredPosition) item.sortOrder else 0.0
                val resolvedHasPosition = learnedPos != null || item.hasPreferredPosition
                ShoppingItemEntity(
                    listId = newListId,
                    name = item.name,
                    quantity = item.quantity.coerceAtLeast(0.001),
                    unitPrice = item.unitPrice,
                    discountPercent = item.discountPercent.coerceIn(0.0, 100.0),
                    isChecked = false,
                    isByWeight = item.isByWeight,
                    sortOrder = resolvedSortOrder,
                    hasPreferredPosition = resolvedHasPosition,
                    createdAt = now + index
                )
            }
            dao.insertItems(restoredItems)
        }
        return newListId
    }

    suspend fun updateCatalogItem(
        item: CatalogItemEntity,
        newName: String,
        newLastUnitPrice: Double?,
        newLastDiscountPercent: Double,
        newIsByWeight: Boolean
    ) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        val normalized = normalizeName(trimmed)
        val conflict = dao.findCatalogByNormalizedName(normalized)
        if (conflict != null && conflict.id != item.id) {
            dao.deleteCatalogItem(item)
            dao.updateCatalogItem(
                conflict.copy(
                    name = trimmed,
                    lastUnitPrice = newLastUnitPrice,
                    lastDiscountPercent = newLastDiscountPercent.coerceIn(0.0, 100.0),
                    lastIsByWeight = newIsByWeight,
                    lastUsedAt = System.currentTimeMillis()
                )
            )
        } else {
            dao.updateCatalogItem(
                item.copy(
                    name = trimmed,
                    normalizedName = normalized,
                    lastUnitPrice = newLastUnitPrice,
                    lastDiscountPercent = newLastDiscountPercent.coerceIn(0.0, 100.0),
                    lastIsByWeight = newIsByWeight
                )
            )
        }
    }

    suspend fun deleteCatalogItem(item: CatalogItemEntity) {
        dao.deleteCatalogItem(item)
    }

    // --- Local backup & import ---

    suspend fun exportBackup(): BackupData {
        val lists = dao.getAllLists()
        val itemsByListId = dao.getAllItems().groupBy { it.listId }
        val catalogItems = dao.getAllCatalogItems()
        val savedLists = dao.getAllSavedLists()
        val savedItemsByListId = dao.getAllSavedListItems().groupBy { it.savedListId }

        val listEntries = lists.map { list ->
            BackupListEntry(
                list = list,
                items = itemsByListId[list.id].orEmpty()
            )
        }

        val savedListEntries = savedLists.map { saved ->
            BackupSavedListEntry(
                list = saved,
                items = savedItemsByListId[saved.id].orEmpty()
            )
        }

        return BackupData(
            schemaVersion = BackupSerializer.CURRENT_SCHEMA_VERSION,
            exportedAt = System.currentTimeMillis(),
            lists = listEntries,
            catalogItems = catalogItems,
            savedLists = savedListEntries
        )
    }

    suspend fun exportBackupJson(): String = BackupSerializer.toJson(exportBackup())

    suspend fun importBackup(data: BackupData, mode: BackupImportMode) {
        val pairs = data.lists.map { it.list to it.items }
        val savedPairs = data.savedLists.map { it.list to it.items }
        when (mode) {
            BackupImportMode.REPLACE -> dao.replaceAllFromBackup(pairs, data.catalogItems, savedPairs)
            BackupImportMode.MERGE -> dao.mergeFromBackup(pairs, data.catalogItems, savedPairs)
        }
    }

    suspend fun importBackupJson(rawJson: String, mode: BackupImportMode): BackupData {
        val parsed = BackupSerializer.fromJson(rawJson)
        importBackup(parsed, mode)
        return parsed
    }

    private suspend fun recordPurchaseDelta(
        name: String,
        unitPrice: Double?,
        discountPercent: Double,
        isByWeight: Boolean,
        delta: Int
    ) {
        val normalized = normalizeName(name)
        val existing = dao.findCatalogByNormalizedName(normalized)
        val now = System.currentTimeMillis()
        if (existing != null) {
            dao.updateCatalogItem(
                existing.copy(
                    purchaseCount = (existing.purchaseCount + delta).coerceAtLeast(0),
                    lastUnitPrice = unitPrice ?: existing.lastUnitPrice,
                    lastDiscountPercent = discountPercent.coerceIn(0.0, 100.0),
                    lastIsByWeight = isByWeight,
                    lastUsedAt = if (delta > 0) now else existing.lastUsedAt
                )
            )
        } else if (delta > 0) {
            dao.upsertCatalogItem(
                CatalogItemEntity(
                    name = name,
                    normalizedName = normalized,
                    lastUnitPrice = unitPrice,
                    lastDiscountPercent = discountPercent.coerceIn(0.0, 100.0),
                    lastIsByWeight = isByWeight,
                    usageCount = 1,
                    purchaseCount = delta,
                    lastUsedAt = now
                )
            )
        }
    }

    private suspend fun upsertCatalogUsage(
        name: String,
        unitPrice: Double?,
        discountPercent: Double,
        isByWeight: Boolean
    ) {
        val normalized = normalizeName(name)
        val existing = dao.findCatalogByNormalizedName(normalized)
        val now = System.currentTimeMillis()
        if (existing != null) {
            dao.updateCatalogItem(
                existing.copy(
                    name = name,
                    lastUnitPrice = unitPrice ?: existing.lastUnitPrice,
                    lastDiscountPercent = discountPercent.coerceIn(0.0, 100.0),
                    lastIsByWeight = isByWeight,
                    usageCount = existing.usageCount + 1,
                    lastUsedAt = now
                )
            )
        } else {
            dao.upsertCatalogItem(
                CatalogItemEntity(
                    name = name,
                    normalizedName = normalized,
                    lastUnitPrice = unitPrice,
                    lastDiscountPercent = discountPercent.coerceIn(0.0, 100.0),
                    lastIsByWeight = isByWeight,
                    usageCount = 1,
                    purchaseCount = 0,
                    lastUsedAt = now
                )
            )
        }
    }

    private suspend fun upsertCatalogMetadataOnly(
        name: String,
        unitPrice: Double?,
        discountPercent: Double,
        isByWeight: Boolean
    ) {
        val normalized = normalizeName(name)
        val existing = dao.findCatalogByNormalizedName(normalized)
        val now = System.currentTimeMillis()
        if (existing != null) {
            dao.updateCatalogItem(
                existing.copy(
                    name = name,
                    lastUnitPrice = unitPrice,
                    lastDiscountPercent = discountPercent.coerceIn(0.0, 100.0),
                    lastIsByWeight = isByWeight,
                    lastUsedAt = now
                )
            )
        } else {
            dao.upsertCatalogItem(
                CatalogItemEntity(
                    name = name,
                    normalizedName = normalized,
                    lastUnitPrice = unitPrice,
                    lastDiscountPercent = discountPercent.coerceIn(0.0, 100.0),
                    lastIsByWeight = isByWeight,
                    usageCount = 1,
                    purchaseCount = 0,
                    lastUsedAt = now
                )
            )
        }
    }

    companion object {
        fun normalizeName(name: String): String =
            name.trim().lowercase(Locale.GERMANY)
    }
}
