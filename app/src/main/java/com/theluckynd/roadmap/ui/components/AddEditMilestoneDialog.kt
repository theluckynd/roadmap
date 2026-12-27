package com.theluckynd.roadmap.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.theluckynd.roadmap.data.RoadmapCategories
import com.theluckynd.roadmap.data.RoadmapItem
import com.theluckynd.roadmap.data.RoadmapStatus
import com.theluckynd.roadmap.ui.theme.RoadmapColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditMilestoneDialog(
    editingItem: RoadmapItem?,
    onDismiss: () -> Unit,
    onSave: (title: String, category: String, status: RoadmapStatus) -> Unit
) {
    var title by remember(editingItem) { mutableStateOf(editingItem?.title.orEmpty()) }
    var category by remember(editingItem) {
        mutableStateOf(editingItem?.category ?: RoadmapCategories.suggestions.first())
    }
    var status by remember(editingItem) {
        mutableStateOf(editingItem?.status ?: RoadmapStatus.TODO)
    }
    var titleError by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = RoadmapColors.White,
        unfocusedBorderColor = RoadmapColors.MutedBorder,
        focusedLabelColor = RoadmapColors.White,
        unfocusedLabelColor = RoadmapColors.MutedText,
        focusedTextColor = RoadmapColors.White,
        unfocusedTextColor = RoadmapColors.White,
        focusedPlaceholderColor = RoadmapColors.MutedText,
        unfocusedPlaceholderColor = RoadmapColors.MutedText,
        cursorColor = RoadmapColors.White,
        errorBorderColor = RoadmapColors.White,
        errorLabelColor = RoadmapColors.White,
        errorSupportingTextColor = RoadmapColors.White
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RoadmapColors.ActiveFill,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = if (editingItem == null) "Add Milestone" else "Edit Milestone",
                style = MaterialTheme.typography.titleMedium,
                color = RoadmapColors.White
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (titleError && it.isNotBlank()) titleError = false
                    },
                    label = { Text("Title") },
                    placeholder = { Text("e.g., Virtual Memory & Paging") },
                    singleLine = true,
                    isError = titleError,
                    supportingText = if (titleError) {
                        { Text("Please enter a milestone title.") }
                    } else {
                        null
                    },
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Phase / Category") },
                    placeholder = { Text("e.g., Systems") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    RoadmapCategories.suggestions.forEach { preset ->
                        val selected = category.equals(preset, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { category = preset },
                            label = { Text(preset, style = MaterialTheme.typography.labelMedium) },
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

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "STATUS",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoadmapColors.MutedText,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        RoadmapStatus.entries.forEach { option ->
                            val selected = status == option
                            val container = when {
                                selected && option == RoadmapStatus.DONE -> RoadmapColors.DoneFill
                                selected && option == RoadmapStatus.IN_PROGRESS -> RoadmapColors.ActiveFill
                                else -> RoadmapColors.UpcomingFill
                            }
                            val labelColor = when {
                                selected && option == RoadmapStatus.DONE -> RoadmapColors.DoneText
                                selected -> RoadmapColors.White
                                else -> RoadmapColors.MutedText
                            }
                            val border = when {
                                selected && option == RoadmapStatus.IN_PROGRESS ->
                                    BorderStroke(2.dp, RoadmapColors.White)
                                selected ->
                                    BorderStroke(1.dp, RoadmapColors.White)
                                else ->
                                    BorderStroke(1.dp, RoadmapColors.MutedBorder)
                            }
                            FilterChip(
                                selected = selected,
                                onClick = { status = option },
                                label = { Text(option.label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = container,
                                    selectedLabelColor = labelColor,
                                    containerColor = RoadmapColors.UpcomingFill,
                                    labelColor = RoadmapColors.MutedText
                                ),
                                border = border
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = RoadmapColors.MutedText)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        titleError = true
                    } else {
                        onSave(title, category.ifBlank { "Core CS" }, status)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoadmapColors.DoneFill,
                    contentColor = RoadmapColors.DoneText
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(if (editingItem == null) "Add" else "Save")
            }
        }
    )
}
