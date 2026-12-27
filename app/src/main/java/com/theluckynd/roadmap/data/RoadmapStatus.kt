package com.theluckynd.roadmap.data

enum class RoadmapStatus(val label: String) {
    TODO("Todo"),
    IN_PROGRESS("In Progress"),
    DONE("Done");

    fun next(): RoadmapStatus = when (this) {
        TODO -> IN_PROGRESS
        IN_PROGRESS -> DONE
        DONE -> TODO
    }

    companion object {
        fun fromStorage(raw: String?): RoadmapStatus =
            entries.firstOrNull { it.name == raw } ?: TODO
    }
}

object RoadmapCategories {
    val suggestions: List<String> = listOf(
        "Core CS",
        "Algorithms",
        "Systems",
        "Networking",
        "Databases",
        "Theory",
        "Security",
        "AI / ML",
        "Math"
    )
}
