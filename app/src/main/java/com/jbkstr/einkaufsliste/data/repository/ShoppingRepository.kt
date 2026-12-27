package com.jbkstr.einkaufsliste.data.repository

import com.jbkstr.einkaufsliste.data.local.CatalogItemEntity
import com.jbkstr.einkaufsliste.data.local.PositionLearner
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
     * Fügt einen Artikel hinzu oder erhöht seine Menge, wenn er bereits auf der Liste steht.
     * Artikel mit gelernter Position werden automatisch an ihrem Supermarkt-Platz einsortiert;
     * Artikel ohne gelernte Position landen ganz unten bei den nicht markierten Artikeln.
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
     * Verringert die Menge eines Artikels auf der Liste (in 0,1-kg-Schritten bei Gewicht, sonst 1).
     * Fällt die Menge auf 0 oder darunter, wird der Artikel wieder von der Liste entfernt.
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
     * Speichert eine per Drag & Drop geänderte Reihenfolge der unmarkierten Artikel
     * und lernt die neuen Positionen dauerhaft für künftige Listen.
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
