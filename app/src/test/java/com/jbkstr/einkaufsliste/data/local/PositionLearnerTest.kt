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

    @Test
    fun draggingNewItemBetweenTwoLearnedItemsLearnsMidpoint() {
        // Bananen (1000), Äpfel (new -> dragged between), Hafermilch (2000), Zucker (new -> stays at bottom)
        val reordered = listOf(
            item(1, "Bananen", 1000.0, true),
            item(2, "Äpfel", 0.0, false),
            item(3, "Hafermilch", 2000.0, true),
            item(4, "Zucker", 0.0, false)
        )

        val result = PositionLearner.computeAfterDrag(reordered, movedIndex = 1, normalizeName = ::norm)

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

        val result = PositionLearner.computeAfterDrag(reordered, movedIndex = 0, normalizeName = ::norm)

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

        val result = PositionLearner.computeAfterDrag(reordered, movedIndex = 0, normalizeName = ::norm)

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

        val result = PositionLearner.computeAfterDrag(reordered, movedIndex = 1, normalizeName = ::norm)

        assertTrue(result.updatedItems[0].hasPreferredPosition)
        assertTrue(result.updatedItems[1].hasPreferredPosition)
        assertTrue(result.updatedItems[0].sortOrder < result.updatedItems[1].sortOrder)
        // Spülmittel below remains unplaced
        assertFalse(result.updatedItems[2].hasPreferredPosition)
    }
}
