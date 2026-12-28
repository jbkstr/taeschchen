package com.jbkstr.einkaufsliste.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ShoppingDao {

    @Query(
        """
        SELECT 
            l.id,
            l.name,
            l.createdAt,
            l.updatedAt,
            COUNT(i.id) AS totalCount,
            COALESCE(SUM(CASE WHEN i.isChecked = 1 THEN 1 ELSE 0 END), 0) AS checkedCount
        FROM shopping_lists l
        LEFT JOIN shopping_items i ON l.id = i.listId
        GROUP BY l.id
        ORDER BY l.updatedAt DESC, l.createdAt DESC
        """
    )
    fun observeListSummaries(): Flow<List<ShoppingListSummary>>

    @Query("SELECT * FROM shopping_lists WHERE id = :listId")
    fun observeListById(listId: Long): Flow<ShoppingListEntity?>

    @Insert
    suspend fun insertList(list: ShoppingListEntity): Long

    @Query("UPDATE shopping_lists SET name = :name, updatedAt = :updatedAt WHERE id = :listId")
    suspend fun renameList(listId: Long, name: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE shopping_lists SET updatedAt = :updatedAt WHERE id = :listId")
    suspend fun touchList(listId: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM shopping_lists WHERE id = :listId")
    suspend fun deleteListById(listId: Long)

    /**
     * Sorting priority:
     * 1. Unchecked items first, checked items at the bottom.
     * 2. Unchecked items with a learned position always appear above unplaced items.
     * 3. Placed items follow their learned sortOrder.
     * 4. Unplaced items sit at the bottom of the unchecked section by creation time.
     */
    @Query(
        """
        SELECT * FROM shopping_items
        WHERE listId = :listId
        ORDER BY isChecked ASC, hasPreferredPosition DESC, sortOrder ASC, createdAt ASC
        """
    )
    fun observeItemsForList(listId: Long): Flow<List<ShoppingItemEntity>>

    @Query(
        """
        SELECT * FROM shopping_items
        WHERE listId = :listId AND LOWER(TRIM(name)) = :normalizedName
        ORDER BY isChecked ASC, createdAt DESC
        LIMIT 1
        """
    )
    suspend fun findItemInListByNormalizedName(
        listId: Long,
        normalizedName: String
    ): ShoppingItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: ShoppingItemEntity): Long

    @Update
    suspend fun updateItem(item: ShoppingItemEntity)

    @Update
    suspend fun updateItems(items: List<ShoppingItemEntity>)

    @Delete
    suspend fun deleteItem(item: ShoppingItemEntity)

    @Query("UPDATE shopping_items SET isChecked = :isChecked WHERE id = :itemId")
    suspend fun setItemChecked(itemId: Long, isChecked: Boolean)

    @Query(
        """
        SELECT * FROM shopping_items
        WHERE listId = :listId
        ORDER BY isChecked ASC, hasPreferredPosition DESC, sortOrder ASC, createdAt ASC
        """
    )
    suspend fun getItemsForListOnce(listId: Long): List<ShoppingItemEntity>

    @Query("UPDATE shopping_items SET isChecked = :isChecked WHERE listId = :listId")
    suspend fun setAllItemsChecked(listId: Long, isChecked: Boolean)

    @Query("UPDATE shopping_items SET unitPrice = NULL WHERE listId = :listId")
    suspend fun clearAllPricesInList(listId: Long)

    @Query("DELETE FROM shopping_items WHERE listId = :listId")
    suspend fun deleteAllItemsInList(listId: Long)

    // --- Saved lists ---

    @Transaction
    @Query("SELECT * FROM saved_lists ORDER BY savedAt DESC, id DESC")
    fun observeSavedListsWithItems(): Flow<List<SavedListWithItems>>

    @Transaction
    @Query("SELECT * FROM saved_lists WHERE id = :savedListId")
    suspend fun getSavedListWithItemsById(savedListId: Long): SavedListWithItems?

    @Query("SELECT * FROM saved_lists ORDER BY savedAt ASC, id ASC")
    suspend fun getAllSavedLists(): List<SavedListEntity>

    @Query("SELECT * FROM saved_list_items ORDER BY savedListId ASC, id ASC")
    suspend fun getAllSavedListItems(): List<SavedListItemEntity>

    @Insert
    suspend fun insertSavedList(list: SavedListEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedListItems(items: List<SavedListItemEntity>)

    @Query("UPDATE saved_lists SET name = :name WHERE id = :savedListId")
    suspend fun renameSavedList(savedListId: Long, name: String)

    @Query("DELETE FROM saved_lists WHERE id = :savedListId")
    suspend fun deleteSavedListById(savedListId: Long)

    @Query("DELETE FROM saved_list_items")
    suspend fun deleteAllSavedListItems()

    @Query("DELETE FROM saved_lists")
    suspend fun deleteAllSavedLists()

    @Transaction
    suspend fun saveListWithItems(
        list: SavedListEntity,
        items: List<SavedListItemEntity>
    ): Long {
        val savedListId = insertSavedList(list.copy(id = 0L))
        if (items.isNotEmpty()) {
            insertSavedListItems(items.map { it.copy(id = 0L, savedListId = savedListId) })
        }
        return savedListId
    }

    // --- Local item & price catalog ---

    @Query(
        """
        SELECT * FROM catalog_items
        ORDER BY purchaseCount DESC, usageCount DESC, lastUsedAt DESC
        """
    )
    fun observeCatalogFrequent(): Flow<List<CatalogItemEntity>>

    @Query("SELECT * FROM catalog_items ORDER BY lastUsedAt DESC, id DESC")
    fun observeCatalogRecent(): Flow<List<CatalogItemEntity>>

    @Query("SELECT * FROM catalog_items WHERE preferredPosition IS NOT NULL ORDER BY preferredPosition ASC, id ASC")
    suspend fun getAllCatalogItemsWithPosition(): List<CatalogItemEntity>

    @Query("SELECT * FROM catalog_items WHERE normalizedName = :normalizedName LIMIT 1")
    suspend fun findCatalogByNormalizedName(normalizedName: String): CatalogItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCatalogItem(item: CatalogItemEntity): Long

    @Update
    suspend fun updateCatalogItem(item: CatalogItemEntity)

    @Update
    suspend fun updateCatalogItems(items: List<CatalogItemEntity>)

    @Delete
    suspend fun deleteCatalogItem(item: CatalogItemEntity)

    // --- Local backup & restore ---

    @Query("SELECT * FROM shopping_lists ORDER BY createdAt ASC, id ASC")
    suspend fun getAllLists(): List<ShoppingListEntity>

    @Query("SELECT * FROM shopping_items ORDER BY listId ASC, id ASC")
    suspend fun getAllItems(): List<ShoppingItemEntity>

    @Query("SELECT * FROM catalog_items ORDER BY id ASC")
    suspend fun getAllCatalogItems(): List<CatalogItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<ShoppingItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCatalogItems(items: List<CatalogItemEntity>)

    @Query("DELETE FROM shopping_items")
    suspend fun deleteAllItems()

    @Query("DELETE FROM shopping_lists")
    suspend fun deleteAllLists()

    @Query("DELETE FROM catalog_items")
    suspend fun deleteAllCatalogItems()

    @Transaction
    suspend fun replaceAllFromBackup(
        listsWithItems: List<Pair<ShoppingListEntity, List<ShoppingItemEntity>>>,
        catalogItems: List<CatalogItemEntity>,
        savedListsWithItems: List<Pair<SavedListEntity, List<SavedListItemEntity>>> = emptyList()
    ) {
        deleteAllItems()
        deleteAllLists()
        deleteAllCatalogItems()
        deleteAllSavedListItems()
        deleteAllSavedLists()

        for ((list, items) in listsWithItems) {
            val newListId = insertList(list.copy(id = 0L))
            if (items.isNotEmpty()) {
                insertItems(items.map { it.copy(id = 0L, listId = newListId) })
            }
        }

        if (catalogItems.isNotEmpty()) {
            upsertCatalogItems(catalogItems.map { it.copy(id = 0L) })
        }

        for ((savedList, savedItems) in savedListsWithItems) {
            val newSavedListId = insertSavedList(savedList.copy(id = 0L))
            if (savedItems.isNotEmpty()) {
                insertSavedListItems(savedItems.map { it.copy(id = 0L, savedListId = newSavedListId) })
            }
        }
    }

    @Transaction
    suspend fun mergeFromBackup(
        listsWithItems: List<Pair<ShoppingListEntity, List<ShoppingItemEntity>>>,
        catalogItems: List<CatalogItemEntity>,
        savedListsWithItems: List<Pair<SavedListEntity, List<SavedListItemEntity>>> = emptyList()
    ) {
        for ((list, items) in listsWithItems) {
            val newListId = insertList(list.copy(id = 0L))
            if (items.isNotEmpty()) {
                insertItems(items.map { it.copy(id = 0L, listId = newListId) })
            }
        }

        for (incoming in catalogItems) {
            val existing = findCatalogByNormalizedName(incoming.normalizedName)
            if (existing == null) {
                upsertCatalogItem(incoming.copy(id = 0L))
            } else {
                val incomingIsNewer = incoming.lastUsedAt >= existing.lastUsedAt
                updateCatalogItem(
                    existing.copy(
                        name = if (incomingIsNewer) incoming.name else existing.name,
                        lastUnitPrice = if (incomingIsNewer) {
                            incoming.lastUnitPrice ?: existing.lastUnitPrice
                        } else {
                            existing.lastUnitPrice ?: incoming.lastUnitPrice
                        },
                        lastDiscountPercent = if (incomingIsNewer) {
                            incoming.lastDiscountPercent
                        } else {
                            existing.lastDiscountPercent
                        },
                        lastIsByWeight = if (incomingIsNewer) {
                            incoming.lastIsByWeight
                        } else {
                            existing.lastIsByWeight
                        },
                        usageCount = maxOf(existing.usageCount, incoming.usageCount),
                        purchaseCount = maxOf(existing.purchaseCount, incoming.purchaseCount),
                        preferredPosition = existing.preferredPosition ?: incoming.preferredPosition,
                        lastUsedAt = maxOf(existing.lastUsedAt, incoming.lastUsedAt)
                    )
                )
            }
        }

        val existingSavedKeys = getAllSavedLists()
            .mapTo(HashSet()) { it.name to it.savedAt }
        for ((savedList, savedItems) in savedListsWithItems) {
            val key = savedList.name to savedList.savedAt
            if (existingSavedKeys.add(key)) {
                val newSavedListId = insertSavedList(savedList.copy(id = 0L))
                if (savedItems.isNotEmpty()) {
                    insertSavedListItems(
                        savedItems.map { it.copy(id = 0L, savedListId = newSavedListId) }
                    )
                }
            }
        }
    }
}
