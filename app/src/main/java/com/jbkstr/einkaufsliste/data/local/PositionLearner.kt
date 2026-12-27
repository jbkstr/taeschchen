package com.jbkstr.einkaufsliste.data.local

import kotlin.math.abs

data class ReorderResult(
    val updatedItems: List<ShoppingItemEntity>,
    val learnedCatalogPositions: Map<String, Double>,
    val needsGlobalRebalance: Boolean
)

/**
 * Selbstlernender Positions-Algorithmus für den persönlichen Supermarkt-Laufweg.
 *
 * Grundregeln:
 * - Elemente ohne gelernte Position bleiben unplatziert (hasPreferredPosition = false)
 *   und landen beim Hinzufügen immer ganz unten bei den nicht markierten Artikeln.
 * - Sobald ein Artikel per Drag & Drop verschoben wird, lernt er direkt seine neue
 *   relative Position zwischen den benachbarten platzierten Artikeln.
 * - Stehen oberhalb der Ablagestelle noch unplatzierte Artikel, werden diese mit in
 *   die gelernte Reihenfolge aufgenommen, sodass die visuelle Reihenfolge nach dem
 *   Loslassen exakt erhalten bleibt und nichts unerwartet wegspringt.
 * - Unplatzierte Artikel unterhalb der Ablagestelle bleiben unplatziert.
 */
object PositionLearner {

    const val STEP = 1000.0
    private const val MIN_GAP = 0.01

    fun computeAfterDrag(
        reorderedUnchecked: List<ShoppingItemEntity>,
        movedIndex: Int,
        normalizeName: (String) -> String
    ): ReorderResult {
        if (reorderedUnchecked.isEmpty() || movedIndex !in reorderedUnchecked.indices) {
            return ReorderResult(
                updatedItems = reorderedUnchecked,
                learnedCatalogPositions = emptyMap(),
                needsGlobalRebalance = false
            )
        }

        // Alle Elemente bis einschließlich movedIndex sowie alle Elemente danach,
        // die bereits eine gelernte Position besitzen, bilden den platzierten Präfix.
        val lastPositionedAfter = reorderedUnchecked.indexOfLast { it.hasPreferredPosition }
        val activeEndIndex = maxOf(movedIndex, lastPositionedAfter)

        // Bestehende Positionen der Elemente in [0..activeEndIndex], außer dem verschobenen Element selbst
        // (es bekommt seine neue Position relativ zu den Nachbarn).
        val newPositions = DoubleArray(activeEndIndex + 1) { Double.NaN }
        for (i in 0..activeEndIndex) {
            if (i != movedIndex && reorderedUnchecked[i].hasPreferredPosition) {
                newPositions[i] = reorderedUnchecked[i].sortOrder
            }
        }

        // Prüfen, ob bestehende Anker in [0..activeEndIndex] noch streng monoton steigen.
        // Falls nicht (z. B. wenn zwei bereits gelernte Elemente umgedreht wurden), kalibrieren wir
        // den betroffenen Bereich sauber zwischen den äußeren Grenzen neu.
        val anchorIndices = (0..activeEndIndex).filter { !newPositions[it].isNaN() }
        var anchorsMonotonic = true
        for (k in 1 until anchorIndices.size) {
            if (newPositions[anchorIndices[k]] <= newPositions[anchorIndices[k - 1]]) {
                anchorsMonotonic = false
                break
            }
        }

        var needsRebalance = false

        if (anchorIndices.isEmpty()) {
            // Erster gelernter Abschnitt überhaupt
            for (i in 0..activeEndIndex) {
                newPositions[i] = (i + 1) * STEP
            }
        } else if (!anchorsMonotonic) {
            val minAnchor = anchorIndices.minOf { newPositions[it] }
            for (i in 0..activeEndIndex) {
                newPositions[i] = minAnchor + i * STEP
            }
            needsRebalance = true
        } else {
            // Fülle Lücken (inkl. movedIndex und evtl. unplatzierte Elemente oberhalb von movedIndex)
            // sauber zwischen den jeweiligen linken und rechten Ankern.
            var cursor = 0
            while (cursor <= activeEndIndex) {
                if (!newPositions[cursor].isNaN()) {
                    cursor++
                    continue
                }
                val gapStart = cursor
                while (cursor <= activeEndIndex && newPositions[cursor].isNaN()) {
                    cursor++
                }
                val gapEnd = cursor - 1
                val gapCount = gapEnd - gapStart + 1

                val leftPos = if (gapStart > 0) newPositions[gapStart - 1] else null
                val rightPos = if (gapEnd < activeEndIndex) newPositions[gapEnd + 1] else null

                when {
                    leftPos != null && rightPos != null -> {
                        val span = rightPos - leftPos
                        val step = span / (gapCount + 1)
                        if (abs(step) < MIN_GAP) {
                            needsRebalance = true
                        }
                        for (k in 0 until gapCount) {
                            newPositions[gapStart + k] = leftPos + step * (k + 1)
                        }
                    }
                    leftPos == null && rightPos != null -> {
                        // Vor dem ersten Anker (ganz nach oben gezogen)
                        for (k in 0 until gapCount) {
                            newPositions[gapStart + k] = rightPos - STEP * (gapCount - k)
                        }
                    }
                    leftPos != null && rightPos == null -> {
                        // Hinter dem letzten Anker (nach unten gezogen)
                        for (k in 0 until gapCount) {
                            newPositions[gapStart + k] = leftPos + STEP * (k + 1)
                        }
                    }
                    else -> {
                        for (k in 0 until gapCount) {
                            newPositions[gapStart + k] = (k + 1) * STEP
                        }
                    }
                }
            }
        }

        val learnedMap = linkedMapOf<String, Double>()
        val updated = reorderedUnchecked.mapIndexed { index, item ->
            if (index <= activeEndIndex) {
                val pos = newPositions[index]
                learnedMap[normalizeName(item.name)] = pos
                item.copy(
                    sortOrder = pos,
                    hasPreferredPosition = true
                )
            } else {
                // Bleibt unplatziert ganz unten bei den nicht markierten
                item.copy(
                    sortOrder = 0.0,
                    hasPreferredPosition = false
                )
            }
        }

        return ReorderResult(
            updatedItems = updated,
            learnedCatalogPositions = learnedMap,
            needsGlobalRebalance = needsRebalance
        )
    }
}
