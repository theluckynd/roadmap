package com.theluckynd.roadmap

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theluckynd.roadmap.ui.RoadmapScreen
import com.theluckynd.roadmap.ui.RoadmapViewModel
import com.theluckynd.roadmap.ui.theme.RoadmapTheme
import com.theluckynd.roadmap.widget.RoadmapWidgetReceiver

class MainActivity : ComponentActivity() {

    private val viewModel: RoadmapViewModel by viewModels {
        RoadmapViewModel.Factory(
            repository = (application as RoadmapApplication).repository,
            initialEditMode = shouldOpenEditMode(intent)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RoadmapTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                RoadmapScreen(
                    uiState = uiState,
                    onToggleEditMode = viewModel::toggleEditMode,
                    onSelectFilter = viewModel::selectFilter,
                    onOpenAddDialog = viewModel::openAddDialog,
                    onOpenEditDialog = viewModel::openEditDialog,
                    onDismissDialog = viewModel::dismissDialog,
                    onSaveMilestone = viewModel::saveMilestone,
                    onToggleDone = viewModel::toggleDone,
                    onCycleStatus = viewModel::cycleStatus,
                    onMoveUp = viewModel::moveItemUp,
                    onMoveDown = viewModel::moveItemDown,
                    onReorder = viewModel::reorderItems,
                    onDeleteItem = viewModel::deleteItem,
                    onUndoDelete = viewModel::undoDelete,
                    onClearLastDeleted = viewModel::clearLastDeleted,
                    onRequestPinWidget = ::requestPinWidget
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (shouldOpenEditMode(intent)) {
            viewModel.setEditMode(true)
        }
    }

    private fun shouldOpenEditMode(intent: Intent?): Boolean =
        intent?.action == ACTION_EDIT_ROADMAP ||
            intent?.getBooleanExtra(EXTRA_OPEN_EDIT_MODE, false) == true

    private fun requestPinWidget(): String? {
        val manager = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, RoadmapWidgetReceiver::class.java)
        return if (manager.isRequestPinAppWidgetSupported) {
            manager.requestPinAppWidget(provider, null, null)
            null
        } else {
            "Long-press your home screen, choose Widgets, then add CS Roadmap."
        }
    }

    companion object {
        const val ACTION_OPEN_ROADMAP = "com.theluckynd.roadmap.ACTION_OPEN_ROADMAP"
        const val ACTION_EDIT_ROADMAP = "com.theluckynd.roadmap.ACTION_EDIT_ROADMAP"
        const val EXTRA_OPEN_EDIT_MODE = "com.theluckynd.roadmap.OPEN_EDIT_MODE"
    }
}
