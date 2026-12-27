package com.jbkstr.einkaufsliste.data.local

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

data class PriceSummary(
    val uncheckedTotal: Double,
    val checkedTotal: Double,
    val grandTotal: Double
)

object PriceCalculator {

    private val germanLocale: Locale = Locale.GERMANY

    /**
     * Berechnet den Gesamtpreis eines Artikels:
     * (Einzelpreis oder KG-Preis) * (Menge oder Gewicht in kg) * (1 - Rabatt% / 100)
     * Unterstützt explizit negative Preise (z. B. Flaschenpfand oder Gutscheine).
     */
    fun calculateItemTotal(
        unitPrice: Double?,
        quantity: Double,
        discountPercent: Double
    ): Double? {
        if (unitPrice == null) return null
        val safeQuantity = quantity.coerceAtLeast(0.0)
        val clampedDiscount = discountPercent.coerceIn(0.0, 100.0)
        val raw = unitPrice * safeQuantity * (1.0 - clampedDiscount / 100.0)
        return roundToCents(raw)
    }

    fun calculateItemTotal(item: ShoppingItemEntity): Double? =
        calculateItemTotal(item.unitPrice, item.quantity, item.discountPercent)

    fun calculateSummary(items: List<ShoppingItemEntity>): PriceSummary {
        var unchecked = 0.0
        var checked = 0.0

        for (item in items) {
            val total = calculateItemTotal(item) ?: continue
            if (item.isChecked) {
                checked += total
            } else {
                unchecked += total
            }
        }

        val roundedUnchecked = roundToCents(unchecked)
        val roundedChecked = roundToCents(checked)
        val roundedGrand = roundToCents(roundedUnchecked + roundedChecked)
        return PriceSummary(
            uncheckedTotal = roundedUnchecked,
            checkedTotal = roundedChecked,
            grandTotal = roundedGrand
        )
    }

    fun roundToCents(value: Double): Double {
        val rounded = round(value * 100.0) / 100.0
        return if (abs(rounded) < 0.0001) 0.0 else rounded
    }

    fun formatEuro(amount: Double): String {
        val normalized = if (abs(amount) < 0.0001) 0.0 else amount
        val formatter = NumberFormat.getCurrencyInstance(germanLocale)
        return formatter.format(normalized)
    }

    fun formatQuantity(quantity: Double): String {
        val rounded = round(quantity * 1000.0) / 1000.0
        return if (abs(rounded - rounded.toLong().toDouble()) < 0.0001) {
            rounded.toLong().toString()
        } else {
            String.format(germanLocale, "%.3f", rounded).trimEnd('0').trimEnd(',')
        }
    }

    fun formatAmountLabel(quantity: Double, isByWeight: Boolean): String? {
        return if (isByWeight) {
            "${formatQuantity(quantity)} kg"
        } else if (abs(quantity - 1.0) > 0.001) {
            "${formatQuantity(quantity)}×"
        } else {
            null
        }
    }

    fun formatDiscount(discountPercent: Double): String {
        val rounded = round(discountPercent * 10.0) / 10.0
        return if (abs(rounded - rounded.toLong().toDouble()) < 0.01) {
            "-${rounded.toLong()}%"
        } else {
            "-${String.format(germanLocale, "%.1f", rounded)}%"
        }
    }

    fun parseGermanDecimal(input: String): Double? {
        val cleaned = input.trim().replace("€", "").replace("kg", "").replace(" ", "").replace(",", ".")
        if (cleaned.isEmpty() || cleaned == "-" || cleaned == "+") return null
        return cleaned.toDoubleOrNull()
    }
}
