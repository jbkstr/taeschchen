package com.jbkstr.einkaufsliste.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class PositionLearnerTest {

    private fun norm(s: String) = s.trim().lowercase(Locale.GERMANY)

    private fun item(
        id: Long,
        name: String,
        sortOrder: Double = 0.0,
        hasPos: Boolean = false
    ) = ShoppingItemEntity(
        id = id,
        listId = 1L,
        name = name,
        sortOrder = sortOrder,
        hasPreferredPosition = hasPos
    )

    /** By default, the catalog knows exactly the positions stored in the list. */
    private fun computeAfterDrag(
        reordered: List<ShoppingItemEntity>,
        movedIndex: Int,
        catalogPositions: Map<String, Double> = reordered
            .filter { it.hasPreferredPosition }
            .associate { norm(it.name) to it.sortOrder }
    ) = PositionLearner.computeAfterDrag(reordered, movedIndex, catalogPositions, ::norm)

    @Test
    fun draggingNewItemBetweenTwoLearnedItemsLearnsMidpoint() {
        // Bananen (1000), Äpfel (new -> dragged between), Hafermilch (2000), Zucker (new -> stays at bottom)
        val reordered = listOf(
            item(1, "Bananen", 1000.0, true),
            item(2, "Äpfel", 0.0, false),
            item(3, "Hafermilch", 2000.0, true),
            item(4, "Zucker", 0.0, false)
        )

        val result = computeAfterDrag(reordered, movedIndex = 1)

        assertEquals(1000.0, result.updatedItems[0].sortOrder, 0.001)
        assertEquals(1500.0, result.updatedItems[1].sortOrder, 0.001)
        assertTrue(result.updatedItems[1].hasPreferredPosition)
        assertEquals(2000.0, result.updatedItems[2].sortOrder, 0.001)

        // Zucker below the drop target remains unplaced
        assertFalse(result.updatedItems[3].hasPreferredPosition)
        assertFalse(result.learnedCatalogPositions.containsKey("zucker"))
        assertEquals(1500.0, result.learnedCatalogPositions["äpfel"]!!, 0.001)
    }

    @Test
    fun draggingItemToTopPlacesItBeforeFirstLearnedItem() {
        val reordered = listOf(
            item(1, "Gurke", 0.0, false),
            item(2, "Bananen", 1000.0, true),
            item(3, "Hafermilch", 2000.0, true)
        )

        val result = computeAfterDrag(reordered, movedIndex = 0)

        assertTrue(result.updatedItems[0].sortOrder < result.updatedItems[1].sortOrder)
        assertEquals(0.0, result.updatedItems[0].sortOrder, 0.001)
        assertTrue(result.updatedItems[0].hasPreferredPosition)
    }

    @Test
    fun draggingLearnedItemPastAnotherLearnedItemUpdatesOrderImmediately() {
        // User drags Spülmittel (3000) ahead of Bananen (1000)
        val reordered = listOf(
            item(3, "Spülmittel", 3000.0, true),
            item(1, "Bananen", 1000.0, true),
            item(2, "Hafermilch", 2000.0, true)
        )

        val result = computeAfterDrag(reordered, movedIndex = 0)

        assertTrue(result.updatedItems[0].sortOrder < result.updatedItems[1].sortOrder)
        assertTrue(result.updatedItems[1].sortOrder < result.updatedItems[2].sortOrder)
        assertEquals(0.0, result.learnedCatalogPositions["spülmittel"]!!, 0.001)
    }

    @Test
    fun draggingInBrandNewListKeepsVisualOrderAndLeavesItemsBelowUnplaced() {
        // Brand new list with no learned positions: Gurke dragged right below Bananen
        val reordered = listOf(
            item(1, "Bananen", 0.0, false),
            item(2, "Gurke", 0.0, false),
            item(3, "Spülmittel", 0.0, false)
        )

        val result = computeAfterDrag(reordered, movedIndex = 1)

        assertTrue(result.updatedItems[0].hasPreferredPosition)
        assertTrue(result.updatedItems[1].hasPreferredPosition)
        assertTrue(result.updatedItems[0].sortOrder < result.updatedItems[1].sortOrder)
        // Spülmittel below remains unplaced
        assertFalse(result.updatedItems[2].hasPreferredPosition)
    }

    @Test
    fun onlyDraggedItemIsLearnedWhenListPositionsAreOutdated() {
        // The list still stores Spülmittel at 3000, but the catalog has learned 0 since
        val reordered = listOf(
            item(1, "Bananen", 1000.0, true),
            item(4, "Zucker", 4000.0, true),
            item(2, "Hafermilch", 2000.0, true),
            item(3, "Spülmittel", 3000.0, true)
        )
        val catalog = mapOf(
            "spülmittel" to 0.0,
            "bananen" to 1000.0,
            "hafermilch" to 2000.0,
            "zucker" to 4000.0
        )

        val result = computeAfterDrag(reordered, movedIndex = 1, catalogPositions = catalog)

        assertEquals(mapOf("zucker" to 1500.0), result.learnedCatalogPositions)
        val sortOrders = result.updatedItems.map { it.sortOrder }
        assertEquals(sortOrders.sorted(), sortOrders)
        assertEquals(sortOrders.size, sortOrders.distinct().size)
    }

    @Test
    fun draggedItemKeepsCatalogPositionThatAlreadyFitsTheDropTarget() {
        // Only Bananen is known; dragging it below a new item must not reset it to the start
        val reordered = listOf(
            item(2, "Gurke", 0.0, false),
            item(1, "Bananen", 5000.0, true)
        )

        val result = computeAfterDrag(reordered, movedIndex = 1)

        assertEquals(mapOf("gurke" to 4000.0), result.learnedCatalogPositions)
        assertEquals(listOf(4000.0, 5000.0), result.updatedItems.map { it.sortOrder })
    }

    @Test
    fun draggingBetweenItemsWithEqualPositionsSeparatesThemWithoutPassingOthers() {
        val reordered = listOf(
            item(1, "Bananen", 1000.0, true),
            item(3, "Gurke", 0.0, false),
            item(2, "Hafermilch", 1000.0, true)
        )
        val catalog = mapOf("bananen" to 1000.0, "hafermilch" to 1000.0, "zucker" to 1300.0)

        val result = computeAfterDrag(reordered, movedIndex = 1, catalogPositions = catalog)

        assertEquals(1100.0, result.learnedCatalogPositions["gurke"]!!, 0.001)
        assertEquals(1200.0, result.learnedCatalogPositions["hafermilch"]!!, 0.001)
        assertFalse(result.learnedCatalogPositions.containsKey("bananen"))
    }
}
