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
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.theluckynd.roadmap.MainActivity
import com.theluckynd.roadmap.R
import com.theluckynd.roadmap.data.RoadmapFlowchart
import com.theluckynd.roadmap.data.RoadmapRepository
import com.theluckynd.roadmap.data.RoadmapSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class RoadmapWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(SMALL_SIZE, MEDIUM_SIZE, LARGE_SIZE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val items = withContext(Dispatchers.IO) {
            RoadmapRepository.getInstance(context).getItems()
        }
        val summary = RoadmapSummary.fromItems(items)
        val renderedTiers = withContext(Dispatchers.Default) {
            val tiers = RoadmapFlowchart.fromItems(items)
            FlowchartBitmapRenderer.renderAll(tiers)
        }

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
            FlowchartWidgetContent(
                summary = summary,
                renderedTiers = renderedTiers,
                openAppIntent = openAppIntent,
                editRoadmapIntent = editRoadmapIntent
            )
        }
    }

    @Composable
    private fun FlowchartWidgetContent(
        summary: RoadmapSummary,
        renderedTiers: List<RenderedFlowchartTier>,
        openAppIntent: Intent,
        editRoadmapIntent: Intent
    ) {
        val size = LocalSize.current
        val horizontalPadding = 12.dp
        val contentWidthDp = (size.width - horizontalPadding * 2).coerceAtLeast(156.dp)
        val compact = size.height < MEDIUM_SIZE.height

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ImageProvider(R.drawable.widget_glass_bg))
                .padding(horizontal = horizontalPadding, vertical = if (compact) 10.dp else 12.dp)
        ) {
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .clickable(actionStartActivity(openAppIntent)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CS ROADMAP",
                    style = TextStyle(
                        color = TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )
                Text(
                    text = "${summary.completedCount}/${summary.totalCount} · ${summary.progressPercent}%",
                    style = TextStyle(
                        color = White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.width(8.dp))
                Box(
                    modifier = GlanceModifier
                        .background(ImageProvider(R.drawable.widget_action_bg))
                        .clickable(actionStartActivity(editRoadmapIntent))
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (size.width >= LARGE_SIZE.width) "Edit Roadmap" else "Edit",
                        style = TextStyle(
                            color = White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(if (compact) 6.dp else 8.dp))

            LinearProgressIndicator(
                progress = summary.progressFraction,
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .cornerRadius(2.dp),
                color = White,
                backgroundColor = ProgressTrack
            )

            Spacer(modifier = GlanceModifier.height(if (compact) 4.dp else 6.dp))

            if (renderedTiers.isEmpty()) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                        .clickable(actionStartActivity(editRoadmapIntent)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No milestones yet · Tap Edit",
                        style = TextStyle(
                            color = TextMuted,
                            fontSize = 11.sp
                        ),
                        maxLines = 1
                    )
                }
            } else {
                LazyColumn(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                ) {
                    items(
                        items = renderedTiers,
                        itemId = { it.id }
                    ) { tier ->
                        val heightDp = (
                            contentWidthDp.value *
                                (tier.heightPx.toFloat() / tier.widthPx.toFloat())
                            ).dp
                        Image(
                            provider = ImageProvider(tier.bitmap),
                            contentDescription = "${tier.phaseName} flowchart tier",
                            contentScale = ContentScale.Fit,
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .height(heightDp)
                                .clickable(actionStartActivity(openAppIntent))
                        )
                    }
                }
            }
        }
    }

    companion object {
        val SMALL_SIZE = DpSize(180.dp, 110.dp)
        val MEDIUM_SIZE = DpSize(280.dp, 190.dp)
        val LARGE_SIZE = DpSize(340.dp, 280.dp)

        private val White = ColorProvider(Color(0xFFFFFFFF))
        private val TextMuted = ColorProvider(Color(0xFF888888))
        private val ProgressTrack = ColorProvider(Color(0xFF222222))
    }
}
