package com.theluckynd.roadmap.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.theluckynd.roadmap.MainActivity
import com.theluckynd.roadmap.R
import com.theluckynd.roadmap.data.RoadmapItem
import com.theluckynd.roadmap.data.RoadmapRepository
import com.theluckynd.roadmap.data.RoadmapSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class RoadmapWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_SIZE, MEDIUM_SIZE, LARGE_SIZE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val items = withContext(Dispatchers.IO) {
            RoadmapRepository.getInstance(context).getItems()
        }
        val summary = RoadmapSummary.fromItems(items)
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_OPEN_ROADMAP
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val editRoadmapIntent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_EDIT_ROADMAP
            putExtra(MainActivity.EXTRA_OPEN_EDIT_MODE, true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        provideContent {
            WidgetContent(
                summary = summary,
                openAppIntent = openAppIntent,
                editRoadmapIntent = editRoadmapIntent
            )
        }
    }

    @Composable
    private fun WidgetContent(
        summary: RoadmapSummary,
        openAppIntent: Intent,
        editRoadmapIntent: Intent
    ) {
        val size = LocalSize.current
        when {
            size.width < MEDIUM_SIZE.width || size.height < MEDIUM_SIZE.height -> {
                CompactWidget(
                    summary = summary,
                    openAppIntent = openAppIntent,
                    editRoadmapIntent = editRoadmapIntent
                )
            }

            size.height >= LARGE_SIZE.height -> {
                ExpandedWidget(
                    summary = summary,
                    openAppIntent = openAppIntent,
                    editRoadmapIntent = editRoadmapIntent,
                    showUpcomingCategories = true
                )
            }

            else -> {
                ExpandedWidget(
                    summary = summary,
                    openAppIntent = openAppIntent,
                    editRoadmapIntent = editRoadmapIntent,
                    showUpcomingCategories = false
                )
            }
        }
    }

    @Composable
    private fun CompactWidget(
        summary: RoadmapSummary,
        openAppIntent: Intent,
        editRoadmapIntent: Intent
    ) {
        val current = summary.currentInProgress
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ImageProvider(R.drawable.widget_glass_bg))
                .clickable(actionStartActivity(openAppIntent))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CS ROADMAP",
                    style = TextStyle(
                        color = TextMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )
                Text(
                    text = "Edit",
                    style = TextStyle(
                        color = TextAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier
                        .background(ImageProvider(R.drawable.widget_action_bg))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                        .clickable(actionStartActivity(editRoadmapIntent))
                )
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            if (current != null) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_check_active),
                        contentDescription = "Mark done",
                        modifier = GlanceModifier
                            .size(18.dp)
                            .clickable(
                                actionRunCallback<ToggleMilestoneAction>(
                                    actionParametersOf(MilestoneIdKey to current.id)
                                )
                            )
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Text(
                        text = current.title,
                        style = TextStyle(
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 2,
                        modifier = GlanceModifier.defaultWeight()
                    )
                }
            } else {
                Text(
                    text = emptyFocusTitle(summary),
                    style = TextStyle(
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 2
                )
            }

            Spacer(modifier = GlanceModifier.defaultWeight())

            ProgressRow(summary = summary, compact = true)
        }
    }

    @Composable
    private fun ExpandedWidget(
        summary: RoadmapSummary,
        openAppIntent: Intent,
        editRoadmapIntent: Intent,
        showUpcomingCategories: Boolean
    ) {
        val outerPadding = if (showUpcomingCategories) 16.dp else 12.dp
        val sectionGap = if (showUpcomingCategories) 10.dp else 6.dp

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ImageProvider(R.drawable.widget_glass_bg))
                .clickable(actionStartActivity(openAppIntent))
                .padding(outerPadding)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = "CS ROADMAP",
                        style = TextStyle(
                            color = TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    if (showUpcomingCategories) {
                        Text(
                            text = "${summary.completedCount} of ${summary.totalCount} completed",
                            style = TextStyle(
                                color = TextSubtle,
                                fontSize = 11.sp
                            ),
                            maxLines = 1
                        )
                    }
                }
                EditRoadmapButton(
                    label = if (showUpcomingCategories) "Edit Roadmap" else "Edit",
                    intent = editRoadmapIntent
                )
            }

            Spacer(modifier = GlanceModifier.height(sectionGap))

            CurrentTopicCard(
                summary = summary,
                expanded = showUpcomingCategories
            )

            Spacer(modifier = GlanceModifier.height(sectionGap))

            Text(
                text = "NEXT UP",
                style = TextStyle(
                    color = TextSubtle,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )

            Spacer(modifier = GlanceModifier.height(if (showUpcomingCategories) 5.dp else 3.dp))

            if (summary.upcoming.isEmpty()) {
                Text(
                    text = if (summary.totalCount == 0) {
                        "Tap Edit Roadmap to add milestones"
                    } else if (summary.completedCount == summary.totalCount) {
                        "All milestones complete"
                    } else {
                        "No additional upcoming milestones"
                    },
                    style = TextStyle(
                        color = TextMuted,
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
            } else {
                summary.upcoming.forEachIndexed { index, item ->
                    UpcomingRow(
                        item = item,
                        showCategory = showUpcomingCategories
                    )
                    if (index == 0 && summary.upcoming.size > 1) {
                        Spacer(
                            modifier = GlanceModifier.height(
                                if (showUpcomingCategories) 6.dp else 3.dp
                            )
                        )
                    }
                }
            }

            Spacer(modifier = GlanceModifier.defaultWeight())

            ProgressRow(summary = summary, compact = false)
        }
    }

    @Composable
    private fun EditRoadmapButton(label: String, intent: Intent) {
        Box(
            modifier = GlanceModifier
                .background(ImageProvider(R.drawable.widget_action_bg))
                .clickable(actionStartActivity(intent))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = TextStyle(
                    color = TextPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
    }

    @Composable
    private fun CurrentTopicCard(summary: RoadmapSummary, expanded: Boolean) {
        val current = summary.currentInProgress
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(ImageProvider(R.drawable.widget_focus_bg))
                .padding(horizontal = 10.dp, vertical = if (expanded) 10.dp else 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (current != null) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_check_active),
                    contentDescription = "Mark ${current.title} done",
                    modifier = GlanceModifier
                        .size(if (expanded) 22.dp else 18.dp)
                        .clickable(
                            actionRunCallback<ToggleMilestoneAction>(
                                actionParametersOf(MilestoneIdKey to current.id)
                            )
                        )
                )
                Spacer(modifier = GlanceModifier.width(8.dp))
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = "IN PROGRESS · ${current.category.uppercase()}",
                        style = TextStyle(
                            color = TextAccent,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = current.title,
                        style = TextStyle(
                            color = TextPrimary,
                            fontSize = if (expanded) 15.sp else 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            } else {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = "IN PROGRESS",
                        style = TextStyle(
                            color = TextAccent,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = emptyFocusTitle(summary),
                        style = TextStyle(
                            color = TextPrimary,
                            fontSize = if (expanded) 14.sp else 12.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }

    @Composable
    private fun UpcomingRow(item: RoadmapItem, showCategory: Boolean) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_check_idle),
                contentDescription = "Mark ${item.title} done",
                modifier = GlanceModifier
                    .size(if (showCategory) 17.dp else 15.dp)
                    .clickable(
                        actionRunCallback<ToggleMilestoneAction>(
                            actionParametersOf(MilestoneIdKey to item.id)
                        )
                    )
            )
            Spacer(modifier = GlanceModifier.width(7.dp))
            Text(
                text = item.title,
                style = TextStyle(
                    color = TextSecondary,
                    fontSize = if (showCategory) 12.sp else 11.sp
                ),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            if (showCategory) {
                Spacer(modifier = GlanceModifier.width(6.dp))
                Text(
                    text = item.category,
                    style = TextStyle(
                        color = TextMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier
                        .background(ImageProvider(R.drawable.widget_chip_bg))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }

    @Composable
    private fun ProgressRow(summary: RoadmapSummary, compact: Boolean) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LinearProgressIndicator(
                progress = summary.progressFraction,
                modifier = GlanceModifier
                    .defaultWeight()
                    .height(if (compact) 5.dp else 6.dp)
                    .cornerRadius(4.dp),
                color = AccentCyan,
                backgroundColor = ProgressTrack
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            Text(
                text = if (compact) {
                    "${summary.progressPercent}%"
                } else {
                    "${summary.completedCount}/${summary.totalCount} · ${summary.progressPercent}%"
                },
                style = TextStyle(
                    color = TextPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
    }

    private fun emptyFocusTitle(summary: RoadmapSummary): String = when {
        summary.totalCount == 0 -> "Add your first milestone"
        summary.completedCount == summary.totalCount -> "All caught up!"
        else -> "No topic in progress"
    }

    companion object {
        val COMPACT_SIZE = DpSize(140.dp, 90.dp)
        val MEDIUM_SIZE = DpSize(220.dp, 110.dp)
        val LARGE_SIZE = DpSize(250.dp, 200.dp)

        private val AccentCyan = ColorProvider(Color(0xFF38BDF8))
        private val ProgressTrack = ColorProvider(Color(0x33FFFFFF))
        private val TextPrimary = ColorProvider(Color(0xFFF8FAFC))
        private val TextSecondary = ColorProvider(Color(0xFFCBD5E1))
        private val TextMuted = ColorProvider(Color(0xFF94A3B8))
        private val TextSubtle = ColorProvider(Color(0xFF64748B))
        private val TextAccent = ColorProvider(Color(0xFF7DD3FC))
    }
}
