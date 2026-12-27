package com.theluckynd.roadmap.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoadmapFlowchartTest {

    @Test
    fun emptyRoadmapProducesNoTiers() {
        assertTrue(RoadmapFlowchart.fromItems(emptyList()).isEmpty())
    }

    @Test
    fun groupsByCategoryInOrderAndChunksChildrenByTwo() {
        val items = listOf(
            RoadmapItem(id = 1, title = "Discrete Math", category = "Math", status = RoadmapStatus.DONE, orderIndex = 0),
            RoadmapItem(id = 2, title = "Arrays", category = "Core CS", status = RoadmapStatus.DONE, orderIndex = 1),
            RoadmapItem(id = 3, title = "Graphs", category = "Algorithms", status = RoadmapStatus.IN_PROGRESS, orderIndex = 2),
            RoadmapItem(id = 4, title = "DP", category = "Algorithms", status = RoadmapStatus.TODO, orderIndex = 3),
            RoadmapItem(id = 5, title = "Arch", category = "Systems", status = RoadmapStatus.TODO, orderIndex = 4),
            RoadmapItem(id = 6, title = "OS", category = "Systems", status = RoadmapStatus.TODO, orderIndex = 5),
            RoadmapItem(id = 7, title = "Distributed", category = "Systems", status = RoadmapStatus.TODO, orderIndex = 6)
        )

        val tiers = RoadmapFlowchart.fromItems(items)

        assertEquals(listOf("Math", "Core CS", "Algorithms", "Systems"), tiers.map { it.phaseName })
        assertEquals(listOf(1, 2, 3, 4), tiers.map { it.phaseIndex })
        assertEquals(listOf(RoadmapStatus.DONE, RoadmapStatus.DONE, RoadmapStatus.IN_PROGRESS, RoadmapStatus.TODO), tiers.map { it.phaseStatus })

        // Algorithms has 2 children in 1 row; Systems has 3 children chunked into [2, 1].
        assertEquals(1, tiers[2].childRows.size)
        assertEquals(2, tiers[2].childRows[0].size)
        assertEquals(2, tiers[3].childRows.size)
        assertEquals(listOf("Arch", "OS"), tiers[3].childRows[0].map { it.title })
        assertEquals(listOf("Distributed"), tiers[3].childRows[1].map { it.title })
    }

    @Test
    fun adjacentTierConnectorStemsAlwaysMatchAtSeams() {
        val items = DefaultRoadmapSeed.items(nowMillis = 0L)
            .mapIndexed { index, item -> item.copy(id = index + 1L) }
        val tiers = RoadmapFlowchart.fromItems(items)

        assertFalse(tiers.first().hasIncomingStem)
        assertFalse(tiers.last().hasOutgoingStem)

        for (i in 0 until tiers.lastIndex) {
            val current = tiers[i]
            val next = tiers[i + 1]
            assertTrue(current.hasOutgoingStem)
            assertTrue(next.hasIncomingStem)
            assertEquals(
                "Stem mismatch between ${current.phaseName} and ${next.phaseName}",
                current.outgoingStemActive,
                next.incomingStemActive
            )
        }

        // Math (DONE) -> Core CS (DONE) -> Algorithms (IN_PROGRESS) active; Algorithms -> Systems (TODO) muted.
        assertTrue(tiers[0].outgoingStemActive)
        assertTrue(tiers[1].outgoingStemActive)
        assertFalse(tiers[2].outgoingStemActive)
        assertFalse(tiers[3].incomingStemActive)
    }

    @Test
    fun derivePhaseStatusTreatsPartiallyCompletedPhaseAsInProgress() {
        val mixed = listOf(
            RoadmapItem(id = 1, title = "A", category = "Systems", status = RoadmapStatus.DONE),
            RoadmapItem(id = 2, title = "B", category = "Systems", status = RoadmapStatus.TODO)
        )
        assertEquals(RoadmapStatus.IN_PROGRESS, RoadmapFlowchart.derivePhaseStatus(mixed))
    }

    @Test
    fun bitmapBudgetKeepsTotalRgb565MemoryLightweightEvenForLargeRoadmaps() {
        val defaultItems = DefaultRoadmapSeed.items(nowMillis = 0L)
            .mapIndexed { index, item -> item.copy(id = index + 1L) }
        val defaultTiers = RoadmapFlowchart.fromItems(defaultItems)
        val defaultWidth = FlowchartBitmapBudget.computeWidthPx(defaultTiers)
        val defaultBytes = FlowchartBitmapBudget.estimateTotalBytes(defaultTiers, defaultWidth)
        assertTrue(defaultWidth in FlowchartBitmapBudget.MIN_WIDTH_PX..FlowchartBitmapBudget.DEFAULT_WIDTH_PX)
        assertTrue("Expected default bytes <= 420KB, got $defaultBytes", defaultBytes <= FlowchartBitmapBudget.MAX_TOTAL_BYTES)

        val largeItems = (1..40).map { i ->
            RoadmapItem(
                id = i.toLong(),
                title = "Topic $i",
                category = "Phase $i",
                status = if (i == 20) RoadmapStatus.IN_PROGRESS else if (i < 20) RoadmapStatus.DONE else RoadmapStatus.TODO,
                orderIndex = i
            )
        }
        val cappedTiers = FlowchartBitmapBudget.capTiers(RoadmapFlowchart.fromItems(largeItems))
        assertTrue(cappedTiers.size in 1..FlowchartBitmapBudget.MAX_TIERS)
        assertTrue(cappedTiers.any { it.phaseStatus == RoadmapStatus.IN_PROGRESS })

        val scaledWidth = FlowchartBitmapBudget.computeWidthPx(cappedTiers)
        val scaledBytes = FlowchartBitmapBudget.estimateTotalBytes(cappedTiers, scaledWidth)
        assertTrue(scaledWidth >= FlowchartBitmapBudget.MIN_WIDTH_PX)
        assertTrue("Expected capped bytes <= 420KB, got $scaledBytes", scaledBytes <= FlowchartBitmapBudget.MAX_TOTAL_BYTES)
    }
}
