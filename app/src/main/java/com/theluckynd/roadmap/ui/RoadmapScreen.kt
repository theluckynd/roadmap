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
import androidx.compose.material3.Snackbar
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
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = RoadmapColors.ActiveFill,
                    contentColor = RoadmapColors.White,
                    actionColor = RoadmapColors.White
                )
            }
        },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = RoadmapColors.Background
                ),
                title = {
                    Column {
                        Text(
                            text = "CS Roadmap",
                            style = MaterialTheme.typography.headlineSmall,
                            color = RoadmapColors.White
                        )
                        Text(
                            text = "${uiState.summary.completedCount} of ${uiState.summary.totalCount} milestones done",
                            style = MaterialTheme.typography.bodyMedium,
                            color = RoadmapColors.MutedText,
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
                containerColor = RoadmapColors.DoneFill,
                contentColor = RoadmapColors.DoneText,
                shape = RoundedCornerShape(14.dp)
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
            )
        ) {
            item(key = "hero_summary") {
                ProgressHeroCard(summary = uiState.summary)
                Spacer(modifier = Modifier.height(12.dp))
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
                    Spacer(modifier = Modifier.height(12.dp))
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
                                    selectedContainerColor = RoadmapColors.DoneFill,
                                    selectedLabelColor = RoadmapColors.DoneText,
                                    containerColor = RoadmapColors.UpcomingFill,
                                    labelColor = RoadmapColors.MutedText
                                ),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (selected) RoadmapColors.White else RoadmapColors.MutedBorder
                                )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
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
                    val nextItem = localItems.getOrNull(index + 1)
                    val outgoingActive = item.status == RoadmapStatus.DONE ||
                        (nextItem != null && nextItem.status != RoadmapStatus.TODO)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isDragging) {
                                    Modifier.zIndex(1f)
                                } else {
                                    Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)
                                }
                            )
                    ) {
                        MilestoneCard(
                            item = item,
                            isEditMode = canReorder,
                            isFirst = index == 0,
                            isLast = index == localItems.lastIndex,
                            isDragging = isDragging,
                            dragOffsetY = if (isDragging) dragOffsetY else 0f,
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

                        if (index < localItems.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(14.dp)
                                    .background(
                                        if (outgoingActive) RoadmapColors.White else RoadmapColors.MutedBorder
                                    )
                            )
                        }
                    }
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
        shape = RoundedCornerShape(10.dp),
        color = if (isEditMode) RoadmapColors.DoneFill else RoadmapColors.ActiveFill,
        border = BorderStroke(
            width = 1.dp,
            color = if (isEditMode) RoadmapColors.White else RoadmapColors.MutedBorder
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
                tint = if (isEditMode) RoadmapColors.DoneText else RoadmapColors.White,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isEditMode) "Done" else "Edit Roadmap",
                style = MaterialTheme.typography.labelMedium,
                color = if (isEditMode) RoadmapColors.DoneText else RoadmapColors.White
            )
        }
    }
}

@Composable
private fun ProgressHeroCard(summary: RoadmapSummary) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, RoadmapColors.MutedBorder),
        color = RoadmapColors.CharcoalGlass,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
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
                        color = RoadmapColors.MutedText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = summary.currentInProgress?.title ?: when {
                            summary.totalCount == 0 -> "Add your first CS milestone"
                            summary.completedCount == summary.totalCount -> "All milestones complete"
                            else -> "Tap a status pill to start a topic"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = RoadmapColors.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "${summary.progressPercent}%",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = RoadmapColors.White
                )
            }

            LinearProgressIndicator(
                progress = { summary.progressFraction },
                color = RoadmapColors.White,
                trackColor = RoadmapColors.ProgressTrack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryCounterPill(
                    label = "Done",
                    count = summary.completedCount,
                    style = RoadmapStatus.DONE
                )
                SummaryCounterPill(
                    label = "Active",
                    count = summary.inProgressCount,
                    style = RoadmapStatus.IN_PROGRESS
                )
                SummaryCounterPill(
                    label = "Locked",
                    count = summary.todoCount,
                    style = RoadmapStatus.TODO
                )
            }
        }
    }
}

@Composable
private fun SummaryCounterPill(
    label: String,
    count: Int,
    style: RoadmapStatus
) {
    val bg = when (style) {
        RoadmapStatus.DONE -> RoadmapColors.DoneFill
        RoadmapStatus.IN_PROGRESS -> RoadmapColors.ActiveFill
        RoadmapStatus.TODO -> RoadmapColors.UpcomingFill
    }
    val fg = when (style) {
        RoadmapStatus.DONE -> RoadmapColors.DoneText
        RoadmapStatus.IN_PROGRESS -> RoadmapColors.White
        RoadmapStatus.TODO -> RoadmapColors.MutedText
    }
    val border = when (style) {
        RoadmapStatus.DONE -> BorderStroke(1.dp, RoadmapColors.White)
        RoadmapStatus.IN_PROGRESS -> BorderStroke(1.5.dp, RoadmapColors.White)
        RoadmapStatus.TODO -> BorderStroke(1.dp, RoadmapColors.MutedBorder)
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = border
    ) {
        Text(
            text = "$count $label",
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun EditRoadmapBanner(onPinWidget: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = RoadmapColors.ActiveFill,
        border = BorderStroke(1.dp, RoadmapColors.White),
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
                text = "Drag handle or arrows to reorder flowchart",
                style = MaterialTheme.typography.bodyMedium,
                color = RoadmapColors.White,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onPinWidget) {
                Icon(
                    imageVector = Icons.Rounded.Widgets,
                    contentDescription = null,
                    tint = RoadmapColors.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Pin Widget",
                    color = RoadmapColors.White,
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
    dragHandleModifier: Modifier = Modifier,
    onToggleDone: () -> Unit,
    onCycleStatus: () -> Unit,
    onEdit: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    val isDone = item.status == RoadmapStatus.DONE
    val isActive = item.status == RoadmapStatus.IN_PROGRESS

    val containerColor = when {
        isDone -> RoadmapColors.DoneFill
        isActive -> RoadmapColors.ActiveFill
        else -> RoadmapColors.UpcomingFill
    }
    val primaryTextColor = when {
        isDone -> RoadmapColors.DoneText
        isActive -> RoadmapColors.White
        else -> RoadmapColors.MutedText
    }
    val secondaryTextColor = when {
        isDone -> RoadmapColors.DoneText
        isActive -> RoadmapColors.White
        else -> RoadmapColors.MutedText
    }
    val border = when {
        isDragging -> BorderStroke(2.dp, RoadmapColors.White)
        isDone -> BorderStroke(1.dp, RoadmapColors.White)
        isActive -> BorderStroke(2.dp, RoadmapColors.White)
        else -> BorderStroke(1.dp, RoadmapColors.MutedBorder)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = border,
        shadowElevation = 0.dp,
        modifier = Modifier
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
                    tint = primaryTextColor,
                    modifier = dragHandleModifier
                        .padding(horizontal = 6.dp, vertical = 8.dp)
                        .size(22.dp)
                )
            } else {
                Checkbox(
                    checked = isDone,
                    onCheckedChange = { onToggleDone() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = RoadmapColors.DoneText,
                        uncheckedColor = if (isActive) RoadmapColors.White else RoadmapColors.MutedBorder,
                        checkmarkColor = RoadmapColors.White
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
                    fontWeight = if (isDone || isActive) FontWeight.Bold else FontWeight.Normal,
                    color = primaryTextColor,
                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isDone) RoadmapColors.ActiveFill else RoadmapColors.UpcomingFill,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isDone) RoadmapColors.DoneText else RoadmapColors.MutedBorder
                        )
                    ) {
                        Text(
                            text = item.category,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isDone) RoadmapColors.White else RoadmapColors.MutedText,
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
                            tint = if (isFirst) RoadmapColors.MutedBorder else primaryTextColor,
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
                            tint = if (isLast) RoadmapColors.MutedBorder else primaryTextColor,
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
                        tint = secondaryTextColor,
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
                        tint = secondaryTextColor,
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
    val (bg, fg, borderColor, borderWidth) = when (status) {
        RoadmapStatus.DONE -> Quad(
            RoadmapColors.DoneText,
            RoadmapColors.White,
            RoadmapColors.DoneText,
            1.dp
        )
        RoadmapStatus.IN_PROGRESS -> Quad(
            RoadmapColors.ActiveFill,
            RoadmapColors.White,
            RoadmapColors.White,
            1.5.dp
        )
        RoadmapStatus.TODO -> Quad(
            RoadmapColors.UpcomingFill,
            RoadmapColors.MutedText,
            RoadmapColors.MutedBorder,
            1.dp
        )
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(6.dp),
        color = bg,
        border = BorderStroke(borderWidth, borderColor)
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

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

@Composable
private fun EmptyMilestonesCard(
    hasAnyItems: Boolean,
    onAddClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = RoadmapColors.UpcomingFill,
        border = BorderStroke(1.dp, RoadmapColors.MutedBorder),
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
                style = MaterialTheme.typography.titleMedium,
                color = RoadmapColors.White
            )
            Text(
                text = if (hasAnyItems) {
                    "Switch filters or add a new CS topic."
                } else {
                    "Add Computer Science topics to build your home-screen flowchart."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = RoadmapColors.MutedText
            )
            if (!hasAnyItems) {
                TextButton(onClick = onAddClick) {
                    Text("Add Milestone", color = RoadmapColors.White)
                }
            }
        }
    }
}
