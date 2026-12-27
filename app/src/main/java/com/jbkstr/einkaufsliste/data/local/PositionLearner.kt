package com.jbkstr.einkaufsliste.data.local

import kotlin.math.abs

data class ReorderResult(
    val updatedItems: List<ShoppingItemEntity>,
    val learnedCatalogPositions: Map<String, Double>,
    val needsGlobalRebalance: Boolean
)

/**
 * Self-learning position algorithm for the user's personal supermarket aisle order.
 *
 * Core rules:
 * - Items without a learned position remain unplaced (hasPreferredPosition = false)
 *   and are always added at the bottom of the unchecked items.
 * - Whenever an item is reordered via drag & drop, it immediately learns its new
 *   relative position between neighboring placed items.
 * - Unplaced items sitting above the drop target are folded into the learned prefix
 *   so the visual order remains exact after drop with no unexpected jumps.
 * - Unplaced items below the drop target remain unplaced.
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

        // All items up to movedIndex plus any later items that already have a learned
        // position form the placed prefix.
        val lastPositionedAfter = reorderedUnchecked.indexOfLast { it.hasPreferredPosition }
        val activeEndIndex = maxOf(movedIndex, lastPositionedAfter)

        // Existing positions for [0..activeEndIndex], excluding the moved item itself
        // (which receives a fresh position relative to its neighbors).
        val newPositions = DoubleArray(activeEndIndex + 1) { Double.NaN }
        for (i in 0..activeEndIndex) {
            if (i != movedIndex && reorderedUnchecked[i].hasPreferredPosition) {
                newPositions[i] = reorderedUnchecked[i].sortOrder
            }
        }

        // Verify whether existing anchors in [0..activeEndIndex] remain strictly increasing.
        // If not (e.g., when two already-learned items swapped places), recalibrate the range cleanly.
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
            // First learned sequence ever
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
            // Fill gaps (including movedIndex and any unplaced items above it)
            // cleanly between surrounding left and right anchors.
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
                        // Placed before the first anchor (dragged to the top)
                        for (k in 0 until gapCount) {
                            newPositions[gapStart + k] = rightPos - STEP * (gapCount - k)
                        }
                    }
                    leftPos != null && rightPos == null -> {
                        // Placed after the last anchor (dragged downward)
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
                // Remains unplaced at the bottom of the unchecked items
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
