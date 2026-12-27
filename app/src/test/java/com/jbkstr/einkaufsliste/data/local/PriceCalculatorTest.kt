package com.jbkstr.einkaufsliste.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PriceCalculatorTest {

    @Test
    fun calculatesPositivePriceWithQuantityAndDiscount() {
        val total = PriceCalculator.calculateItemTotal(
            unitPrice = 2.00,
            quantity = 2.0,
            discountPercent = 10.0
        )
        assertEquals(3.60, total!!, 0.001)
    }

    @Test
    fun calculatesWeightBasedPriceWithDiscount() {
        val total = PriceCalculator.calculateItemTotal(
            unitPrice = 4.00, // €/kg
            quantity = 0.45,  // kg
            discountPercent = 10.0
        )
        assertEquals(1.62, total!!, 0.001)
    }

    @Test
    fun calculatesNegativePriceForDeposit() {
        val total = PriceCalculator.calculateItemTotal(
            unitPrice = -0.25,
            quantity = 4.0,
            discountPercent = 0.0
        )
        assertEquals(-1.00, total!!, 0.001)
    }

    @Test
    fun handlesNullPriceGracefully() {
        assertNull(PriceCalculator.calculateItemTotal(null, 3.0, 20.0))
    }

    @Test
    fun formatsAmountLabelForCountAndWeight() {
        assertNull(PriceCalculator.formatAmountLabel(1.0, isByWeight = false))
        assertEquals("4×", PriceCalculator.formatAmountLabel(4.0, isByWeight = false))
        assertEquals("1 kg", PriceCalculator.formatAmountLabel(1.0, isByWeight = true))
        assertEquals("0,45 kg", PriceCalculator.formatAmountLabel(0.45, isByWeight = true))
    }

    @Test
    fun calculatesSummaryAcrossCheckedUncheckedAndNegativeItems() {
        val items = listOf(
            ShoppingItemEntity(listId = 1, name = "Hafermilch", quantity = 2.0, unitPrice = 1.49, discountPercent = 0.0, isChecked = true),
            ShoppingItemEntity(listId = 1, name = "Flaschenpfand", quantity = 4.0, unitPrice = -0.25, discountPercent = 0.0, isChecked = true),
            ShoppingItemEntity(listId = 1, name = "Bananen", quantity = 0.5, unitPrice = 2.40, discountPercent = 0.0, isChecked = false, isByWeight = true),
            ShoppingItemEntity(listId = 1, name = "Nüsse", quantity = 1.0, unitPrice = 4.00, discountPercent = 25.0, isChecked = false),
            ShoppingItemEntity(listId = 1, name = "Ohne Preis", quantity = 1.0, unitPrice = null, discountPercent = 0.0, isChecked = false)
        )

        val summary = PriceCalculator.calculateSummary(items)
        assertEquals(4.20, summary.uncheckedTotal, 0.001)
        assertEquals(1.98, summary.checkedTotal, 0.001)
        assertEquals(6.18, summary.grandTotal, 0.001)
    }
}
