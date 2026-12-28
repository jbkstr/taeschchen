package com.jbkstr.einkaufsliste.data.backup

import com.jbkstr.einkaufsliste.data.local.CatalogItemEntity
import com.jbkstr.einkaufsliste.data.local.SavedListEntity
import com.jbkstr.einkaufsliste.data.local.SavedListItemEntity
import com.jbkstr.einkaufsliste.data.local.ShoppingItemEntity
import com.jbkstr.einkaufsliste.data.local.ShoppingListEntity
import com.jbkstr.einkaufsliste.data.repository.ShoppingRepository
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

enum class BackupImportMode {
    MERGE,
    REPLACE
}

data class BackupListEntry(
    val list: ShoppingListEntity,
    val items: List<ShoppingItemEntity>
)

data class BackupSavedListEntry(
    val list: SavedListEntity,
    val items: List<SavedListItemEntity>
)

data class BackupData(
    val schemaVersion: Int = BackupSerializer.CURRENT_SCHEMA_VERSION,
    val exportedAt: Long = System.currentTimeMillis(),
    val lists: List<BackupListEntry>,
    val catalogItems: List<CatalogItemEntity>,
    val savedLists: List<BackupSavedListEntry> = emptyList()
) {
    val listCount: Int get() = lists.size
    val itemCount: Int get() = lists.sumOf { it.items.size }
    val catalogCount: Int get() = catalogItems.size
    val savedListCount: Int get() = savedLists.size
}

class BackupFormatException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Serializes and deserializes all local Täschchen data (active lists, saved lists,
 * items, prices, discounts, weight flags, frequent/recent history, and learned aisle positions)
 * to/from a versioned, human-readable JSON format using Android's built-in org.json.
 */
object BackupSerializer {

    const val CURRENT_SCHEMA_VERSION = 2
    const val APP_IDENTIFIER = "Täschchen"

    fun toJson(data: BackupData): String {
        val root = JSONObject().apply {
            put("app", APP_IDENTIFIER)
            put("schemaVersion", data.schemaVersion)
            put("exportedAt", data.exportedAt)

            val listsArray = JSONArray()
            for (entry in data.lists) {
                val listObj = JSONObject().apply {
                    put("name", entry.list.name)
                    put("createdAt", entry.list.createdAt)
                    put("updatedAt", entry.list.updatedAt)

                    val itemsArray = JSONArray()
                    for (item in entry.items) {
                        itemsArray.put(
                            JSONObject().apply {
                                put("name", item.name)
                                put("quantity", sanitizeFinite(item.quantity, 1.0))
                                putNullableDouble("unitPrice", item.unitPrice)
                                put("discountPercent", sanitizeFinite(item.discountPercent, 0.0))
                                put("isChecked", item.isChecked)
                                put("isByWeight", item.isByWeight)
                                put("sortOrder", sanitizeFinite(item.sortOrder, 0.0))
                                put("hasPreferredPosition", item.hasPreferredPosition)
                                put("createdAt", item.createdAt)
                            }
                        )
                    }
                    put("items", itemsArray)
                }
                listsArray.put(listObj)
            }
            put("lists", listsArray)

            val savedListsArray = JSONArray()
            for (entry in data.savedLists) {
                val savedListObj = JSONObject().apply {
                    put("name", entry.list.name)
                    put("savedAt", entry.list.savedAt)

                    val itemsArray = JSONArray()
                    for (item in entry.items) {
                        itemsArray.put(
                            JSONObject().apply {
                                put("name", item.name)
                                put("quantity", sanitizeFinite(item.quantity, 1.0))
                                putNullableDouble("unitPrice", item.unitPrice)
                                put("discountPercent", sanitizeFinite(item.discountPercent, 0.0))
                                put("isChecked", item.isChecked)
                                put("isByWeight", item.isByWeight)
                                put("sortOrder", sanitizeFinite(item.sortOrder, 0.0))
                                put("hasPreferredPosition", item.hasPreferredPosition)
                                put("createdAt", item.createdAt)
                            }
                        )
                    }
                    put("items", itemsArray)
                }
                savedListsArray.put(savedListObj)
            }
            put("savedLists", savedListsArray)

            val catalogArray = JSONArray()
            for (catalog in data.catalogItems) {
                catalogArray.put(
                    JSONObject().apply {
                        put("name", catalog.name)
                        put("normalizedName", catalog.normalizedName)
                        putNullableDouble("lastUnitPrice", catalog.lastUnitPrice)
                        put("lastDiscountPercent", sanitizeFinite(catalog.lastDiscountPercent, 0.0))
                        put("lastIsByWeight", catalog.lastIsByWeight)
                        put("usageCount", catalog.usageCount)
                        put("purchaseCount", catalog.purchaseCount)
                        putNullableDouble("preferredPosition", catalog.preferredPosition)
                        put("lastUsedAt", catalog.lastUsedAt)
                    }
                )
            }
            put("catalog", catalogArray)
        }
        return root.toString(2)
    }

    fun fromJson(rawJson: String): BackupData {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            throw BackupFormatException("Die ausgewählte Datei ist leer.")
        }

        val root = try {
            JSONObject(trimmed)
        } catch (e: JSONException) {
            throw BackupFormatException("Die ausgewählte Datei enthält kein gültiges JSON-Format.", e)
        }

        if (!root.has("schemaVersion")) {
            throw BackupFormatException("Die Datei ist keine gültige Täschchen-Sicherung.")
        }

        val schemaVersion = try {
            root.getInt("schemaVersion")
        } catch (e: JSONException) {
            throw BackupFormatException("Ungültige Sicherungsversion in der Datei.", e)
        }

        if (schemaVersion < 1) {
            throw BackupFormatException("Ungültige Sicherungsversion in der Datei.")
        }
        if (schemaVersion > CURRENT_SCHEMA_VERSION) {
            throw BackupFormatException(
                "Diese Sicherung stammt aus einer neueren App-Version (Format v$schemaVersion) und kann nicht importiert werden."
            )
        }

        val listsArray = root.optJSONArray("lists")
        val catalogArray = root.optJSONArray("catalog")
        val savedListsArray = root.optJSONArray("savedLists")
        if (listsArray == null && catalogArray == null && savedListsArray == null) {
            throw BackupFormatException("Die Datei enthält keine Listen oder Verlaufsdaten.")
        }

        val now = System.currentTimeMillis()
        val exportedAt = root.optLong("exportedAt", now)

        val parsedLists = mutableListOf<BackupListEntry>()
        if (listsArray != null) {
            for (i in 0 until listsArray.length()) {
                val listObj = listsArray.optJSONObject(i) ?: continue
                val listName = listObj.optString("name", "").trim()
                if (listName.isEmpty()) continue

                val listCreatedAt = listObj.optLong("createdAt", exportedAt)
                val listUpdatedAt = listObj.optLong("updatedAt", listCreatedAt)

                val parsedItems = mutableListOf<ShoppingItemEntity>()
                val itemsArray = listObj.optJSONArray("items")
                if (itemsArray != null) {
                    for (j in 0 until itemsArray.length()) {
                        val itemObj = itemsArray.optJSONObject(j) ?: continue
                        val itemName = itemObj.optString("name", "").trim()
                        if (itemName.isEmpty()) continue

                        val quantity = sanitizeFinite(itemObj.optDouble("quantity", 1.0), 1.0)
                            .coerceAtLeast(0.001)
                        val unitPrice = itemObj.optNullableDouble("unitPrice")
                        val discountPercent = sanitizeFinite(itemObj.optDouble("discountPercent", 0.0), 0.0)
                            .coerceIn(0.0, 100.0)
                        val isChecked = itemObj.optBoolean("isChecked", false)
                        val isByWeight = itemObj.optBoolean("isByWeight", false)
                        val sortOrder = sanitizeFinite(itemObj.optDouble("sortOrder", 0.0), 0.0)
                        val hasPreferredPosition = itemObj.optBoolean("hasPreferredPosition", false)
                        val itemCreatedAt = itemObj.optLong("createdAt", listCreatedAt)

                        parsedItems.add(
                            ShoppingItemEntity(
                                id = 0L,
                                listId = 0L,
                                name = itemName,
                                quantity = quantity,
                                unitPrice = unitPrice,
                                discountPercent = discountPercent,
                                isChecked = isChecked,
                                isByWeight = isByWeight,
                                sortOrder = sortOrder,
                                hasPreferredPosition = hasPreferredPosition,
                                createdAt = itemCreatedAt
                            )
                        )
                    }
                }

                parsedLists.add(
                    BackupListEntry(
                        list = ShoppingListEntity(
                            id = 0L,
                            name = listName,
                            createdAt = listCreatedAt,
                            updatedAt = listUpdatedAt
                        ),
                        items = parsedItems
                    )
                )
            }
        }

        val parsedSavedLists = mutableListOf<BackupSavedListEntry>()
        if (savedListsArray != null) {
            for (i in 0 until savedListsArray.length()) {
                val savedListObj = savedListsArray.optJSONObject(i) ?: continue
                val savedName = savedListObj.optString("name", "").trim()
                if (savedName.isEmpty()) continue

                val savedAt = savedListObj.optLong("savedAt", exportedAt)
                val parsedItems = mutableListOf<SavedListItemEntity>()
                val itemsArray = savedListObj.optJSONArray("items")
                if (itemsArray != null) {
                    for (j in 0 until itemsArray.length()) {
                        val itemObj = itemsArray.optJSONObject(j) ?: continue
                        val itemName = itemObj.optString("name", "").trim()
                        if (itemName.isEmpty()) continue

                        val quantity = sanitizeFinite(itemObj.optDouble("quantity", 1.0), 1.0)
                            .coerceAtLeast(0.001)
                        val unitPrice = itemObj.optNullableDouble("unitPrice")
                        val discountPercent = sanitizeFinite(itemObj.optDouble("discountPercent", 0.0), 0.0)
                            .coerceIn(0.0, 100.0)
                        val isChecked = itemObj.optBoolean("isChecked", false)
                        val isByWeight = itemObj.optBoolean("isByWeight", false)
                        val sortOrder = sanitizeFinite(itemObj.optDouble("sortOrder", 0.0), 0.0)
                        val hasPreferredPosition = itemObj.optBoolean("hasPreferredPosition", false)
                        val itemCreatedAt = itemObj.optLong("createdAt", savedAt)

                        parsedItems.add(
                            SavedListItemEntity(
                                id = 0L,
                                savedListId = 0L,
                                name = itemName,
                                quantity = quantity,
                                unitPrice = unitPrice,
                                discountPercent = discountPercent,
                                isChecked = isChecked,
                                isByWeight = isByWeight,
                                sortOrder = sortOrder,
                                hasPreferredPosition = hasPreferredPosition,
                                createdAt = itemCreatedAt
                            )
                        )
                    }
                }

                parsedSavedLists.add(
                    BackupSavedListEntry(
                        list = SavedListEntity(
                            id = 0L,
                            name = savedName,
                            savedAt = savedAt
                        ),
                        items = parsedItems
                    )
                )
            }
        }

        val deduplicatedCatalog = LinkedHashMap<String, CatalogItemEntity>()
        if (catalogArray != null) {
            for (i in 0 until catalogArray.length()) {
                val catObj = catalogArray.optJSONObject(i) ?: continue
                val name = catObj.optString("name", "").trim()
                if (name.isEmpty()) continue

                val rawNormalized = catObj.optString("normalizedName", "").trim()
                val normalized = ShoppingRepository.normalizeName(
                    if (rawNormalized.isNotEmpty()) rawNormalized else name
                )
                if (normalized.isEmpty()) continue

                val entry = CatalogItemEntity(
                    id = 0L,
                    name = name,
                    normalizedName = normalized,
                    lastUnitPrice = catObj.optNullableDouble("lastUnitPrice"),
                    lastDiscountPercent = sanitizeFinite(catObj.optDouble("lastDiscountPercent", 0.0), 0.0)
                        .coerceIn(0.0, 100.0),
                    lastIsByWeight = catObj.optBoolean("lastIsByWeight", false),
                    usageCount = catObj.optInt("usageCount", 1).coerceAtLeast(0),
                    purchaseCount = catObj.optInt("purchaseCount", 0).coerceAtLeast(0),
                    preferredPosition = catObj.optNullableDouble("preferredPosition"),
                    lastUsedAt = catObj.optLong("lastUsedAt", exportedAt)
                )

                val previous = deduplicatedCatalog[normalized]
                if (previous == null) {
                    deduplicatedCatalog[normalized] = entry
                } else {
                    val entryIsNewer = entry.lastUsedAt >= previous.lastUsedAt
                    deduplicatedCatalog[normalized] = previous.copy(
                        name = if (entryIsNewer) entry.name else previous.name,
                        lastUnitPrice = if (entryIsNewer) {
                            entry.lastUnitPrice ?: previous.lastUnitPrice
                        } else {
                            previous.lastUnitPrice ?: entry.lastUnitPrice
                        },
                        lastDiscountPercent = if (entryIsNewer) entry.lastDiscountPercent else previous.lastDiscountPercent,
                        lastIsByWeight = if (entryIsNewer) entry.lastIsByWeight else previous.lastIsByWeight,
                        usageCount = maxOf(previous.usageCount, entry.usageCount),
                        purchaseCount = maxOf(previous.purchaseCount, entry.purchaseCount),
                        preferredPosition = if (entryIsNewer) {
                            entry.preferredPosition ?: previous.preferredPosition
                        } else {
                            previous.preferredPosition ?: entry.preferredPosition
                        },
                        lastUsedAt = maxOf(previous.lastUsedAt, entry.lastUsedAt)
                    )
                }
            }
        }

        return BackupData(
            schemaVersion = schemaVersion,
            exportedAt = exportedAt,
            lists = parsedLists,
            catalogItems = deduplicatedCatalog.values.toList(),
            savedLists = parsedSavedLists
        )
    }

    private fun JSONObject.putNullableDouble(key: String, value: Double?) {
        if (value != null && value.isFinite()) {
            put(key, value)
        } else {
            put(key, JSONObject.NULL)
        }
    }

    private fun JSONObject.optNullableDouble(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        val value = optDouble(key, Double.NaN)
        return if (value.isFinite()) value else null
    }

    private fun sanitizeFinite(value: Double, fallback: Double): Double =
        if (value.isFinite()) value else fallback
}
