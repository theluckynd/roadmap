package com.theluckynd.roadmap.data

import android.content.Context
import com.theluckynd.roadmap.widget.RoadmapWidgetUpdater
import kotlinx.coroutines.flow.Flow

class RoadmapRepository(
    private val dao: RoadmapDao,
    private val onRoadmapChanged: suspend () -> Unit = {}
) {
    fun observeItems(): Flow<List<RoadmapItem>> = dao.observeAll()

    suspend fun getItems(): List<RoadmapItem> = dao.getAll()

    suspend fun addItem(
        title: String,
        category: String,
        status: RoadmapStatus
    ): Long {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty()) { "Milestone title cannot be blank." }
        val cleanCategory = category.trim().ifEmpty { "Core CS" }
        val nextIndex = (dao.getMaxOrderIndex() ?: -1) + 1
        val id = dao.insert(
            RoadmapItem(
                title = cleanTitle,
                category = cleanCategory,
                status = status,
                orderIndex = nextIndex
            )
        )
        onRoadmapChanged()
        return id
    }

    suspend fun updateItem(
        item: RoadmapItem,
        title: String,
        category: String,
        status: RoadmapStatus
    ) {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty()) { "Milestone title cannot be blank." }
        val cleanCategory = category.trim().ifEmpty { "Core CS" }
        dao.update(
            item.copy(
                title = cleanTitle,
                category = cleanCategory,
                status = status
            )
        )
        onRoadmapChanged()
    }

    suspend fun toggleDone(id: Long) {
        val existing = dao.getById(id) ?: return
        val newStatus = if (existing.status == RoadmapStatus.DONE) {
            RoadmapStatus.TODO
        } else {
            RoadmapStatus.DONE
        }
        dao.update(existing.copy(status = newStatus))
        onRoadmapChanged()
    }

    suspend fun cycleStatus(id: Long) {
        val existing = dao.getById(id) ?: return
        dao.update(existing.copy(status = existing.status.next()))
        onRoadmapChanged()
    }

    suspend fun setStatus(id: Long, status: RoadmapStatus) {
        val existing = dao.getById(id) ?: return
        if (existing.status == status) return
        dao.update(existing.copy(status = status))
        onRoadmapChanged()
    }

    suspend fun moveItem(id: Long, delta: Int) {
        if (delta == 0) return
        val orderedIds = dao.getAll().map { it.id }.toMutableList()
        val fromIndex = orderedIds.indexOf(id)
        if (fromIndex == -1) return
        val toIndex = (fromIndex + delta).coerceIn(0, orderedIds.lastIndex)
        if (toIndex == fromIndex) return
        val moved = orderedIds.removeAt(fromIndex)
        orderedIds.add(toIndex, moved)
        dao.reorderByIds(orderedIds)
        onRoadmapChanged()
    }

    suspend fun reorderItems(orderedIds: List<Long>) {
        dao.reorderByIds(orderedIds)
        onRoadmapChanged()
    }

    suspend fun deleteItem(id: Long): RoadmapItem? {
        val existing = dao.getById(id) ?: return null
        dao.deleteById(id)
        dao.normalizeOrder()
        onRoadmapChanged()
        return existing
    }

    suspend fun restoreItem(item: RoadmapItem) {
        val currentIds = dao.getAll().map { it.id }.toMutableList()
        val insertedId = dao.insert(item.copy(id = 0L))
        val targetIndex = item.orderIndex.coerceIn(0, currentIds.size)
        currentIds.add(targetIndex, insertedId)
        dao.reorderByIds(currentIds)
        onRoadmapChanged()
    }

    companion object {
        @Volatile
        private var instance: RoadmapRepository? = null

        fun getInstance(context: Context): RoadmapRepository {
            val appContext = context.applicationContext
            return instance ?: synchronized(this) {
                instance ?: RoadmapRepository(
                    dao = RoadmapDatabase.getInstance(appContext).roadmapDao(),
                    onRoadmapChanged = { RoadmapWidgetUpdater.refreshAll(appContext) }
                ).also { instance = it }
            }
        }
    }
}
