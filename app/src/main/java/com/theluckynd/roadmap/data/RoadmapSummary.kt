package com.theluckynd.roadmap.data

import kotlin.math.roundToInt

data class RoadmapSummary(
    val totalCount: Int,
    val completedCount: Int,
    val inProgressCount: Int,
    val todoCount: Int,
    val progressFraction: Float,
    val progressPercent: Int,
    val currentInProgress: RoadmapItem?,
    val upcoming: List<RoadmapItem>
) {
    companion object {
        const val MAX_UPCOMING_COUNT = 2

        fun fromItems(items: List<RoadmapItem>): RoadmapSummary {
            val ordered = items.sortedWith(compareBy<RoadmapItem>({ it.orderIndex }, { it.id }))
            val total = ordered.size
            val completed = ordered.count { it.status == RoadmapStatus.DONE }
            val inProgress = ordered.count { it.status == RoadmapStatus.IN_PROGRESS }
            val todo = ordered.count { it.status == RoadmapStatus.TODO }
            val fraction = if (total == 0) 0f else completed.toFloat() / total.toFloat()
            val percent = (fraction * 100f).roundToInt().coerceIn(0, 100)
            val current = ordered.firstOrNull { it.status == RoadmapStatus.IN_PROGRESS }
            val upcoming = ordered
                .filter { it.status != RoadmapStatus.DONE && it.id != current?.id }
                .take(MAX_UPCOMING_COUNT)

            return RoadmapSummary(
                totalCount = total,
                completedCount = completed,
                inProgressCount = inProgress,
                todoCount = todo,
                progressFraction = fraction,
                progressPercent = percent,
                currentInProgress = current,
                upcoming = upcoming
            )
        }
    }
}
