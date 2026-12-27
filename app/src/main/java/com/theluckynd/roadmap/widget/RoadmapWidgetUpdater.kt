package com.theluckynd.roadmap.widget

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CancellationException

object RoadmapWidgetUpdater {
    private const val TAG = "RoadmapWidgetUpdater"

    suspend fun refreshAll(context: Context) {
        try {
            RoadmapWidget().updateAll(context.applicationContext)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Exception) {
            Log.w(TAG, "Failed to refresh roadmap widgets", error)
        }
    }
}
