package com.theluckynd.roadmap.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.theluckynd.roadmap.data.RoadmapRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val MilestoneIdKey = ActionParameters.Key<Long>("milestone_id")

class ToggleMilestoneAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val milestoneId = parameters[MilestoneIdKey] ?: return
        withContext(Dispatchers.IO) {
            RoadmapRepository.getInstance(context).toggleDone(milestoneId)
        }
    }
}
