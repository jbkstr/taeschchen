package com.jbkstr.einkaufsliste.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.jbkstr.einkaufsliste.data.backup.BackupImportMode
import com.jbkstr.einkaufsliste.data.local.AppDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

    @Test
    fun bulkListActionsMarkUnmarkClearPricesDeleteAndUndo() = runBlocking {
        val listId = repository.createList("Wocheneinkauf")
        repository.addOrIncrementItemInList(listId, "Äpfel", unitPrice = 2.49)
        repository.addOrIncrementItemInList(listId, "Brot", unitPrice = 3.20)
        repository.addOrIncrementItemInList(listId, "Milch", unitPrice = 1.39)

        val initial = repository.observeItemsForList(listId).first()
        repository.setItemChecked(initial.first { it.name == "Äpfel" }, true)

        // Mark all items checked — only Brot & Milch transition from unchecked to checked
        val markedChanged = repository.setAllItemsChecked(listId, true)
        assertEquals(2, markedChanged.size)
        assertTrue(repository.observeItemsForList(listId).first().all { it.isChecked })

        // Undo mark-all restores Brot & Milch to unchecked while keeping Äpfel checked
        repository.restoreItemsCheckedState(listId, markedChanged)
        val afterUndoMark = repository.observeItemsForList(listId).first()
        assertTrue(afterUndoMark.first { it.name == "Äpfel" }.isChecked)
        assertFalse(afterUndoMark.first { it.name == "Brot" }.isChecked)
        assertFalse(afterUndoMark.first { it.name == "Milch" }.isChecked)

        // Uncheck all items & verify Undo
        val unmarkedChanged = repository.setAllItemsChecked(listId, false)
        assertEquals(1, unmarkedChanged.size)
        assertTrue(repository.observeItemsForList(listId).first().none { it.isChecked })
        repository.restoreItemsCheckedState(listId, unmarkedChanged)
        assertTrue(repository.observeItemsForList(listId).first().first { it.name == "Äpfel" }.isChecked)

        // Clear all prices on list (catalog keeps lastUnitPrice) & Undo
        val clearedPrices = repository.clearAllPricesInList(listId)
        assertEquals(3, clearedPrices.size)
        assertTrue(repository.observeItemsForList(listId).first().all { it.unitPrice == null })
        val catalogApples = repository.observeCatalogRecent().first().first { it.name == "Äpfel" }
        assertEquals(2.49, catalogApples.lastUnitPrice!!, 0.0001)

        repository.restoreItemPrices(listId, clearedPrices)
        assertEquals(
            2.49,
            repository.observeItemsForList(listId).first().first { it.name == "Äpfel" }.unitPrice!!,
            0.0001
        )

        // Delete all items on list & Undo
        val deletedItems = repository.deleteAllItemsInList(listId)
        assertEquals(3, deletedItems.size)
        assertTrue(repository.observeItemsForList(listId).first().isEmpty())

        repository.restoreItems(listId, deletedItems)
        assertEquals(3, repository.observeItemsForList(listId).first().size)
    }

    @Test
    fun savedListsCanBeSavedRenamedLoadedDeletedAndIncludedInBackups() = runBlocking {
        val listId = repository.createList("Standard-Einkauf")
        repository.addOrIncrementItemInList(
            listId = listId,
            name = "Bananen",
            unitPrice = 2.49,
            discountPercent = 15.0,
            isByWeight = true
        )
        repository.addOrIncrementItemInList(listId = listId, name = "Hafermilch", unitPrice = 1.49)
        val firstItem = repository.observeItemsForList(listId).first().first { it.name == "Bananen" }
        repository.setItemChecked(firstItem, true)

        val savedId = repository.saveListSnapshot(listId, "Standard-Einkauf")
        repository.renameSavedList(savedId, "Wochenvorlage")

        val savedLists = repository.observeSavedListsWithItems().first()
        assertEquals(1, savedLists.size)
        assertEquals("Wochenvorlage", savedLists.first().list.name)
        assertEquals(2, savedLists.first().items.size)

        // Loading saved list creates a fresh active list with unchecked items and intact prices
        val loadedListId = repository.createShoppingListFromSaved(savedId)!!
        val loadedItems = repository.observeItemsForList(loadedListId).first()
        assertEquals(2, loadedItems.size)
        assertTrue(loadedItems.none { it.isChecked })
        val loadedBananas = loadedItems.first { it.name == "Bananen" }
        assertEquals(2.49, loadedBananas.unitPrice!!, 0.0001)
        assertEquals(15.0, loadedBananas.discountPercent, 0.0001)
        assertTrue(loadedBananas.isByWeight)

        // Export & restore into a new DB (REPLACE and MERGE)
        val json = repository.exportBackupJson()
        val restoredDb = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
        try {
            val restoredRepo = ShoppingRepository(restoredDb.shoppingDao())
            val localList = restoredRepo.createList("Lokal")
            restoredRepo.addOrIncrementItemInList(localList, "Salz")
            restoredRepo.saveListSnapshot(localList, "Lokale Vorlage")

            // MERGE keeps existing saved list and adds imported saved list without duplicating on re-import
            restoredRepo.importBackupJson(json, BackupImportMode.MERGE)
            restoredRepo.importBackupJson(json, BackupImportMode.MERGE)
            val mergedSaved = restoredRepo.observeSavedListsWithItems().first()
            assertEquals(2, mergedSaved.size)
            assertTrue(mergedSaved.any { it.list.name == "Lokale Vorlage" })
            assertTrue(mergedSaved.any { it.list.name == "Wochenvorlage" })

            // REPLACE replaces all saved lists with only those from backup
            restoredRepo.importBackupJson(json, BackupImportMode.REPLACE)
            val replacedSaved = restoredRepo.observeSavedListsWithItems().first()
            assertEquals(1, replacedSaved.size)
            assertEquals("Wochenvorlage", replacedSaved.first().list.name)
            assertEquals(2, replacedSaved.first().items.size)
        } finally {
            restoredDb.close()
        }

        // Delete saved list
        repository.deleteSavedList(savedId)
        assertTrue(repository.observeSavedListsWithItems().first().isEmpty())
        assertNull(repository.createShoppingListFromSaved(savedId))
    }

    @Test
    fun reorderingInOlderListKeepsOrderLearnedLaterInAnotherList() = runBlocking {
        val older = repository.createList("Ältere Liste")
        listOf("Bananen", "Hafermilch", "Spülmittel", "Zucker").forEach {
            repository.addOrIncrementItemInList(older, it)
        }
        reorder(older, listOf("Bananen", "Hafermilch", "Spülmittel", "Zucker"), moved = "Zucker")

        // A newer list teaches the app that Spülmittel comes first
        val newer = repository.createList("Neuere Liste")
        listOf("Bananen", "Hafermilch", "Spülmittel").forEach {
            repository.addOrIncrementItemInList(newer, it)
        }
        reorder(newer, listOf("Spülmittel", "Bananen", "Hafermilch"), moved = "Spülmittel")

        // Moving only Zucker in the older list must not bring back the old Spülmittel position
        val droppedOrder = listOf("Bananen", "Zucker", "Hafermilch", "Spülmittel")
        reorder(older, droppedOrder, moved = "Zucker")

        assertEquals(droppedOrder, repository.observeItemsForList(older).first().map { it.name })
        assertEquals(
            listOf("Spülmittel", "Bananen", "Zucker", "Hafermilch"),
            learnedOrder("Zucker", "Hafermilch", "Spülmittel", "Bananen")
        )
    }

    @Test
    fun movingItemBetweenOutdatedNeighborsLearnsPositionRightAfterTheUpperOne() = runBlocking {
        val older = repository.createList("Ältere Liste")
        listOf("Bananen", "Hafermilch", "Spülmittel", "Zucker").forEach {
            repository.addOrIncrementItemInList(older, it)
        }
        reorder(older, listOf("Bananen", "Hafermilch", "Spülmittel", "Zucker"), moved = "Zucker")

        val newer = repository.createList("Neuere Liste")
        listOf("Bananen", "Hafermilch", "Spülmittel").forEach {
            repository.addOrIncrementItemInList(newer, it)
        }
        reorder(newer, listOf("Spülmittel", "Bananen", "Hafermilch"), moved = "Spülmittel")

        // Hafermilch and Spülmittel have swapped globally, so Zucker cannot sit between them there
        val droppedOrder = listOf("Bananen", "Hafermilch", "Zucker", "Spülmittel")
        reorder(older, droppedOrder, moved = "Zucker")

        assertEquals(droppedOrder, repository.observeItemsForList(older).first().map { it.name })
        assertEquals(
            listOf("Spülmittel", "Bananen", "Hafermilch", "Zucker"),
            learnedOrder("Zucker", "Hafermilch", "Spülmittel", "Bananen")
        )
    }

    /** Drops [moved] so that the unchecked items of the list end up in the given order. */
    private suspend fun reorder(listId: Long, names: List<String>, moved: String) {
        val byName = repository.observeItemsForList(listId).first().associateBy { it.name }
        repository.persistReorderedUncheckedItems(
            listId,
            names.map { byName.getValue(it) },
            movedIndex = names.indexOf(moved)
        )
    }

    /** Returns the order in which a brand-new list shows the given items. */
    private suspend fun learnedOrder(vararg names: String): List<String> {
        val listId = repository.createList("Kontrolle")
        names.forEach { repository.addOrIncrementItemInList(listId, it) }
        return repository.observeItemsForList(listId).first().map { it.name }
    }
}
