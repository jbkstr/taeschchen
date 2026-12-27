package com.jbkstr.einkaufsliste.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "shopping_lists")
data class ShoppingListEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "shopping_items",
    foreignKeys = [
        ForeignKey(
            entity = ShoppingListEntity::class,
            parentColumns = ["id"],
            childColumns = ["listId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("listId")]
)
data class ShoppingItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val listId: Long,
    val name: String,
    val quantity: Double = 1.0,
    val unitPrice: Double? = null,
    val discountPercent: Double = 0.0,
    val isChecked: Boolean = false,
    val isByWeight: Boolean = false,
    val sortOrder: Double = 0.0,
    val hasPreferredPosition: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "catalog_items",
    indices = [Index(value = ["normalizedName"], unique = true)]
)
data class CatalogItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val normalizedName: String,
    val lastUnitPrice: Double? = null,
    val lastDiscountPercent: Double = 0.0,
    val lastIsByWeight: Boolean = false,
    val usageCount: Int = 1,
    val purchaseCount: Int = 0,
    val preferredPosition: Double? = null,
    val lastUsedAt: Long = System.currentTimeMillis()
)

data class ShoppingListSummary(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val totalCount: Int,
    val checkedCount: Int
)
