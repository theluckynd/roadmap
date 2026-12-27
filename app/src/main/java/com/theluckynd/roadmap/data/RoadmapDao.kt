package com.theluckynd.roadmap.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RoadmapDao {
    @Query("SELECT * FROM roadmap_items ORDER BY orderIndex ASC, id ASC")
    fun observeAll(): Flow<List<RoadmapItem>>

    @Query("SELECT * FROM roadmap_items ORDER BY orderIndex ASC, id ASC")
    suspend fun getAll(): List<RoadmapItem>

    @Query("SELECT * FROM roadmap_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): RoadmapItem?

    @Query("SELECT MAX(orderIndex) FROM roadmap_items")
    suspend fun getMaxOrderIndex(): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: RoadmapItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<RoadmapItem>)

    @Update
    suspend fun update(item: RoadmapItem)

    @Update
    suspend fun updateAll(items: List<RoadmapItem>)

    @Query("DELETE FROM roadmap_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Transaction
    suspend fun reorderByIds(orderedIds: List<Long>) {
        val currentItems = getAll()
        if (currentItems.isEmpty()) return
        val byId = currentItems.associateBy { it.id }
        val ordered = mutableListOf<RoadmapItem>()
        orderedIds.forEach { id ->
            byId[id]?.let { ordered.add(it) }
        }
        val includedIds = ordered.map { it.id }.toSet()
        currentItems.filterNot { it.id in includedIds }.forEach { ordered.add(it) }
        val reindexed = ordered.mapIndexed { index, item -> item.copy(orderIndex = index) }
        updateAll(reindexed)
    }

    @Transaction
    suspend fun normalizeOrder() {
        val currentItems = getAll()
        val reindexed = currentItems.mapIndexedNotNull { index, item ->
            if (item.orderIndex == index) null else item.copy(orderIndex = index)
        }
        if (reindexed.isNotEmpty()) {
            updateAll(reindexed)
        }
    }
}
