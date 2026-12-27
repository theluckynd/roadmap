package com.theluckynd.roadmap.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoadmapSummaryTest {

    @Test
    fun emptyListProducesZeroProgressAndNoFocus() {
        val summary = RoadmapSummary.fromItems(emptyList())

        assertEquals(0, summary.totalCount)
        assertEquals(0, summary.completedCount)
        assertEquals(0, summary.inProgressCount)
        assertEquals(0, summary.todoCount)
        assertEquals(0f, summary.progressFraction, 0.0001f)
        assertEquals(0, summary.progressPercent)
        assertNull(summary.currentInProgress)
        assertTrue(summary.upcoming.isEmpty())
    }

    @Test
    fun selectsCurrentInProgressAndNextTwoUpcomingByOrderIndex() {
        val items = listOf(
            RoadmapItem(id = 4, title = "OS", category = "Systems", status = RoadmapStatus.TODO, orderIndex = 4),
            RoadmapItem(id = 1, title = "Discrete Math", category = "Math", status = RoadmapStatus.DONE, orderIndex = 0),
            RoadmapItem(id = 3, title = "DP", category = "Algorithms", status = RoadmapStatus.TODO, orderIndex = 2),
            RoadmapItem(id = 2, title = "Graphs", category = "Algorithms", status = RoadmapStatus.IN_PROGRESS, orderIndex = 1),
            RoadmapItem(id = 5, title = "Networks", category = "Networking", status = RoadmapStatus.TODO, orderIndex = 3)
        )

        val summary = RoadmapSummary.fromItems(items)

        assertEquals(5, summary.totalCount)
        assertEquals(1, summary.completedCount)
        assertEquals(1, summary.inProgressCount)
        assertEquals(3, summary.todoCount)
        assertEquals(20, summary.progressPercent)
        assertEquals("Graphs", summary.currentInProgress?.title)
        assertEquals(listOf("DP", "Networks"), summary.upcoming.map { it.title })
    }

    @Test
    fun multipleInProgressUsesFirstAsCurrentAndKeepsSecondInUpcoming() {
        val items = listOf(
            RoadmapItem(id = 1, title = "Graphs", category = "Algorithms", status = RoadmapStatus.IN_PROGRESS, orderIndex = 0),
            RoadmapItem(id = 2, title = "OS", category = "Systems", status = RoadmapStatus.IN_PROGRESS, orderIndex = 1),
            RoadmapItem(id = 3, title = "Networks", category = "Networking", status = RoadmapStatus.TODO, orderIndex = 2),
            RoadmapItem(id = 4, title = "Databases", category = "Databases", status = RoadmapStatus.TODO, orderIndex = 3)
        )

        val summary = RoadmapSummary.fromItems(items)

        assertEquals("Graphs", summary.currentInProgress?.title)
        assertEquals(listOf("OS", "Networks"), summary.upcoming.map { it.title })
    }

    @Test
    fun noInProgressStillReturnsNextTwoTodoItems() {
        val items = listOf(
            RoadmapItem(id = 1, title = "Math", category = "Math", status = RoadmapStatus.DONE, orderIndex = 0),
            RoadmapItem(id = 2, title = "Arrays", category = "Core CS", status = RoadmapStatus.TODO, orderIndex = 1),
            RoadmapItem(id = 3, title = "Trees", category = "Algorithms", status = RoadmapStatus.TODO, orderIndex = 2),
            RoadmapItem(id = 4, title = "DP", category = "Algorithms", status = RoadmapStatus.TODO, orderIndex = 3)
        )

        val summary = RoadmapSummary.fromItems(items)

        assertNull(summary.currentInProgress)
        assertEquals(listOf("Arrays", "Trees"), summary.upcoming.map { it.title })
        assertEquals(25, summary.progressPercent)
    }

    @Test
    fun allDoneShowsHundredPercentAndNoUpcoming() {
        val items = listOf(
            RoadmapItem(id = 1, title = "Math", category = "Math", status = RoadmapStatus.DONE, orderIndex = 0),
            RoadmapItem(id = 2, title = "OS", category = "Systems", status = RoadmapStatus.DONE, orderIndex = 1)
        )

        val summary = RoadmapSummary.fromItems(items)

        assertEquals(100, summary.progressPercent)
        assertEquals(1f, summary.progressFraction, 0.0001f)
        assertNull(summary.currentInProgress)
        assertTrue(summary.upcoming.isEmpty())
    }

    @Test
    fun roundsProgressFractionCorrectly() {
        val items = listOf(
            RoadmapItem(id = 1, title = "A", category = "Core CS", status = RoadmapStatus.DONE, orderIndex = 0),
            RoadmapItem(id = 2, title = "B", category = "Core CS", status = RoadmapStatus.TODO, orderIndex = 1),
            RoadmapItem(id = 3, title = "C", category = "Core CS", status = RoadmapStatus.TODO, orderIndex = 2)
        )

        val summary = RoadmapSummary.fromItems(items)

        assertEquals(33, summary.progressPercent)
    }
}
