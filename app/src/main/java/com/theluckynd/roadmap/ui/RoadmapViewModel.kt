package com.theluckynd.roadmap.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.theluckynd.roadmap.data.RoadmapItem
import com.theluckynd.roadmap.data.RoadmapRepository
import com.theluckynd.roadmap.data.RoadmapStatus
import com.theluckynd.roadmap.data.RoadmapSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class StatusFilter(val label: String) {
    ALL("All"),
    IN_PROGRESS("In Progress"),
    TODO("Todo"),
    DONE("Done")
}

data class RoadmapUiState(
    val items: List<RoadmapItem> = emptyList(),
    val summary: RoadmapSummary = RoadmapSummary.fromItems(emptyList()),
    val selectedFilter: StatusFilter = StatusFilter.ALL,
    val isEditMode: Boolean = false,
    val isDialogOpen: Boolean = false,
    val editingItem: RoadmapItem? = null,
    val lastDeletedItem: RoadmapItem? = null,
    val isLoaded: Boolean = false
) {
    val displayedItems: List<RoadmapItem>
        get() = when (selectedFilter) {
            StatusFilter.ALL -> items
            StatusFilter.IN_PROGRESS -> items.filter { it.status == RoadmapStatus.IN_PROGRESS }
            StatusFilter.TODO -> items.filter { it.status == RoadmapStatus.TODO }
            StatusFilter.DONE -> items.filter { it.status == RoadmapStatus.DONE }
        }
}

class RoadmapViewModel(
    private val repository: RoadmapRepository,
    initialEditMode: Boolean = false
) : ViewModel() {

    private val _uiState = MutableStateFlow(RoadmapUiState(isEditMode = initialEditMode))
    val uiState: StateFlow<RoadmapUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeItems().collect { items ->
                _uiState.update { state ->
                    state.copy(
                        items = items,
                        summary = RoadmapSummary.fromItems(items),
                        isLoaded = true
                    )
                }
            }
        }
    }

    fun setEditMode(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                isEditMode = enabled,
                selectedFilter = if (enabled) StatusFilter.ALL else state.selectedFilter
            )
        }
    }

    fun toggleEditMode() {
        setEditMode(!_uiState.value.isEditMode)
    }

    fun selectFilter(filter: StatusFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun openAddDialog() {
        _uiState.update { it.copy(isDialogOpen = true, editingItem = null) }
    }

    fun openEditDialog(item: RoadmapItem) {
        _uiState.update { it.copy(isDialogOpen = true, editingItem = item) }
    }

    fun dismissDialog() {
        _uiState.update { it.copy(isDialogOpen = false, editingItem = null) }
    }

    fun saveMilestone(title: String, category: String, status: RoadmapStatus) {
        val editing = _uiState.value.editingItem
        if (title.isBlank()) return
        viewModelScope.launch {
            if (editing == null) {
                repository.addItem(title = title, category = category, status = status)
            } else {
                repository.updateItem(
                    item = editing,
                    title = title,
                    category = category,
                    status = status
                )
            }
            dismissDialog()
        }
    }

    fun toggleDone(id: Long) {
        viewModelScope.launch {
            repository.toggleDone(id)
        }
    }

    fun cycleStatus(id: Long) {
        viewModelScope.launch {
            repository.cycleStatus(id)
        }
    }

    fun moveItemUp(id: Long) {
        viewModelScope.launch {
            repository.moveItem(id, delta = -1)
        }
    }

    fun moveItemDown(id: Long) {
        viewModelScope.launch {
            repository.moveItem(id, delta = 1)
        }
    }

    fun reorderItems(orderedIds: List<Long>) {
        viewModelScope.launch {
            repository.reorderItems(orderedIds)
        }
    }

    fun deleteItem(id: Long) {
        viewModelScope.launch {
            val deleted = repository.deleteItem(id)
            if (deleted != null) {
                _uiState.update { it.copy(lastDeletedItem = deleted) }
            }
        }
    }

    fun undoDelete() {
        val deleted = _uiState.value.lastDeletedItem ?: return
        _uiState.update { it.copy(lastDeletedItem = null) }
        viewModelScope.launch {
            repository.restoreItem(deleted)
        }
    }

    fun clearLastDeleted() {
        _uiState.update { it.copy(lastDeletedItem = null) }
    }

    class Factory(
        private val repository: RoadmapRepository,
        private val initialEditMode: Boolean
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(RoadmapViewModel::class.java)) {
                "Unknown ViewModel class: ${modelClass.name}"
            }
            return RoadmapViewModel(repository, initialEditMode) as T
        }
    }
}
