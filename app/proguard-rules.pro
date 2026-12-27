# Keep Room database classes and Glance widget receiver if minification is enabled.
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep class com.theluckynd.roadmap.widget.RoadmapWidgetReceiver { *; }
