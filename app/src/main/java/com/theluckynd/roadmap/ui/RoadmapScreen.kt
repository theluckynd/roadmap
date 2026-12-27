package com.theluckynd.roadmap.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.theluckynd.roadmap.data.RoadmapItem
import com.theluckynd.roadmap.data.RoadmapStatus
import com.theluckynd.roadmap.data.RoadmapSummary
import com.theluckynd.roadmap.ui.components.AddEditMilestoneDialog
import com.theluckynd.roadmap.ui.theme.RoadmapColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoadmapScreen(
    uiState: RoadmapUiState,
    onToggleEditMode: () -> Unit,
    onSelectFilter: (StatusFilter) -> Unit,
    onOpenAddDialog: () -> Unit,
    onOpenEditDialog: (RoadmapItem) -> Unit,
    onDismissDialog: () -> Unit,
    onSaveMilestone: (title: String, category: String, status: RoadmapStatus) -> Unit,
    onToggleDone: (Long) -> Unit,
    onCycleStatus: (Long) -> Unit,
    onMoveUp: (Long) -> Unit,
    onMoveDown: (Long) -> Unit,
    onReorder: (List<Long>) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onUndoDelete: () -> Unit,
    onClearLastDeleted: () -> Unit,
    onRequestPinWidget: () -> String?
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var draggingItemId by remember { mutableStateOf<Long?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var localItems by remember { mutableStateOf(uiState.displayedItems) }
    val latestOnReorder by rememberUpdatedState(onReorder)

    LaunchedEffect(uiState.displayedItems, draggingItemId) {
        if (draggingItemId == null) {
            localItems = uiState.displayedItems
        }
    }

    LaunchedEffect(uiState.lastDeletedItem) {
        val deleted = uiState.lastDeletedItem ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = "Removed \"${deleted.title}\"",
            actionLabel = "Undo",
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) {
            onUndoDelete()
        } else {
            onClearLastDeleted()
        }
    }

    Scaffold(
        containerColor = RoadmapColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = RoadmapColors.Background
                ),
                title = {
                    Column {
                        Text(
                            text = "CS Roadmap",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "${uiState.summary.completedCount} of ${uiState.summary.totalCount} milestones done",
                            style = MaterialTheme.typography.bodyMedium,
                            color = RoadmapColors.TextMuted,
                            fontSize = 12.sp
                        )
                    }
                },
                actions = {
                    EditRoadmapToggleButton(
                        isEditMode = uiState.isEditMode,
                        onClick = onToggleEditMode,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onOpenAddDialog,
                containerColor = RoadmapColors.AccentCyan,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add milestone"
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "hero_summary") {
                ProgressHeroCard(summary = uiState.summary)
            }

            if (uiState.isEditMode) {
                item(key = "edit_banner") {
                    EditRoadmapBanner(
                        onPinWidget = {
                            val message = onRequestPinWidget()
                            if (message != null) {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(message)
                                }
                            }
                        }
                    )
                }
            } else {
                item(key = "filter_row") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(StatusFilter.entries) { filter ->
                            val selected = uiState.selectedFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectFilter(filter) },
                                label = { Text(filter.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoadmapColors.AccentCyanSoft,
                                    selectedLabelColor = RoadmapColors.AccentCyan,
                                    containerColor = RoadmapColors.Surface,
                                    labelColor = RoadmapColors.TextMuted
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = RoadmapColors.GlassBorder,
                                    selectedBorderColor = RoadmapColors.AccentCyan
                                )
                            )
                        }
                    }
                }
            }

            if (uiState.isLoaded && localItems.isEmpty()) {
                item(key = "empty_state") {
                    EmptyMilestonesCard(
                        hasAnyItems = uiState.items.isNotEmpty(),
                        onAddClick = onOpenAddDialog
                    )
                }
            } else {
                itemsIndexed(
                    items = localItems,
                    key = { _, item -> "milestone_${item.id}" }
                ) { index, item ->
                    val isDragging = draggingItemId == item.id
                    val canReorder = uiState.isEditMode && uiState.selectedFilter == StatusFilter.ALL

                    MilestoneCard(
                        item = item,
                        isEditMode = canReorder,
                        isFirst = index == 0,
                        isLast = index == localItems.lastIndex,
                        isDragging = isDragging,
                        dragOffsetY = if (isDragging) dragOffsetY else 0f,
                        modifier = Modifier
                            .then(
                                if (isDragging) {
                                    Modifier.zIndex(1f)
                                } else {
                                    Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)
                                }
                            ),
                        dragHandleModifier = if (canReorder) {
                            Modifier.pointerInput(item.id) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        draggingItemId = item.id
                                        dragOffsetY = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetY += dragAmount.y
                                        val activeId = draggingItemId ?: return@detectDragGesturesAfterLongPress
                                        val currentKey = "milestone_$activeId"
                                        val visibleItems = listState.layoutInfo.visibleItemsInfo
                                        val draggedInfo = visibleItems.firstOrNull { it.key == currentKey }
                                            ?: return@detectDragGesturesAfterLongPress
                                        val draggedCenter = draggedInfo.offset + dragOffsetY + draggedInfo.size / 2f
                                        val targetInfo = visibleItems.firstOrNull { candidate ->
                                            val candidateKey = candidate.key as? String ?: return@firstOrNull false
                                            candidateKey.startsWith("milestone_") &&
                                                candidateKey != currentKey &&
                                                draggedCenter in candidate.offset.toFloat()..(candidate.offset + candidate.size).toFloat()
                                        } ?: return@detectDragGesturesAfterLongPress

                                        val targetId = (targetInfo.key as String)
                                            .removePrefix("milestone_")
                                            .toLongOrNull() ?: return@detectDragGesturesAfterLongPress
                                        val fromIndex = localItems.indexOfFirst { it.id == activeId }
                                        val toIndex = localItems.indexOfFirst { it.id == targetId }
                                        if (fromIndex != -1 && toIndex != -1 && fromIndex != toIndex) {
                                            localItems = localItems.toMutableList().apply {
                                                add(toIndex, removeAt(fromIndex))
                                            }
                                            dragOffsetY -= (targetInfo.offset - draggedInfo.offset)
                                        }
                                    },
                                    onDragEnd = {
                                        val reorderedIds = localItems.map { it.id }
                                        draggingItemId = null
                                        dragOffsetY = 0f
                                        latestOnReorder(reorderedIds)
                                    },
                                    onDragCancel = {
                                        val reorderedIds = localItems.map { it.id }
                                        draggingItemId = null
                                        dragOffsetY = 0f
                                        latestOnReorder(reorderedIds)
                                    }
                                )
                            }
                        } else {
                            Modifier
                        },
                        onToggleDone = { onToggleDone(item.id) },
                        onCycleStatus = { onCycleStatus(item.id) },
                        onEdit = { onOpenEditDialog(item) },
                        onMoveUp = { onMoveUp(item.id) },
                        onMoveDown = { onMoveDown(item.id) },
                        onDelete = { onDeleteItem(item.id) }
                    )
                }
            }
        }
    }

    if (uiState.isDialogOpen) {
        AddEditMilestoneDialog(
            editingItem = uiState.editingItem,
            onDismiss = onDismissDialog,
            onSave = onSaveMilestone
        )
    }
}

@Composable
private fun EditRoadmapToggleButton(
    isEditMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isEditMode) RoadmapColors.AccentCyan else RoadmapColors.SurfaceElevated,
        border = BorderStroke(
            width = 1.dp,
            color = if (isEditMode) RoadmapColors.AccentCyan else RoadmapColors.GlassBorder
        ),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Icon(
                imageVector = if (isEditMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                contentDescription = null,
                tint = if (isEditMode) MaterialTheme.colorScheme.onPrimary else RoadmapColors.TextPrimary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isEditMode) "Done" else "Edit Roadmap",
                style = MaterialTheme.typography.labelMedium,
                color = if (isEditMode) MaterialTheme.colorScheme.onPrimary else RoadmapColors.TextPrimary
            )
        }
    }
}

@Composable
private fun ProgressHeroCard(summary: RoadmapSummary) {
    val brush = Brush.linearGradient(
        colors = listOf(Color(0xFF142034), Color(0xFF0E1625))
    )
    Surface(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, RoadmapColors.GlassBorder),
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(brush)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CURRENT FOCUS",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoadmapColors.AccentCyan
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = summary.currentInProgress?.title ?: when {
                            summary.totalCount == 0 -> "Add your first CS milestone"
                            summary.completedCount == summary.totalCount -> "All milestones complete"
                            else -> "Tap a status pill to start a topic"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "${summary.progressPercent}%",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = RoadmapColors.AccentCyan
                )
            }

            LinearProgressIndicator(
                progress = { summary.progressFraction },
                color = RoadmapColors.AccentCyan,
                trackColor = RoadmapColors.ProgressTrack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(6.dp))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryCounterPill(
                    label = "Done",
                    count = summary.completedCount,
                    color = RoadmapColors.AccentEmerald
                )
                SummaryCounterPill(
                    label = "In Progress",
                    count = summary.inProgressCount,
                    color = RoadmapColors.AccentAmber
                )
                SummaryCounterPill(
                    label = "Todo",
                    count = summary.todoCount,
                    color = RoadmapColors.TextMuted
                )
            }
        }
    }
}

@Composable
private fun SummaryCounterPill(
    label: String,
    count: Int,
    color: Color
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        Text(
            text = "$count $label",
            style = MaterialTheme.typography.labelMedium,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun EditRoadmapBanner(onPinWidget: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = RoadmapColors.AccentCyanSoft,
        border = BorderStroke(1.dp, RoadmapColors.AccentCyan.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Hold drag handle or use arrows to reorder",
                style = MaterialTheme.typography.bodyMedium,
                color = RoadmapColors.TextPrimary,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onPinWidget) {
                Icon(
                    imageVector = Icons.Rounded.Widgets,
                    contentDescription = null,
                    tint = RoadmapColors.AccentCyan,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Pin Widget",
                    color = RoadmapColors.AccentCyan,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun MilestoneCard(
    item: RoadmapItem,
    isEditMode: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    isDragging: Boolean,
    dragOffsetY: Float,
    modifier: Modifier = Modifier,
    dragHandleModifier: Modifier = Modifier,
    onToggleDone: () -> Unit,
    onCycleStatus: () -> Unit,
    onEdit: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    val isDone = item.status == RoadmapStatus.DONE
    val isInProgress = item.status == RoadmapStatus.IN_PROGRESS
    val borderColor = when {
        isDragging -> RoadmapColors.AccentCyan
        isInProgress -> RoadmapColors.AccentAmber.copy(alpha = 0.45f)
        else -> RoadmapColors.GlassBorder
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isDragging) RoadmapColors.SurfaceElevated else RoadmapColors.Surface,
        border = BorderStroke(if (isDragging) 1.5.dp else 1.dp, borderColor),
        shadowElevation = if (isDragging) 10.dp else 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { translationY = dragOffsetY }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !isEditMode, onClick = onEdit)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isEditMode) {
                Icon(
                    imageVector = Icons.Rounded.DragHandle,
                    contentDescription = "Drag to reorder ${item.title}",
                    tint = RoadmapColors.TextMuted,
                    modifier = dragHandleModifier
                        .padding(horizontal = 6.dp, vertical = 8.dp)
                        .size(22.dp)
                )
            } else {
                Checkbox(
                    checked = isDone,
                    onCheckedChange = { onToggleDone() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = RoadmapColors.AccentEmerald,
                        uncheckedColor = RoadmapColors.TextMuted,
                        checkmarkColor = Color(0xFF042217)
                    )
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp, end = 6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 15.sp,
                    color = if (isDone) RoadmapColors.TextMuted else RoadmapColors.TextPrimary,
                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = RoadmapColors.SurfaceElevated
                    ) {
                        Text(
                            text = item.category,
                            style = MaterialTheme.typography.labelMedium,
                            color = RoadmapColors.TextMuted,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    StatusPill(
                        status = item.status,
                        onClick = onCycleStatus
                    )
                }
            }

            if (isEditMode) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = onMoveUp,
                        enabled = !isFirst,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Move up",
                            tint = if (isFirst) RoadmapColors.GlassBorder else RoadmapColors.TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onMoveDown,
                        enabled = !isLast,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Move down",
                            tint = if (isLast) RoadmapColors.GlassBorder else RoadmapColors.TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit ${item.title}",
                        tint = RoadmapColors.AccentCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete ${item.title}",
                        tint = RoadmapColors.Danger,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusPill(
    status: RoadmapStatus,
    onClick: () -> Unit
) {
    val (bg, fg) = when (status) {
        RoadmapStatus.TODO -> Color(0xFF1E293B) to RoadmapColors.TextSecondary
        RoadmapStatus.IN_PROGRESS -> RoadmapColors.AccentAmberSoft to RoadmapColors.AccentAmber
        RoadmapStatus.DONE -> RoadmapColors.AccentEmeraldSoft to RoadmapColors.AccentEmerald
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun EmptyMilestonesCard(
    hasAnyItems: Boolean,
    onAddClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = RoadmapColors.Surface,
        border = BorderStroke(1.dp, RoadmapColors.GlassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (hasAnyItems) "No milestones match this filter" else "Your roadmap is empty",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = if (hasAnyItems) {
                    "Switch filters or add a new CS topic."
                } else {
                    "Add Computer Science topics to track them on your home-screen widget."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = RoadmapColors.TextMuted
            )
            if (!hasAnyItems) {
                TextButton(onClick = onAddClick) {
                    Text("Add Milestone", color = RoadmapColors.AccentCyan)
                }
            }
        }
    }
}
