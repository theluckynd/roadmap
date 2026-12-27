package com.theluckynd.roadmap.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

@Entity(tableName = "roadmap_items")
data class RoadmapItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val category: String,
    val status: RoadmapStatus = RoadmapStatus.TODO,
    val orderIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

class RoadmapConverters {
    @TypeConverter
    fun fromStatus(status: RoadmapStatus): String = status.name

    @TypeConverter
    fun toStatus(value: String?): RoadmapStatus = RoadmapStatus.fromStorage(value)
}
