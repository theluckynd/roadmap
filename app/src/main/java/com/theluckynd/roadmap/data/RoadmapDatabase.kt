package com.theluckynd.roadmap.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [RoadmapItem::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(RoadmapConverters::class)
abstract class RoadmapDatabase : RoomDatabase() {
    abstract fun roadmapDao(): RoadmapDao

    companion object {
        private const val DATABASE_NAME = "cs_roadmap.db"

        @Volatile
        private var instance: RoadmapDatabase? = null

        fun getInstance(context: Context): RoadmapDatabase =
            instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { instance = it }
            }

        private fun buildDatabase(context: Context): RoadmapDatabase =
            Room.databaseBuilder(context, RoadmapDatabase::class.java, DATABASE_NAME)
                .addCallback(SeedCallback)
                .build()

        private object SeedCallback : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                val now = System.currentTimeMillis()
                db.beginTransaction()
                try {
                    DefaultRoadmapSeed.items(now).forEach { item ->
                        val values = ContentValues().apply {
                            put("title", item.title)
                            put("category", item.category)
                            put("status", item.status.name)
                            put("orderIndex", item.orderIndex)
                            put("createdAt", item.createdAt)
                        }
                        db.insert("roadmap_items", SQLiteDatabase.CONFLICT_REPLACE, values)
                    }
                    db.setTransactionSuccessful()
                } finally {
                    db.endTransaction()
                }
            }
        }
    }
}

object DefaultRoadmapSeed {
    fun items(nowMillis: Long = System.currentTimeMillis()): List<RoadmapItem> = listOf(
        RoadmapItem(
            title = "Discrete Mathematics",
            category = "Math",
            status = RoadmapStatus.DONE,
            orderIndex = 0,
            createdAt = nowMillis
        ),
        RoadmapItem(
            title = "Data Structures & Arrays",
            category = "Core CS",
            status = RoadmapStatus.DONE,
            orderIndex = 1,
            createdAt = nowMillis
        ),
        RoadmapItem(
            title = "Trees, Heaps & Graphs",
            category = "Algorithms",
            status = RoadmapStatus.IN_PROGRESS,
            orderIndex = 2,
            createdAt = nowMillis
        ),
        RoadmapItem(
            title = "Dynamic Programming & Greedy",
            category = "Algorithms",
            status = RoadmapStatus.TODO,
            orderIndex = 3,
            createdAt = nowMillis
        ),
        RoadmapItem(
            title = "Computer Architecture",
            category = "Systems",
            status = RoadmapStatus.TODO,
            orderIndex = 4,
            createdAt = nowMillis
        ),
        RoadmapItem(
            title = "Operating Systems Internals",
            category = "Systems",
            status = RoadmapStatus.TODO,
            orderIndex = 5,
            createdAt = nowMillis
        ),
        RoadmapItem(
            title = "Computer Networks & TCP/IP",
            category = "Networking",
            status = RoadmapStatus.TODO,
            orderIndex = 6,
            createdAt = nowMillis
        ),
        RoadmapItem(
            title = "Relational Databases & Indexing",
            category = "Databases",
            status = RoadmapStatus.TODO,
            orderIndex = 7,
            createdAt = nowMillis
        ),
        RoadmapItem(
            title = "Distributed Systems Basics",
            category = "Systems",
            status = RoadmapStatus.TODO,
            orderIndex = 8,
            createdAt = nowMillis
        ),
        RoadmapItem(
            title = "Compilers & Language Design",
            category = "Theory",
            status = RoadmapStatus.TODO,
            orderIndex = 9,
            createdAt = nowMillis
        ),
        RoadmapItem(
            title = "Cryptography & Security Basics",
            category = "Security",
            status = RoadmapStatus.TODO,
            orderIndex = 10,
            createdAt = nowMillis
        ),
        RoadmapItem(
            title = "Machine Learning Foundations",
            category = "AI / ML",
            status = RoadmapStatus.TODO,
            orderIndex = 11,
            createdAt = nowMillis
        )
    )
}
