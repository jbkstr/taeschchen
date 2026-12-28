package com.jbkstr.einkaufsliste.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.jbkstr.einkaufsliste.data.backup.BackupImportMode
import com.jbkstr.einkaufsliste.data.local.AppDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Integrity tests for the real in-memory Room database and ShoppingRepository:
 * - Self-learning sort priority (learned -> unplaced -> checked)
 * - Real purchase frequency tracking (purchaseCount) for the "Häufig" tab
 * - 0.1 kg step increments/decrements for weight-based items
 * - Chronological ordering in the "Aktuell" tab
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShoppingRepositoryIntegrityTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: ShoppingRepository

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
        repository = ShoppingRepository(db.shoppingDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun learnedOrderAppliesToNewListsAndUnplacedItemsStayAtBottomOfUnchecked() = runBlocking {
        val list1 = repository.createList("Test 1")
        repository.addOrIncrementItemInList(list1, "Spülmittel")
        repository.addOrIncrementItemInList(list1, "Bananen")
        repository.addOrIncrementItemInList(list1, "Hafermilch")

        val initial = repository.observeItemsForList(list1).first()
        // Target aisle order: Bananen -> Hafermilch -> Spülmittel
        val byName = initial.associateBy { it.name }
        val targetOrder = listOf(byName["Bananen"]!!, byName["Hafermilch"]!!, byName["Spülmittel"]!!)
        repository.persistReorderedUncheckedItems(list1, targetOrder, movedIndex = 2)

        // New list in mixed order + a brand new item without a learned position
        val list2 = repository.createList("Test 2")
        repository.addOrIncrementItemInList(list2, "Spülmittel")
        repository.addOrIncrementItemInList(list2, "Zucker") // new, unplaced
        repository.addOrIncrementItemInList(list2, "Bananen")
        repository.addOrIncrementItemInList(list2, "Hafermilch")

        val sorted = repository.observeItemsForList(list2).first()
        assertEquals(
            listOf("Bananen", "Hafermilch", "Spülmittel", "Zucker"),
            sorted.map { it.name }
        )

        // Checking off moves Bananen to the very bottom (below unplaced items)
        repository.setItemChecked(sorted.first(), true)
        val afterCheck = repository.observeItemsForList(list2).first()
        assertEquals(
            listOf("Hafermilch", "Spülmittel", "Zucker", "Bananen"),
            afterCheck.map { it.name }
        )
    }

    @Test
    fun purchaseCountDrivesFrequentTabSorting() = runBlocking {
        val listId = repository.createList("Einkauf")
        repository.addOrIncrementItemInList(listId, "Äpfel")
        repository.addOrIncrementItemInList(listId, "Hafermilch")

        val items = repository.observeItemsForList(listId).first()
        val milk = items.first { it.name == "Hafermilch" }

        // Mark as purchased twice across two shopping cycles
        repository.setItemChecked(milk, true)
        val list2 = repository.createList("Einkauf 2")
        repository.addOrIncrementItemInList(list2, "Hafermilch")
        val milk2 = repository.observeItemsForList(list2).first().first()
        repository.setItemChecked(milk2, true)

        val frequent = repository.observeCatalogFrequent().first()
        assertEquals("Hafermilch", frequent.first().name)
        assertEquals(2, frequent.first().purchaseCount)
    }

    @Test
    fun weightItemsStepInZeroPointOneKgIncrements() = runBlocking {
        val listId = repository.createList("Obst")
        repository.addOrIncrementItemInList(listId, "Bananen", unitPrice = 2.49, isByWeight = true)

        repository.addOrIncrementItemInList(listId, "Bananen")
        var item = repository.observeItemsForList(listId).first().first()
        assertEquals(1.1, item.quantity, 0.0001)

        repository.decrementItemInList(listId, "Bananen")
        repository.decrementItemInList(listId, "Bananen")
        item = repository.observeItemsForList(listId).first().first()
        assertEquals(0.9, item.quantity, 0.0001)
    }

    @Test
    fun recentTabStoresEveryEntryInChronologicalOrder() = runBlocking {
        val listId = repository.createList("Chronologie")
        repository.addOrIncrementItemInList(listId, "Erster")
        Thread.sleep(5)
        repository.addOrIncrementItemInList(listId, "Zweiter")
        Thread.sleep(5)
        repository.addOrIncrementItemInList(listId, "Dritter")

        val recent = repository.observeCatalogRecent().first()
        assertTrue(recent.size >= 3)
        assertEquals(listOf("Dritter", "Zweiter", "Erster"), recent.take(3).map { it.name })
    }

    @Test
    fun backupExportAndReplaceRestoresListsItemsCatalogPricesAndLearnedPositions() = runBlocking {
        val list1 = repository.createList("Rewe")
        repository.addOrIncrementItemInList(list1, "Spülmittel", unitPrice = 1.99)
        Thread.sleep(5)
        repository.addOrIncrementItemInList(list1, "Bananen", unitPrice = 2.49, discountPercent = 10.0, isByWeight = true)
        Thread.sleep(5)
        repository.addOrIncrementItemInList(list1, "Flaschenpfand", unitPrice = -0.25)

        val initial = repository.observeItemsForList(list1).first()
        val byName = initial.associateBy { it.name }
        val targetOrder = listOf(byName["Bananen"]!!, byName["Flaschenpfand"]!!, byName["Spülmittel"]!!)
        repository.persistReorderedUncheckedItems(list1, targetOrder, movedIndex = 2)

        // Check off Bananen to build purchaseCount for "Häufig"
        val afterReorder = repository.observeItemsForList(list1).first()
        repository.setItemChecked(afterReorder.first { it.name == "Bananen" }, true)

        val json = repository.exportBackupJson()

        // Import into a brand-new database (simulating restore on a new device)
        val restoredDb = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
        try {
            val restoredRepo = ShoppingRepository(restoredDb.shoppingDao())
            val oldList = restoredRepo.createList("Altbestand")
            restoredRepo.addOrIncrementItemInList(oldList, "Wird ersetzt")

            restoredRepo.importBackupJson(json, BackupImportMode.REPLACE)

            val summaries = restoredRepo.observeListSummaries().first()
            assertEquals(1, summaries.size)
            assertEquals("Rewe", summaries.first().name)
            assertEquals(3, summaries.first().totalCount)
            assertEquals(1, summaries.first().checkedCount)

            val restoredItems = restoredRepo.observeItemsForList(summaries.first().id).first()
            assertEquals(listOf("Flaschenpfand", "Spülmittel", "Bananen"), restoredItems.map { it.name })
            val deposit = restoredItems.first { it.name == "Flaschenpfand" }
            assertEquals(-0.25, deposit.unitPrice!!, 0.0001)
            val bananas = restoredItems.first { it.name == "Bananen" }
            assertEquals(2.49, bananas.unitPrice!!, 0.0001)
            assertEquals(10.0, bananas.discountPercent, 0.0001)
            assertTrue(bananas.isByWeight)
            assertTrue(bananas.isChecked)

            // Verify "Häufig" tab and "Aktuell" tab
            val frequent = restoredRepo.observeCatalogFrequent().first()
            assertEquals("Bananen", frequent.first().name)
            assertEquals(1, frequent.first().purchaseCount)

            val recent = restoredRepo.observeCatalogRecent().first()
            assertEquals(3, recent.size)

            // Verify learned supermarket aisle order applies to new lists after import
            val newList = restoredRepo.createList("Neuer Einkauf")
            restoredRepo.addOrIncrementItemInList(newList, "Spülmittel")
            restoredRepo.addOrIncrementItemInList(newList, "Zucker")
            restoredRepo.addOrIncrementItemInList(newList, "Bananen")
            val newListItems = restoredRepo.observeItemsForList(newList).first()
            assertEquals(listOf("Bananen", "Spülmittel", "Zucker"), newListItems.map { it.name })
        } finally {
            restoredDb.close()
        }
    }

    @Test
    fun backupImportMergePreservesExistingListsAndMergesCatalog() = runBlocking {
        val list1 = repository.createList("Backup-Liste")
        repository.addOrIncrementItemInList(list1, "Hafermilch", unitPrice = 1.49)
        val milk = repository.observeItemsForList(list1).first().first()
        repository.setItemChecked(milk, true)
        repository.persistReorderedUncheckedItems(
            list1,
            listOf(milk.copy(isChecked = false)),
            movedIndex = 0
        )

        val json = repository.exportBackupJson()

        val targetDb = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
        try {
            val targetRepo = ShoppingRepository(targetDb.shoppingDao())
            val existingList = targetRepo.createList("Vorhandene Liste")
            targetRepo.addOrIncrementItemInList(existingList, "Hafermilch", unitPrice = 1.29)

            targetRepo.importBackupJson(json, BackupImportMode.MERGE)

            val summaries = targetRepo.observeListSummaries().first()
            assertEquals(2, summaries.size)
            assertTrue(summaries.any { it.name == "Vorhandene Liste" })
            assertTrue(summaries.any { it.name == "Backup-Liste" })

            val frequent = targetRepo.observeCatalogFrequent().first()
            assertEquals(1, frequent.size)
            assertEquals("Hafermilch", frequent.first().name)
            assertEquals(1, frequent.first().purchaseCount)
            assertTrue(frequent.first().preferredPosition != null)
        } finally {
            targetDb.close()
        }
    }
}
