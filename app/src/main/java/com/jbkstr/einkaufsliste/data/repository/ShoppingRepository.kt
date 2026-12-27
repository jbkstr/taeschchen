package com.jbkstr.einkaufsliste.data.repository

import com.jbkstr.einkaufsliste.data.local.CatalogItemEntity
import com.jbkstr.einkaufsliste.data.local.ShoppingDao
import com.jbkstr.einkaufsliste.data.local.ShoppingItemEntity
import com.jbkstr.einkaufsliste.data.local.ShoppingListEntity
import com.jbkstr.einkaufsliste.data.local.ShoppingListSummary
import kotlinx.coroutines.flow.Flow
import java.util.Locale

class ShoppingRepository(private val dao: ShoppingDao) {

    fun observeListSummaries(): Flow<List<ShoppingListSummary>> = dao.observeListSummaries()

    fun observeListById(listId: Long): Flow<ShoppingListEntity?> = dao.observeListById(listId)

    fun observeItemsForList(listId: Long): Flow<List<ShoppingItemEntity>> = dao.observeItemsForList(listId)

    fun observeCatalogFrequent(): Flow<List<CatalogItemEntity>> = dao.observeCatalogFrequent()

    fun observeCatalogRecent(): Flow<List<CatalogItemEntity>> = dao.observeCatalogRecent()

    fun observeCatalogAlphabetical(): Flow<List<CatalogItemEntity>> = dao.observeCatalogAlphabetical()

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

    suspend fun addItemToList(
        listId: Long,
        name: String,
        quantity: Double = 1.0,
        unitPrice: Double? = null,
        discountPercent: Double = 0.0
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return

        val normalized = normalizeName(trimmed)
        val existingCatalog = dao.findCatalogByNormalizedName(normalized)
        val resolvedPrice = unitPrice ?: existingCatalog?.lastUnitPrice
        val resolvedDiscount = if (discountPercent > 0.0) {
            discountPercent
        } else {
            existingCatalog?.lastDiscountPercent ?: 0.0
        }

        dao.insertItem(
            ShoppingItemEntity(
                listId = listId,
                name = trimmed,
                quantity = quantity.coerceAtLeast(0.01),
                unitPrice = resolvedPrice,
                discountPercent = resolvedDiscount.coerceIn(0.0, 100.0),
                isChecked = false
            )
        )
        dao.touchList(listId)

        upsertCatalogUsage(
            name = trimmed,
            unitPrice = resolvedPrice,
            discountPercent = resolvedDiscount
        )
    }

    suspend fun removeItemFromListByName(listId: Long, name: String) {
        dao.deleteItemFromListByName(listId, normalizeName(name))
        dao.touchList(listId)
    }

    suspend fun toggleItemChecked(item: ShoppingItemEntity) {
        dao.setItemChecked(item.id, !item.isChecked)
        dao.touchList(item.listId)
    }

    suspend fun setItemChecked(item: ShoppingItemEntity, checked: Boolean) {
        if (item.isChecked != checked) {
            dao.setItemChecked(item.id, checked)
            dao.touchList(item.listId)
        }
    }

    suspend fun updateItem(item: ShoppingItemEntity) {
        val trimmed = item.name.trim()
        if (trimmed.isEmpty()) return
        val sanitized = item.copy(
            name = trimmed,
            quantity = item.quantity.coerceAtLeast(0.01),
            discountPercent = item.discountPercent.coerceIn(0.0, 100.0)
        )
        dao.updateItem(sanitized)
        dao.touchList(sanitized.listId)

        // Letzten Preis im lokalen Katalog mitpflegen
        upsertCatalogPriceOnly(
            name = sanitized.name,
            unitPrice = sanitized.unitPrice,
            discountPercent = sanitized.discountPercent
        )
    }

    suspend fun deleteItem(item: ShoppingItemEntity) {
        dao.deleteItem(item)
        dao.touchList(item.listId)
    }

    suspend fun updateCatalogItem(
        item: CatalogItemEntity,
        newName: String,
        newLastUnitPrice: Double?,
        newLastDiscountPercent: Double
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
                    lastUsedAt = System.currentTimeMillis()
                )
            )
        } else {
            dao.updateCatalogItem(
                item.copy(
                    name = trimmed,
                    normalizedName = normalized,
                    lastUnitPrice = newLastUnitPrice,
                    lastDiscountPercent = newLastDiscountPercent.coerceIn(0.0, 100.0)
                )
            )
        }
    }

    suspend fun deleteCatalogItem(item: CatalogItemEntity) {
        dao.deleteCatalogItem(item)
    }

    private suspend fun upsertCatalogUsage(
        name: String,
        unitPrice: Double?,
        discountPercent: Double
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
                    usageCount = 1,
                    lastUsedAt = now
                )
            )
        }
    }

    private suspend fun upsertCatalogPriceOnly(
        name: String,
        unitPrice: Double?,
        discountPercent: Double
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
                    usageCount = 1,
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
