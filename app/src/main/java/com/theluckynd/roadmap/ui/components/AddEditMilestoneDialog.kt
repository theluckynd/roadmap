package com.theluckynd.roadmap.ui.components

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
        focusedBorderColor = RoadmapColors.AccentCyan,
        unfocusedBorderColor = RoadmapColors.GlassBorder,
        focusedLabelColor = RoadmapColors.AccentCyan,
        unfocusedLabelColor = RoadmapColors.TextMuted,
        focusedTextColor = RoadmapColors.TextPrimary,
        unfocusedTextColor = RoadmapColors.TextPrimary,
        cursorColor = RoadmapColors.AccentCyan
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RoadmapColors.Surface,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = if (editingItem == null) "Add Milestone" else "Edit Milestone",
                style = MaterialTheme.typography.titleMedium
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
                    label = { Text("Category") },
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
                                selectedContainerColor = RoadmapColors.AccentCyanSoft,
                                selectedLabelColor = RoadmapColors.AccentCyan,
                                containerColor = RoadmapColors.SurfaceElevated,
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

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "STATUS",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoadmapColors.TextMuted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        RoadmapStatus.entries.forEach { option ->
                            val selected = status == option
                            val activeColor = when (option) {
                                RoadmapStatus.TODO -> RoadmapColors.TextSecondary
                                RoadmapStatus.IN_PROGRESS -> RoadmapColors.AccentAmber
                                RoadmapStatus.DONE -> RoadmapColors.AccentEmerald
                            }
                            FilterChip(
                                selected = selected,
                                onClick = { status = option },
                                label = { Text(option.label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = activeColor.copy(alpha = 0.18f),
                                    selectedLabelColor = activeColor,
                                    containerColor = RoadmapColors.SurfaceElevated,
                                    labelColor = RoadmapColors.TextMuted
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = RoadmapColors.GlassBorder,
                                    selectedBorderColor = activeColor
                                )
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = RoadmapColors.TextMuted)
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
                    containerColor = RoadmapColors.AccentCyan,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (editingItem == null) "Add" else "Save")
            }
        }
    )
}
