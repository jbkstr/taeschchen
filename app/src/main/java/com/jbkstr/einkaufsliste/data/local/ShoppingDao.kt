package com.jbkstr.einkaufsliste.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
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
     * Sortier-Priorität:
     * 1. Unmarkierte Artikel immer oben, markierte ganz unten.
     * 2. Unmarkierte mit gelernter Position stehen immer über Artikeln ohne gelernte Position.
     * 3. Innerhalb der platzierten Artikel zählt die gelernte sortOrder.
     * 4. Artikel ohne gelernte Position stehen ganz unten bei den unmarkierten nach Erstellungszeit.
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

    // --- Lokaler Artikel- & Preiskatalog ---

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
}
