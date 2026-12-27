package com.theluckynd.roadmap.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import com.theluckynd.roadmap.data.FlowchartBitmapBudget
import com.theluckynd.roadmap.data.FlowchartNode
import com.theluckynd.roadmap.data.FlowchartTier
import com.theluckynd.roadmap.data.RoadmapStatus

data class RenderedFlowchartTier(
    val id: Long,
    val phaseName: String,
    val bitmap: Bitmap,
    val widthPx: Int,
    val heightPx: Int
)

/**
 * Renders each CS roadmap flowchart tier as a compact strict monochrome RGB_565 Bitmap strip
 * so Android RemoteViews stays lightweight and scrolls smoothly on OxygenOS.
 */
object FlowchartBitmapRenderer {

    private const val COLOR_BG = 0xFF111111.toInt()
    private const val COLOR_WHITE = 0xFFFFFFFF.toInt()
    private const val COLOR_BLACK = 0xFF000000.toInt()
    private const val COLOR_ACTIVE_FILL = 0xFF111111.toInt()
    private const val COLOR_UPCOMING_FILL = 0xFF0A0A0A.toInt()
    private const val COLOR_MUTED_BORDER = 0xFF444444.toInt()
    private const val COLOR_MUTED_TEXT = 0xFF888888.toInt()

    fun renderAll(tiers: List<FlowchartTier>): List<RenderedFlowchartTier> {
        val capped = FlowchartBitmapBudget.capTiers(tiers)
        if (capped.isEmpty()) return emptyList()
        val widthPx = FlowchartBitmapBudget.computeWidthPx(capped)
        return capped.map { tier -> renderTier(tier, widthPx) }
    }

    fun renderTier(tier: FlowchartTier, widthPx: Int): RenderedFlowchartTier {
        val scale = widthPx / FlowchartBitmapBudget.NOMINAL_WIDTH_DP
        val heightPx = FlowchartBitmapBudget.estimateHeightPx(tier, widthPx)

        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.RGB_565)
        val canvas = Canvas(bitmap)
        canvas.drawColor(COLOR_BG)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val phaseTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 9f * scale
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        val nodeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 10f * scale
            textAlign = Paint.Align.CENTER
        }

        val centerX = widthPx / 2f
        val lineStroke = (1.5f * scale).coerceAtLeast(1.5f)
        val activeBorder = 2f * scale
        val mutedBorder = 1f * scale
        val phaseHeight = 18f * scale
        val phaseTop = 7f * scale
        val phaseBottom = phaseTop + phaseHeight
        val padX = 10f * scale
        val arrowHalfW = 3f * scale
        val arrowH = 4f * scale

        // 1. Incoming vertical connector stem from previous tier (seam at y = 0).
        if (tier.hasIncomingStem) {
            strokePaint.color = connectorColor(tier.incomingStemActive)
            strokePaint.strokeWidth = lineStroke
            canvas.drawLine(centerX, 0f, centerX, phaseTop - arrowH, strokePaint)
            drawDownArrow(canvas, centerX, phaseTop, arrowHalfW, arrowH, connectorColor(tier.incomingStemActive), arrowPaint)
        }

        // 2. Phase pill node.
        val phaseLabel = ellipsize(
            "PHASE ${tier.phaseIndex} · ${tier.phaseName.uppercase()}",
            phaseTextPaint,
            widthPx - 56f * scale
        )
        val phaseWidth = (phaseTextPaint.measureText(phaseLabel) + 26f * scale)
            .coerceIn(104f * scale, widthPx - 24f * scale)
        val phaseRect = RectF(
            centerX - phaseWidth / 2f,
            phaseTop,
            centerX + phaseWidth / 2f,
            phaseBottom
        )
        drawNodeBox(
            canvas = canvas,
            rect = phaseRect,
            radius = phaseHeight / 2f,
            status = tier.phaseStatus,
            fillPaint = fillPaint,
            strokePaint = strokePaint,
            activeBorderWidth = activeBorder,
            mutedBorderWidth = mutedBorder
        )
        phaseTextPaint.color = textColor(tier.phaseStatus)
        drawCenteredText(canvas, phaseLabel, phaseRect, phaseTextPaint)

        // 3. Branching child node rows.
        var previousRowBottom = phaseBottom
        var previousRowActive = tier.phaseStatus != RoadmapStatus.TODO

        val rowStep = (FlowchartBitmapBudget.BRANCH_CONNECTOR_HEIGHT_DP + FlowchartBitmapBudget.CHILD_ROW_HEIGHT_DP) * scale
        val connectorSpan = FlowchartBitmapBudget.BRANCH_CONNECTOR_HEIGHT_DP * scale
        val nodeBoxHeight = (FlowchartBitmapBudget.CHILD_ROW_HEIGHT_DP - 4f) * scale
        val colGap = 10f * scale
        val boxCorner = 7f * scale

        tier.childRows.forEachIndexed { rowIndex, rowNodes ->
            val connectorTop = previousRowBottom
            val nodeTop = connectorTop + connectorSpan
            val nodeBottom = nodeTop + nodeBoxHeight
            val splitY = connectorTop + connectorSpan * 0.42f

            val hasActiveChild = rowNodes.any { it.isActiveOrDone }
            val stemColor = connectorColor(previousRowActive || hasActiveChild)

            if (rowNodes.size == 1) {
                val node = rowNodes[0]
                val branchColor = connectorColor(node.isActiveOrDone)
                strokePaint.color = branchColor
                strokePaint.strokeWidth = lineStroke
                canvas.drawLine(centerX, connectorTop, centerX, nodeTop - arrowH, strokePaint)
                drawDownArrow(canvas, centerX, nodeTop, arrowHalfW, arrowH, branchColor, arrowPaint)

                val singleWidth = (widthPx - padX * 2f).coerceAtMost(240f * scale)
                val rect = RectF(
                    centerX - singleWidth / 2f,
                    nodeTop,
                    centerX + singleWidth / 2f,
                    nodeBottom
                )
                drawChildNode(
                    canvas = canvas,
                    node = node,
                    rect = rect,
                    radius = boxCorner,
                    fillPaint = fillPaint,
                    strokePaint = strokePaint,
                    textPaint = nodeTextPaint,
                    activeBorder = activeBorder,
                    mutedBorder = mutedBorder,
                    scale = scale
                )
            } else {
                val cellWidth = (widthPx - padX * 2f - colGap) / 2f
                val leftRect = RectF(padX, nodeTop, padX + cellWidth, nodeBottom)
                val rightRect = RectF(padX + cellWidth + colGap, nodeTop, widthPx - padX, nodeBottom)
                val rects = listOf(leftRect, rightRect)

                // Vertical trunk down from previous row to branch bar.
                strokePaint.color = stemColor
                strokePaint.strokeWidth = lineStroke
                canvas.drawLine(centerX, connectorTop, centerX, splitY, strokePaint)

                rowNodes.forEachIndexed { colIndex, node ->
                    val rect = rects[colIndex]
                    val colCenterX = rect.centerX()
                    val branchColor = connectorColor(node.isActiveOrDone)
                    strokePaint.color = branchColor
                    strokePaint.strokeWidth = lineStroke
                    canvas.drawLine(centerX, splitY, colCenterX, splitY, strokePaint)
                    canvas.drawLine(colCenterX, splitY, colCenterX, nodeTop - arrowH, strokePaint)
                    drawDownArrow(canvas, colCenterX, nodeTop, arrowHalfW, arrowH, branchColor, arrowPaint)

                    drawChildNode(
                        canvas = canvas,
                        node = node,
                        rect = rect,
                        radius = boxCorner,
                        fillPaint = fillPaint,
                        strokePaint = strokePaint,
                        textPaint = nodeTextPaint,
                        activeBorder = activeBorder,
                        mutedBorder = mutedBorder,
                        scale = scale
                    )
                }
            }

            // Converge lines below multi-node row when another row or next tier follows.
            val isLastRow = rowIndex == tier.childRows.lastIndex
            val needsBottomStem = !isLastRow || tier.hasOutgoingStem
            if (needsBottomStem) {
                val convergeActive = if (isLastRow) {
                    tier.outgoingStemActive
                } else {
                    rowNodes.any { it.status == RoadmapStatus.DONE } ||
                        tier.childRows[rowIndex + 1].any { it.isActiveOrDone }
                }
                val convergeY = if (isLastRow) {
                    nodeBottom + (heightPx - nodeBottom) * 0.45f
                } else {
                    nodeBottom + (rowStep - connectorSpan - nodeBoxHeight) * 0.5f + 2f * scale
                }
                val targetBottomY = if (isLastRow) heightPx.toFloat() else nodeBottom + 4f * scale

                if (rowNodes.size == 1) {
                    strokePaint.color = connectorColor(convergeActive)
                    strokePaint.strokeWidth = lineStroke
                    canvas.drawLine(centerX, nodeBottom, centerX, targetBottomY, strokePaint)
                } else {
                    val leftCenterX = padX + ((widthPx - padX * 2f - colGap) / 2f) / 2f
                    val rightCenterX = widthPx - leftCenterX
                    strokePaint.strokeWidth = lineStroke

                    val leftColor = connectorColor(convergeActive && rowNodes[0].status == RoadmapStatus.DONE)
                    val rightColor = connectorColor(convergeActive && rowNodes[1].status == RoadmapStatus.DONE)
                    val trunkColor = connectorColor(convergeActive)

                    strokePaint.color = leftColor
                    canvas.drawLine(leftCenterX, nodeBottom, leftCenterX, convergeY, strokePaint)
                    canvas.drawLine(leftCenterX, convergeY, centerX, convergeY, strokePaint)

                    strokePaint.color = rightColor
                    canvas.drawLine(rightCenterX, nodeBottom, rightCenterX, convergeY, strokePaint)
                    canvas.drawLine(rightCenterX, convergeY, centerX, convergeY, strokePaint)

                    strokePaint.color = trunkColor
                    canvas.drawLine(centerX, convergeY, centerX, targetBottomY, strokePaint)
                }
                previousRowActive = convergeActive
            }

            previousRowBottom = nodeBottom + 4f * scale
        }

        return RenderedFlowchartTier(
            id = tier.id,
            phaseName = tier.phaseName,
            bitmap = bitmap,
            widthPx = widthPx,
            heightPx = heightPx
        )
    }

    private fun drawChildNode(
        canvas: Canvas,
        node: FlowchartNode,
        rect: RectF,
        radius: Float,
        fillPaint: Paint,
        strokePaint: Paint,
        textPaint: TextPaint,
        activeBorder: Float,
        mutedBorder: Float,
        scale: Float
    ) {
        drawNodeBox(
            canvas = canvas,
            rect = rect,
            radius = radius,
            status = node.status,
            fillPaint = fillPaint,
            strokePaint = strokePaint,
            activeBorderWidth = activeBorder,
            mutedBorderWidth = mutedBorder
        )

        val prefix = when (node.status) {
            RoadmapStatus.DONE -> "✓ "
            RoadmapStatus.IN_PROGRESS -> "▸ "
            RoadmapStatus.TODO -> ""
        }
        textPaint.color = textColor(node.status)
        textPaint.typeface = if (node.status == RoadmapStatus.TODO) {
            Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        } else {
            Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val label = ellipsize(prefix + node.title, textPaint, rect.width() - 14f * scale)
        drawCenteredText(canvas, label, rect, textPaint)
    }

    private fun drawNodeBox(
        canvas: Canvas,
        rect: RectF,
        radius: Float,
        status: RoadmapStatus,
        fillPaint: Paint,
        strokePaint: Paint,
        activeBorderWidth: Float,
        mutedBorderWidth: Float
    ) {
        when (status) {
            RoadmapStatus.DONE -> {
                fillPaint.color = COLOR_WHITE
                canvas.drawRoundRect(rect, radius, radius, fillPaint)
            }

            RoadmapStatus.IN_PROGRESS -> {
                fillPaint.color = COLOR_ACTIVE_FILL
                canvas.drawRoundRect(rect, radius, radius, fillPaint)
                strokePaint.color = COLOR_WHITE
                strokePaint.strokeWidth = activeBorderWidth
                val inset = activeBorderWidth / 2f
                canvas.drawRoundRect(
                    RectF(rect.left + inset, rect.top + inset, rect.right - inset, rect.bottom - inset),
                    radius,
                    radius,
                    strokePaint
                )
            }

            RoadmapStatus.TODO -> {
                fillPaint.color = COLOR_UPCOMING_FILL
                canvas.drawRoundRect(rect, radius, radius, fillPaint)
                strokePaint.color = COLOR_MUTED_BORDER
                strokePaint.strokeWidth = mutedBorderWidth
                val inset = mutedBorderWidth / 2f
                canvas.drawRoundRect(
                    RectF(rect.left + inset, rect.top + inset, rect.right - inset, rect.bottom - inset),
                    radius,
                    radius,
                    strokePaint
                )
            }
        }
    }

    private fun drawDownArrow(
        canvas: Canvas,
        tipX: Float,
        tipY: Float,
        halfWidth: Float,
        height: Float,
        color: Int,
        paint: Paint
    ) {
        paint.color = color
        val path = Path().apply {
            moveTo(tipX, tipY)
            lineTo(tipX - halfWidth, tipY - height)
            lineTo(tipX + halfWidth, tipY - height)
            close()
        }
        canvas.drawPath(path, paint)
    }

    private fun drawCenteredText(canvas: Canvas, text: String, rect: RectF, paint: TextPaint) {
        val fm = paint.fontMetrics
        val baseline = rect.centerY() - (fm.ascent + fm.descent) / 2f
        canvas.drawText(text, rect.centerX(), baseline, paint)
    }

    private fun ellipsize(text: String, paint: TextPaint, maxWidth: Float): String =
        TextUtils.ellipsize(text, paint, maxWidth.coerceAtLeast(16f), TextUtils.TruncateAt.END)
            .toString()

    private fun connectorColor(active: Boolean): Int =
        if (active) COLOR_WHITE else COLOR_MUTED_BORDER

    private fun textColor(status: RoadmapStatus): Int = when (status) {
        RoadmapStatus.DONE -> COLOR_BLACK
        RoadmapStatus.IN_PROGRESS -> COLOR_WHITE
        RoadmapStatus.TODO -> COLOR_MUTED_TEXT
    }
}
