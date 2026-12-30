package com.jbkstr.einkaufsliste.data.local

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
 * - Only the dragged item and items the catalog does not know yet are learned. All other
 *   items keep their catalog position, because the positions stored in an older list may
 *   be outdated by what the app has learned in another list since.
 * - Unplaced items sitting above the drop target are folded into the learned prefix
 *   so the visual order remains exact after drop with no unexpected jumps.
 * - Unplaced items below the drop target remain unplaced.
 */
object PositionLearner {

    const val STEP = 1000.0
    private const val MIN_GAP = 0.01

    /**
     * @param catalogPositions the current global positions, keyed by normalized item name.
     */
    fun computeAfterDrag(
        reorderedUnchecked: List<ShoppingItemEntity>,
        movedIndex: Int,
        catalogPositions: Map<String, Double>,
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
        val placed = reorderedUnchecked.subList(0, activeEndIndex + 1)
        val names = placed.map { normalizeName(it.name) }

        val globalPositions = catalogAnchors(names, movedIndex, catalogPositions)
        val needsRebalance = fillGaps(globalPositions) { left ->
            catalogPositions.filterKeys { it != names[movedIndex] }
                .values.filter { it > left }.minOrNull()
        }

        // The dragged item comes first so it wins if its name appears twice in the list
        val learnedMap = linkedMapOf(names[movedIndex] to globalPositions[movedIndex])
        names.forEachIndexed { index, name -> learnedMap.putIfAbsent(name, globalPositions[index]) }
        learnedMap.entries.removeAll { (name, position) -> catalogPositions[name] == position }

        // The list adopts the global positions unless it shows an order that differs from the
        // global one. Then it keeps its own positions so nothing jumps after the drop.
        val listPositions = if (globalPositions.isStrictlyIncreasing()) {
            globalPositions
        } else {
            listOnlyPositions(placed, movedIndex)
        }

        val updated = reorderedUnchecked.mapIndexed { index, item ->
            if (index <= activeEndIndex) {
                item.copy(
                    sortOrder = listPositions[index],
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

    /** Catalog positions of the given items, with NaN for each item that has to be learned. */
    private fun catalogAnchors(
        names: List<String>,
        movedIndex: Int,
        catalogPositions: Map<String, Double>
    ): DoubleArray {
        val movedName = names[movedIndex]
        val positions = DoubleArray(names.size) { index ->
            if (names[index] == movedName) Double.NaN else catalogPositions[names[index]] ?: Double.NaN
        }

        // Keep the global position of the dragged item if it already fits the drop target.
        val current = catalogPositions[movedName]
        if (current != null) {
            val left = positions.take(movedIndex).lastOrNull { !it.isNaN() }
            val right = positions.drop(movedIndex + 1).firstOrNull { !it.isNaN() }
            if ((left == null || left < current) && (right == null || current < right)) {
                positions[movedIndex] = current
            }
        }
        return positions
    }

    /** Positions that only describe the order shown in this list. */
    private fun listOnlyPositions(
        placed: List<ShoppingItemEntity>,
        movedIndex: Int
    ): DoubleArray {
        val positions = DoubleArray(placed.size) { index ->
            val item = placed[index]
            if (index != movedIndex && item.hasPreferredPosition) item.sortOrder else Double.NaN
        }
        fillGaps(positions) { null }
        return if (positions.isStrictlyIncreasing()) {
            positions
        } else {
            DoubleArray(placed.size) { (it + 1) * STEP }
        }
    }

    /**
     * Fills every NaN run between its surrounding anchors and returns true if a gap became so
     * small that the positions should be renumbered.
     *
     * If the anchors are not in ascending order, the run goes right after the left one, before
     * the position given by [nextAfter]. Anchors that share the left one's position have no
     * learned order yet, so they are spread out together with the run.
     */
    private fun fillGaps(positions: DoubleArray, nextAfter: (Double) -> Double?): Boolean {
        var tooTight = false
        var cursor = 0
        while (cursor < positions.size) {
            if (!positions[cursor].isNaN()) {
                cursor++
                continue
            }
            val gapStart = cursor
            val left = positions.getOrNull(gapStart - 1)
            var hasTie = false
            while (cursor < positions.size && (positions[cursor].isNaN() || positions[cursor] == left)) {
                if (positions[cursor] == left) hasTie = true
                cursor++
            }
            val gapCount = cursor - gapStart
            val right = positions.getOrNull(cursor)

            val start: Double
            var step = STEP
            if (left == null) {
                // Before the first anchor (dragged to the top), or the first learned sequence ever
                start = if (right != null) right - STEP * (gapCount + 1) else 0.0
            } else {
                // Without an upper bound, the run goes after the last anchor (dragged downward)
                val outdated = right != null && right < left
                val upper = if (hasTie || outdated) nextAfter(left) else right
                start = left
                if (upper != null) step = (upper - left) / (gapCount + 1)
            }
            if (step < MIN_GAP) tooTight = true
            for (k in 0 until gapCount) {
                positions[gapStart + k] = start + step * (k + 1)
            }
        }
        return tooTight
    }

    private fun DoubleArray.isStrictlyIncreasing(): Boolean =
        (1 until size).all { this[it] > this[it - 1] }
}
