package com.jbkstr.einkaufsliste.data.backup

import com.jbkstr.einkaufsliste.data.local.CatalogItemEntity
import com.jbkstr.einkaufsliste.data.local.SavedListEntity
import com.jbkstr.einkaufsliste.data.local.SavedListItemEntity
import com.jbkstr.einkaufsliste.data.local.ShoppingItemEntity
import com.jbkstr.einkaufsliste.data.local.ShoppingListEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Unit tests for BackupSerializer covering JSON round-trips, edge cases
 * (negative deposit prices, null values, learned positions), and validation errors.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupSerializerTest {

    @Test
    fun roundTripPreservesListsItemsCatalogPricesAndPositions() {
        val original = BackupData(
            schemaVersion = BackupSerializer.CURRENT_SCHEMA_VERSION,
            exportedAt = 1_735_361_500_000L,
            lists = listOf(
                BackupListEntry(
                    list = ShoppingListEntity(
                        id = 7L,
                        name = "Wocheneinkauf",
                        createdAt = 1_735_360_000_000L,
                        updatedAt = 1_735_361_000_000L
                    ),
                    items = listOf(
                        ShoppingItemEntity(
                            id = 1L,
                            listId = 7L,
                            name = "Bananen",
                            quantity = 1.3,
                            unitPrice = 2.49,
                            discountPercent = 15.0,
                            isChecked = false,
                            isByWeight = true,
                            sortOrder = 1000.0,
                            hasPreferredPosition = true,
                            createdAt = 1_735_360_100_000L
                        ),
                        ShoppingItemEntity(
                            id = 2L,
                            listId = 7L,
                            name = "Flaschenpfand",
                            quantity = 4.0,
                            unitPrice = -0.25,
                            discountPercent = 0.0,
                            isChecked = true,
                            isByWeight = false,
                            sortOrder = 0.0,
                            hasPreferredPosition = false,
                            createdAt = 1_735_360_200_000L
                        ),
                        ShoppingItemEntity(
                            id = 3L,
                            listId = 7L,
                            name = "Brot",
                            quantity = 1.0,
                            unitPrice = null,
                            discountPercent = 0.0,
                            isChecked = false,
                            isByWeight = false,
                            sortOrder = 2000.0,
                            hasPreferredPosition = true,
                            createdAt = 1_735_360_300_000L
                        )
                    )
                )
            ),
            catalogItems = listOf(
                CatalogItemEntity(
                    id = 10L,
                    name = "Bananen",
                    normalizedName = "bananen",
                    lastUnitPrice = 2.49,
                    lastDiscountPercent = 15.0,
                    lastIsByWeight = true,
                    usageCount = 9,
                    purchaseCount = 6,
                    preferredPosition = 1000.0,
                    lastUsedAt = 1_735_361_000_000L
                ),
                CatalogItemEntity(
                    id = 11L,
                    name = "Flaschenpfand",
                    normalizedName = "flaschenpfand",
                    lastUnitPrice = -0.25,
                    lastDiscountPercent = 0.0,
                    lastIsByWeight = false,
                    usageCount = 4,
                    purchaseCount = 4,
                    preferredPosition = null,
                    lastUsedAt = 1_735_360_500_000L
                )
            )
        )

        val json = BackupSerializer.toJson(original)
        val restored = BackupSerializer.fromJson(json)

        assertEquals(BackupSerializer.CURRENT_SCHEMA_VERSION, restored.schemaVersion)
        assertEquals(1_735_361_500_000L, restored.exportedAt)
        assertEquals(1, restored.listCount)
        assertEquals(3, restored.itemCount)
        assertEquals(2, restored.catalogCount)

        val restoredList = restored.lists.first()
        assertEquals("Wocheneinkauf", restoredList.list.name)
        assertEquals(1_735_360_000_000L, restoredList.list.createdAt)
        assertEquals(1_735_361_000_000L, restoredList.list.updatedAt)

        val bananas = restoredList.items[0]
        assertEquals("Bananen", bananas.name)
        assertEquals(1.3, bananas.quantity, 0.0001)
        assertEquals(2.49, bananas.unitPrice!!, 0.0001)
        assertEquals(15.0, bananas.discountPercent, 0.0001)
        assertFalse(bananas.isChecked)
        assertTrue(bananas.isByWeight)
        assertEquals(1000.0, bananas.sortOrder, 0.0001)
        assertTrue(bananas.hasPreferredPosition)

        val deposit = restoredList.items[1]
        assertEquals("Flaschenpfand", deposit.name)
        assertEquals(-0.25, deposit.unitPrice!!, 0.0001)
        assertTrue(deposit.isChecked)
        assertFalse(deposit.hasPreferredPosition)

        val bread = restoredList.items[2]
        assertNull(bread.unitPrice)

        val catBananas = restored.catalogItems[0]
        assertEquals("bananen", catBananas.normalizedName)
        assertEquals(2.49, catBananas.lastUnitPrice!!, 0.0001)
        assertEquals(9, catBananas.usageCount)
        assertEquals(6, catBananas.purchaseCount)
        assertEquals(1000.0, catBananas.preferredPosition!!, 0.0001)

        val catDeposit = restored.catalogItems[1]
        assertEquals(-0.25, catDeposit.lastUnitPrice!!, 0.0001)
        assertNull(catDeposit.preferredPosition)
    }

    @Test
    fun invalidAndFutureSchemaBackupsThrowBackupFormatException() {
        val invalidInputs = listOf(
            "",
            "   ",
            "not valid json",
            """{"lists": []}""",
            """{"schemaVersion": 0, "lists": []}""",
            """{"schemaVersion": 99, "lists": [], "catalog": []}""",
            """{"schemaVersion": 1}"""
        )

        for (input in invalidInputs) {
            try {
                BackupSerializer.fromJson(input)
                fail("Expected BackupFormatException for input: $input")
            } catch (_: BackupFormatException) {
                // Expected
            }
        }
    }

    @Test
    fun duplicateCatalogEntriesAreDeduplicatedByNormalizedName() {
        val json = """
            {
              "app": "Täschchen",
              "schemaVersion": 1,
              "exportedAt": 1735361500000,
              "lists": [],
              "catalog": [
                {
                  "name": "Hafermilch",
                  "normalizedName": "hafermilch",
                  "lastUnitPrice": 1.39,
                  "usageCount": 2,
                  "purchaseCount": 1,
                  "preferredPosition": 500.0,
                  "lastUsedAt": 1000
                },
                {
                  "name": "Hafermilch",
                  "normalizedName": "HAFERMILCH",
                  "lastUnitPrice": 1.49,
                  "usageCount": 5,
                  "purchaseCount": 4,
                  "preferredPosition": null,
                  "lastUsedAt": 2000
                }
              ]
            }
        """.trimIndent()

        val parsed = BackupSerializer.fromJson(json)
        assertEquals(1, parsed.catalogCount)
        val milk = parsed.catalogItems.first()
        assertEquals("hafermilch", milk.normalizedName)
        assertEquals(1.49, milk.lastUnitPrice!!, 0.0001)
        assertEquals(5, milk.usageCount)
        assertEquals(4, milk.purchaseCount)
        assertEquals(500.0, milk.preferredPosition!!, 0.0001)
        assertEquals(2000L, milk.lastUsedAt)
    }

    @Test
    fun roundTripPreservesSavedListsAndImportsLegacyV1Backups() {
        val original = BackupData(
            schemaVersion = BackupSerializer.CURRENT_SCHEMA_VERSION,
            exportedAt = 1_735_362_000_000L,
            lists = emptyList(),
            catalogItems = emptyList(),
            savedLists = listOf(
                BackupSavedListEntry(
                    list = SavedListEntity(
                        id = 3L,
                        name = "Grillabend Vorlage",
                        savedAt = 1_735_361_900_000L
                    ),
                    items = listOf(
                        SavedListItemEntity(
                            id = 1L,
                            savedListId = 3L,
                            name = "Tomaten",
                            quantity = 0.8,
                            unitPrice = 3.99,
                            discountPercent = 10.0,
                            isChecked = false,
                            isByWeight = true,
                            sortOrder = 1000.0,
                            hasPreferredPosition = true,
                            createdAt = 1_735_361_800_000L
                        ),
                        SavedListItemEntity(
                            id = 2L,
                            savedListId = 3L,
                            name = "Pfand",
                            quantity = 2.0,
                            unitPrice = -0.25,
                            discountPercent = 0.0,
                            isChecked = true,
                            isByWeight = false,
                            sortOrder = 0.0,
                            hasPreferredPosition = false,
                            createdAt = 1_735_361_850_000L
                        )
                    )
                )
            )
        )

        val json = BackupSerializer.toJson(original)
        val restored = BackupSerializer.fromJson(json)

        assertEquals(1, restored.savedListCount)
        val restoredSaved = restored.savedLists.first()
        assertEquals("Grillabend Vorlage", restoredSaved.list.name)
        assertEquals(1_735_361_900_000L, restoredSaved.list.savedAt)
        assertEquals(2, restoredSaved.items.size)
        assertEquals("Tomaten", restoredSaved.items[0].name)
        assertEquals(0.8, restoredSaved.items[0].quantity, 0.0001)
        assertEquals(3.99, restoredSaved.items[0].unitPrice!!, 0.0001)
        assertEquals(10.0, restoredSaved.items[0].discountPercent, 0.0001)
        assertTrue(restoredSaved.items[0].isByWeight)
        assertEquals(-0.25, restoredSaved.items[1].unitPrice!!, 0.0001)
        assertTrue(restoredSaved.items[1].isChecked)

        // Legacy v1 backup JSON (without savedLists key) still imports cleanly
        val legacyV1 = """
            {
              "app": "Täschchen",
              "schemaVersion": 1,
              "exportedAt": 1735361500000,
              "lists": [],
              "catalog": []
            }
        """.trimIndent()
        val parsedV1 = BackupSerializer.fromJson(legacyV1)
        assertEquals(1, parsedV1.schemaVersion)
        assertEquals(0, parsedV1.savedListCount)
    }
}
