package com.theluckynd.roadmap.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class RoadmapRepositoryTest {

    private class FakeRoadmapDao : RoadmapDao {
        private val items = MutableStateFlow<List<RoadmapItem>>(emptyList())
        private var nextId = 1L

        override fun observeAll(): Flow<List<RoadmapItem>> =
            items.map { list -> list.sortedWith(compareBy({ it.orderIndex }, { it.id })) }

        override suspend fun getAll(): List<RoadmapItem> =
            items.value.sortedWith(compareBy({ it.orderIndex }, { it.id }))

        override suspend fun getById(id: Long): RoadmapItem? =
            items.value.firstOrNull { it.id == id }

        override suspend fun getMaxOrderIndex(): Int? =
            items.value.maxOfOrNull { it.orderIndex }

        override suspend fun insert(item: RoadmapItem): Long {
            val id = if (item.id == 0L) nextId++ else item.id
            val stored = item.copy(id = id)
            items.value = items.value.filterNot { it.id == id } + stored
            return id
        }

        override suspend fun insertAll(items: List<RoadmapItem>) {
            items.forEach { insert(it) }
        }

        override suspend fun update(item: RoadmapItem) {
            items.value = items.value.map { if (it.id == item.id) item else it }
        }

        override suspend fun updateAll(items: List<RoadmapItem>) {
            val updates = items.associateBy { it.id }
            this.items.value = this.items.value.map { updates[it.id] ?: it }
        }

        override suspend fun deleteById(id: Long) {
            items.value = items.value.filterNot { it.id == id }
        }
    }

    @Test
    fun addItemTrimsFieldsDefaultsCategoryAndRefreshesWidget() = runTest {
        var refreshCount = 0
        val dao = FakeRoadmapDao()
        val repository = RoadmapRepository(dao) { refreshCount++ }

        val firstId = repository.addItem("  Operating Systems  ", "   ", RoadmapStatus.TODO)
        val secondId = repository.addItem("Networking", "Networking", RoadmapStatus.IN_PROGRESS)

        val stored = repository.getItems()
        assertEquals(2, stored.size)
        assertEquals(firstId, stored[0].id)
        assertEquals("Operating Systems", stored[0].title)
        assertEquals("Core CS", stored[0].category)
        assertEquals(0, stored[0].orderIndex)
        assertEquals(secondId, stored[1].id)
        assertEquals(1, stored[1].orderIndex)
        assertEquals(2, refreshCount)
    }

    @Test
    fun toggleDoneFlipsStatusAndRefreshesWidgetEachTime() = runTest {
        var refreshCount = 0
        val repository = RoadmapRepository(FakeRoadmapDao()) { refreshCount++ }

        val id = repository.addItem("Graphs", "Algorithms", RoadmapStatus.IN_PROGRESS)
        refreshCount = 0

        repository.toggleDone(id)
        assertEquals(RoadmapStatus.DONE, repository.getItems().first().status)
        assertEquals(1, refreshCount)

        repository.toggleDone(id)
        assertEquals(RoadmapStatus.TODO, repository.getItems().first().status)
        assertEquals(2, refreshCount)
    }

    @Test
    fun moveAndReorderPersistOrderAndUpdateWidgetUpcomingList() = runTest {
        var refreshCount = 0
        val repository = RoadmapRepository(FakeRoadmapDao()) { refreshCount++ }

        val a = repository.addItem("A", "Core CS", RoadmapStatus.IN_PROGRESS)
        val b = repository.addItem("B", "Core CS", RoadmapStatus.TODO)
        val c = repository.addItem("C", "Core CS", RoadmapStatus.TODO)
        val d = repository.addItem("D", "Core CS", RoadmapStatus.TODO)
        refreshCount = 0

        repository.moveItem(a, -1) // already first; no-op
        assertEquals(0, refreshCount)

        repository.moveItem(d, -1)
        assertEquals(listOf(a, b, d, c), repository.getItems().map { it.id })
        assertEquals(1, refreshCount)

        repository.reorderItems(listOf(a, c, d, b))
        assertEquals(listOf("A", "C", "D", "B"), repository.getItems().map { it.title })
        assertEquals(2, refreshCount)

        val summary = RoadmapSummary.fromItems(repository.getItems())
        assertEquals(listOf("C", "D"), summary.upcoming.map { it.title })
    }

    @Test
    fun deleteAndRestorePreservesOriginalPosition() = runTest {
        var refreshCount = 0
        val repository = RoadmapRepository(FakeRoadmapDao()) { refreshCount++ }

        repository.addItem("First", "Core CS", RoadmapStatus.DONE)
        val middle = repository.addItem("Middle", "Algorithms", RoadmapStatus.IN_PROGRESS)
        repository.addItem("Last", "Systems", RoadmapStatus.TODO)
        refreshCount = 0

        val deleted = repository.deleteItem(middle)
        assertNotNull(deleted)
        assertEquals(listOf("First", "Last"), repository.getItems().map { it.title })
        assertEquals(listOf(0, 1), repository.getItems().map { it.orderIndex })
        assertEquals(1, refreshCount)

        repository.restoreItem(deleted!!)
        assertEquals(listOf("First", "Middle", "Last"), repository.getItems().map { it.title })
        assertEquals(listOf(0, 1, 2), repository.getItems().map { it.orderIndex })
        assertEquals(2, refreshCount)
    }
}
