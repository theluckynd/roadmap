package com.theluckynd.roadmap.data

import kotlin.math.ceil

data class FlowchartNode(
    val item: RoadmapItem
) {
    val id: Long get() = item.id
    val title: String get() = item.title
    val status: RoadmapStatus get() = item.status
    val isActiveOrDone: Boolean get() = status != RoadmapStatus.TODO
}

data class FlowchartTier(
    val id: Long,
    val phaseIndex: Int,
    val phaseName: String,
    val phaseStatus: RoadmapStatus,
    val childRows: List<List<FlowchartNode>>,
    val hasIncomingStem: Boolean,
    val hasOutgoingStem: Boolean,
    val incomingStemActive: Boolean,
    val outgoingStemActive: Boolean
)

object FlowchartBitmapBudget {
    const val BYTES_PER_PIXEL_RGB565 = 2
    const val DEFAULT_WIDTH_PX = 420
    const val MIN_WIDTH_PX = 240
    const val MAX_TOTAL_BYTES = 420_000

    const val PHASE_SECTION_HEIGHT_DP = 28f
    const val CHILD_ROW_HEIGHT_DP = 32f
    const val BRANCH_CONNECTOR_HEIGHT_DP = 12f
    const val BOTTOM_STEM_HEIGHT_DP = 8f
    const val NOMINAL_WIDTH_DP = 300f

    fun estimateHeightDp(tier: FlowchartTier): Float {
        val rows = tier.childRows.size.coerceAtLeast(1)
        return PHASE_SECTION_HEIGHT_DP +
            (rows * BRANCH_CONNECTOR_HEIGHT_DP) +
            (rows * CHILD_ROW_HEIGHT_DP) +
            BOTTOM_STEM_HEIGHT_DP
    }

    fun estimateHeightPx(tier: FlowchartTier, widthPx: Int): Int {
        val ratio = estimateHeightDp(tier) / NOMINAL_WIDTH_DP
        return (widthPx * ratio).toInt().coerceAtLeast(44)
    }

    fun computeWidthPx(
        tiers: List<FlowchartTier>,
        maxTotalBytes: Int = MAX_TOTAL_BYTES
    ): Int {
        if (tiers.isEmpty()) return DEFAULT_WIDTH_PX
        val totalHeightDp = tiers.sumOf { estimateHeightDp(it).toDouble() }.toFloat()
        if (totalHeightDp <= 0f) return DEFAULT_WIDTH_PX

        // totalBytes ≈ width * (width * totalHeightDp / NOMINAL_WIDTH_DP) * BYTES_PER_PIXEL_RGB565
        val maxWidthSq = (maxTotalBytes.toDouble() * NOMINAL_WIDTH_DP) /
            (totalHeightDp * BYTES_PER_PIXEL_RGB565)
        val computed = kotlin.math.sqrt(maxWidthSq).toInt()
        return computed.coerceIn(MIN_WIDTH_PX, DEFAULT_WIDTH_PX)
    }

    fun estimateTotalBytes(tiers: List<FlowchartTier>, widthPx: Int): Long =
        tiers.sumOf { tier ->
            widthPx.toLong() * estimateHeightPx(tier, widthPx).toLong() * BYTES_PER_PIXEL_RGB565
        }

    /**
     * When a roadmap grows very large, keep a contiguous window centered around the active tier
     * that fits strictly within MAX_TOTAL_BYTES at MIN_WIDTH_PX so OxygenOS RemoteViews stays safe.
     */
    fun capTiers(
        tiers: List<FlowchartTier>,
        maxTiers: Int = MAX_TIERS,
        maxTotalBytes: Int = MAX_TOTAL_BYTES
    ): List<FlowchartTier> {
        if (tiers.isEmpty()) return emptyList()
        if (tiers.size <= maxTiers && estimateTotalBytes(tiers, MIN_WIDTH_PX) <= maxTotalBytes) {
            return tiers
        }
        val activeIndex = tiers.indexOfFirst { it.phaseStatus == RoadmapStatus.IN_PROGRESS }
            .takeIf { it >= 0 } ?: 0
        var start = activeIndex
        var end = activeIndex + 1 // exclusive

        while (end - start < maxTiers && (start > 0 || end < tiers.size)) {
            val tryStart = (start - 1).coerceAtLeast(0)
            val expandBefore = tryStart < start &&
                estimateTotalBytes(tiers.subList(tryStart, end), MIN_WIDTH_PX) <= maxTotalBytes
            if (expandBefore && (end - start) % 2 == 1) {
                start = tryStart
                continue
            }
            val tryEnd = (end + 1).coerceAtMost(tiers.size)
            val expandAfter = tryEnd > end &&
                estimateTotalBytes(tiers.subList(start, tryEnd), MIN_WIDTH_PX) <= maxTotalBytes
            if (expandAfter) {
                end = tryEnd
                continue
            }
            if (expandBefore) {
                start = tryStart
                continue
            }
            break
        }
        return tiers.subList(start, end)
    }

    const val MAX_TIERS = 16

    fun estimateRowCount(childCount: Int): Int =
        if (childCount <= 0) 0 else ceil(childCount / 2.0).toInt()
}

object RoadmapFlowchart {
    const val MAX_CHILDREN_PER_ROW = 2

    fun fromItems(items: List<RoadmapItem>): List<FlowchartTier> {
        val ordered = items.sortedWith(compareBy<RoadmapItem>({ it.orderIndex }, { it.id }))
        if (ordered.isEmpty()) return emptyList()

        val grouped = LinkedHashMap<String, MutableList<RoadmapItem>>()
        for (item in ordered) {
            val key = item.category.trim().ifEmpty { "Core CS" }
            grouped.getOrPut(key) { mutableListOf() }.add(item)
        }

        val entries = grouped.entries.toList()
        val statuses = entries.map { (_, phaseItems) -> derivePhaseStatus(phaseItems) }

        return entries.mapIndexed { index, (phaseName, phaseItems) ->
            val phaseStatus = statuses[index]
            val prevStatus = statuses.getOrNull(index - 1)
            val nextStatus = statuses.getOrNull(index + 1)

            val hasIncoming = index > 0
            val hasOutgoing = index < entries.lastIndex

            // Seam invariant: tier[i].outgoingStemActive == tier[i + 1].incomingStemActive
            val incomingActive = hasIncoming &&
                (phaseStatus != RoadmapStatus.TODO || prevStatus == RoadmapStatus.DONE)
            val outgoingActive = hasOutgoing &&
                (phaseStatus == RoadmapStatus.DONE || nextStatus != RoadmapStatus.TODO)

            val stableId = (phaseName.lowercase().hashCode().toLong() and 0x7FFFFFFFL) * 31L + index

            FlowchartTier(
                id = stableId,
                phaseIndex = index + 1,
                phaseName = phaseName,
                phaseStatus = phaseStatus,
                childRows = phaseItems.map(::FlowchartNode).chunked(MAX_CHILDREN_PER_ROW),
                hasIncomingStem = hasIncoming,
                hasOutgoingStem = hasOutgoing,
                incomingStemActive = incomingActive,
                outgoingStemActive = outgoingActive
            )
        }
    }

    fun derivePhaseStatus(items: List<RoadmapItem>): RoadmapStatus {
        if (items.isEmpty()) return RoadmapStatus.TODO
        val allDone = items.all { it.status == RoadmapStatus.DONE }
        if (allDone) return RoadmapStatus.DONE
        val anyStarted = items.any {
            it.status == RoadmapStatus.IN_PROGRESS || it.status == RoadmapStatus.DONE
        }
        return if (anyStarted) RoadmapStatus.IN_PROGRESS else RoadmapStatus.TODO
    }
}
