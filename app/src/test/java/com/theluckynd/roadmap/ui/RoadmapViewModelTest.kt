package com.theluckynd.roadmap.ui

import com.theluckynd.roadmap.data.RoadmapDao
import com.theluckynd.roadmap.data.RoadmapItem
import com.theluckynd.roadmap.data.RoadmapRepository
import com.theluckynd.roadmap.data.RoadmapStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val dispatcher: TestDispatcher = StandardTestDispatcher()
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class RoadmapViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class InMemoryDao : RoadmapDao {
        private val flow = MutableStateFlow<List<RoadmapItem>>(emptyList())
        private var nextId = 1L

        override fun observeAll(): Flow<List<RoadmapItem>> =
            flow.map { list -> list.sortedWith(compareBy({ it.orderIndex }, { it.id })) }

        override suspend fun getAll(): List<RoadmapItem> =
            flow.value.sortedWith(compareBy({ it.orderIndex }, { it.id }))

        override suspend fun getById(id: Long): RoadmapItem? =
            flow.value.firstOrNull { it.id == id }

        override suspend fun getMaxOrderIndex(): Int? =
            flow.value.maxOfOrNull { it.orderIndex }

        override suspend fun insert(item: RoadmapItem): Long {
            val id = if (item.id == 0L) nextId++ else item.id
            flow.value = flow.value.filterNot { it.id == id } + item.copy(id = id)
            return id
        }

        override suspend fun insertAll(items: List<RoadmapItem>) {
            items.forEach { insert(it) }
        }

        override suspend fun update(item: RoadmapItem) {
            flow.value = flow.value.map { if (it.id == item.id) item else it }
        }

        override suspend fun updateAll(items: List<RoadmapItem>) {
            val updates = items.associateBy { it.id }
            flow.value = flow.value.map { updates[it.id] ?: it }
        }

        override suspend fun deleteById(id: Long) {
            flow.value = flow.value.filterNot { it.id == id }
        }
    }

    @Test
    fun editModeResetsFilterToAllAndInitialEditModeIsHonored() = runTest {
        val repository = RoadmapRepository(InMemoryDao())
        val viewModel = RoadmapViewModel(repository, initialEditMode = false)
        advanceUntilIdle()

        viewModel.selectFilter(StatusFilter.DONE)
        assertEquals(StatusFilter.DONE, viewModel.uiState.value.selectedFilter)

        viewModel.setEditMode(true)
        assertTrue(viewModel.uiState.value.isEditMode)
        assertEquals(StatusFilter.ALL, viewModel.uiState.value.selectedFilter)

        val deepLinked = RoadmapViewModel(repository, initialEditMode = true)
        advanceUntilIdle()
        assertTrue(deepLinked.uiState.value.isEditMode)
    }

    @Test
    fun saveToggleDeleteAndUndoUpdateStateAndTriggerWidgetRefresh() = runTest {
        var refreshes = 0
        val repository = RoadmapRepository(InMemoryDao()) { refreshes++ }
        val viewModel = RoadmapViewModel(repository)
        advanceUntilIdle()

        viewModel.openAddDialog()
        viewModel.saveMilestone("   ", "Systems", RoadmapStatus.TODO)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.items.isEmpty())
        assertTrue(viewModel.uiState.value.isDialogOpen)

        viewModel.saveMilestone("Compilers", "Theory", RoadmapStatus.IN_PROGRESS)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isDialogOpen)
        assertEquals(1, viewModel.uiState.value.items.size)
        assertEquals(1, refreshes)

        val id = viewModel.uiState.value.items.first().id
        viewModel.toggleDone(id)
        advanceUntilIdle()
        assertEquals(RoadmapStatus.DONE, viewModel.uiState.value.items.first().status)
        assertEquals(2, refreshes)

        viewModel.deleteItem(id)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.items.isEmpty())
        assertNotNull(viewModel.uiState.value.lastDeletedItem)
        assertEquals(3, refreshes)

        viewModel.undoDelete()
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.items.size)
        assertNull(viewModel.uiState.value.lastDeletedItem)
        assertEquals(4, refreshes)
    }
}
