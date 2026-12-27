package com.example.chrema.feature.budgets.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.example.chrema.feature.budgets.analytics.BudgetPacePoint
import com.example.chrema.ui.chart.NO_SCRUB_INDEX
import com.example.chrema.ui.chart.chartScrubPointerInput
import com.example.chrema.ui.chart.drawCachedPinnedLabel
import com.example.chrema.ui.chart.drawCachedSeriesWithFill
import com.example.chrema.ui.chart.populateMonotoneCubicPath
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal

internal val PACE_PLOT_HORIZONTAL_INSET = 10.dp
internal val PACE_CHART_HEIGHT = 180.dp
private const val PACE_MAX_STATIC_DOT_POINTS = 12
private const val GRID_LINE_COUNT = 3

@Composable
internal fun BudgetPaceLineChartCanvas(
    points: List<BudgetPacePoint>,
    totalDays: Int,
    isCurrentCycle: Boolean,
    limitFloat: Float,
    projectedSpend: BigDecimal?,
    yMax: Float,
    selectedIndexProvider: () -> Int,
    limitLabel: String,
    lineColor: Color,
    pointBorderColor: Color,
    gridColor: Color,
    limitColor: Color,
    idealColor: Color,
    cursorColor: Color,
    labelColor: Color,
    labelStyle: TextStyle,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val plotVerticalInset = spacing.xl + spacing.xxs
    val labelGapDp = spacing.compactGap
    val labelBackdropPadX = spacing.xs
    val labelBackdropPadY = spacing.xxs / 2
    val textMeasurer = rememberTextMeasurer()

    val dayIndices = remember(points) { IntArray(points.size) { points[it].dayIndex } }
    val actualValues = remember(points) { FloatArray(points.size) { points[it].cumulativeSpent.toFloat() } }
    val idealValues = remember(points) { FloatArray(points.size) { points[it].idealCumulative.toFloat() } }
    val projectedFloat = remember(projectedSpend) { projectedSpend?.toFloat() }

    val linePath = remember { Path() }
    val fillPath = remember { Path() }
    val horizontalInsetPx = with(androidx.compose.ui.platform.LocalDensity.current) {
        PACE_PLOT_HORIZONTAL_INSET.toPx()
    }

    Spacer(
        modifier = modifier
            .chartScrubPointerInput(
                pointCount = points.size,
                slotCount = totalDays,
                horizontalInsetPx = horizontalInsetPx,
                onSelectIndex = onSelectIndex,
            )
            .drawWithCache {
                if (dayIndices.isEmpty()) return@drawWithCache onDrawBehind {}

                val plotLeft = PACE_PLOT_HORIZONTAL_INSET.toPx()
                val plotRight = (size.width - plotLeft).coerceAtLeast(plotLeft)
                val plotTop = plotVerticalInset.toPx()
                val plotBottom = (size.height - plotTop).coerceAtLeast(plotTop)
                val plotWidth = plotRight - plotLeft
                val plotHeight = (plotBottom - plotTop).coerceAtLeast(1f)
                val denomDays = (totalDays - 1).coerceAtLeast(1).toFloat()

                val xs = FloatArray(dayIndices.size) { i ->
                    if (totalDays <= 1) {
                        plotLeft + (plotWidth / 2f)
                    } else {
                        plotLeft + (plotWidth * ((dayIndices[i] - 1).coerceAtLeast(0) / denomDays))
                    }
                }
                val ys = FloatArray(actualValues.size) { i ->
                    val normalized = (actualValues[i] / yMax).coerceIn(0f, 1f)
                    plotBottom - (normalized * plotHeight)
                }
                val idealYs = FloatArray(idealValues.size) { i ->
                    val normalized = (idealValues[i] / yMax).coerceIn(0f, 1f)
                    plotBottom - (normalized * plotHeight)
                }

                populateMonotoneCubicPath(xs, ys, xs.size, linePath)
                fillPath.rewind()
                if (xs.size > 1) {
                    fillPath.addPath(linePath)
                    fillPath.lineTo(xs.last(), plotBottom)
                    fillPath.lineTo(xs.first(), plotBottom)
                    fillPath.close()
                }

                val limitY = plotBottom - ((limitFloat / yMax).coerceIn(0f, 1f) * plotHeight)
                val dayOneIdealY = plotBottom - (((limitFloat / totalDays.coerceAtLeast(1)) / yMax).coerceIn(0f, 1f) * plotHeight)
                val projectedEndY = projectedFloat?.let {
                    plotBottom - ((it / yMax).coerceIn(0f, 1f) * plotHeight)
                }

                val gridDash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
                val limitDash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
                val idealDash = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))
                val projectedDash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 5.dp.toPx()))
                val lineStroke = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val activeFillBrush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.22f), lineColor.copy(alpha = 0f)),
                    startY = plotTop,
                    endY = plotBottom,
                )
                val trailingFillBrush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.06f), lineColor.copy(alpha = 0f)),
                    startY = plotTop,
                    endY = plotBottom,
                )
                val limitLayout = textMeasurer.measure(text = limitLabel, style = labelStyle.copy(color = labelColor))
                val gridStrokePx = 1.dp.toPx()
                val limitStrokePx = 1.25.dp.toPx()
                val idealStrokePx = 1.5.dp.toPx()
                val projectedStrokePx = 2.dp.toPx()
                val projectedDotRadius = 3.5.dp.toPx()
                val stepDotRadius = 2.5.dp.toPx()
                val stepDotHaloRadius = 4.dp.toPx()
                val idealHaloRadius = 4.5.dp.toPx()
                val idealDotRadius = 2.5.dp.toPx()
                val anchorOuterIdle = 9.dp.toPx()
                val anchorOuterScrub = 11.dp.toPx()
                val anchorBorderRadius = 6.dp.toPx()
                val anchorInnerRadius = 4.dp.toPx()
                val labelGapPx = labelGapDp.toPx()
                val padXPx = labelBackdropPadX.toPx()
                val padYPx = labelBackdropPadY.toPx()
                val labelCornerPx = 4.dp.toPx()

                onDrawBehind {
                    for (i in 0 until GRID_LINE_COUNT) {
                        val y = plotTop + (plotHeight * (i.toFloat() / (GRID_LINE_COUNT - 1)))
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), gridStrokePx, pathEffect = gridDash)
                    }
                    drawLine(limitColor, Offset(0f, limitY), Offset(size.width, limitY), limitStrokePx, pathEffect = limitDash)
                    drawCachedPinnedLabel(
                        layoutResult = limitLayout,
                        backdropColor = pointBorderColor,
                        x = plotLeft,
                        anchorY = limitY - labelGapPx,
                        backdropPadX = padXPx,
                        backdropPadY = padYPx,
                        cornerRadiusPx = labelCornerPx,
                    )
                    if (totalDays > 1) {
                        drawLine(
                            color = idealColor,
                            start = Offset(plotLeft, dayOneIdealY),
                            end = Offset(plotRight, limitY),
                            strokeWidth = idealStrokePx,
                            pathEffect = idealDash,
                        )
                    }

                    val selectedIndex = selectedIndexProvider()
                    val isScrubbing = selectedIndex in xs.indices
                    val activeIdx = if (isScrubbing) selectedIndex else xs.lastIndex
                    val activeX = xs[activeIdx]
                    val activeY = ys[activeIdx]

                    if (xs.size > 1) {
                        if (isScrubbing) {
                            clipRect(right = activeX) {
                                drawCachedSeriesWithFill(linePath, fillPath, activeFillBrush, lineColor, lineStroke)
                            }
                            clipRect(left = activeX) {
                                drawCachedSeriesWithFill(
                                    linePath = linePath,
                                    fillPath = fillPath,
                                    fillBrush = trailingFillBrush,
                                    lineColor = lineColor.copy(alpha = 0.28f),
                                    stroke = lineStroke,
                                )
                            }
                        } else {
                            drawCachedSeriesWithFill(linePath, fillPath, activeFillBrush, lineColor, lineStroke)
                        }
                    }

                    if (isCurrentCycle && (projectedEndY != null) && (dayIndices.last() < totalDays)) {
                        val alpha = if (isScrubbing) 0.25f else 0.65f
                        drawLine(
                            color = lineColor.copy(alpha = alpha),
                            start = Offset(xs.last(), ys.last()),
                            end = Offset(plotRight, projectedEndY),
                            strokeWidth = projectedStrokePx,
                            cap = StrokeCap.Round,
                            pathEffect = projectedDash,
                        )
                        drawCircle(lineColor.copy(alpha = alpha), projectedDotRadius, Offset(plotRight, projectedEndY))
                    }

                    if (xs.size <= PACE_MAX_STATIC_DOT_POINTS) {
                        for (i in xs.indices) {
                            if (i != activeIdx) {
                                val alpha = if (isScrubbing && i > activeIdx) 0.28f else 0.78f
                                val center = Offset(xs[i], ys[i])
                                drawCircle(pointBorderColor, stepDotHaloRadius, center)
                                drawCircle(lineColor.copy(alpha = alpha), stepDotRadius, center)
                            }
                        }
                    }

                    if (isScrubbing) {
                        drawLine(cursorColor, Offset(activeX, plotTop), Offset(activeX, plotBottom), gridStrokePx, pathEffect = gridDash)
                        val idealCenter = Offset(activeX, idealYs[activeIdx])
                        drawCircle(pointBorderColor, idealHaloRadius, idealCenter)
                        drawCircle(labelColor, idealDotRadius, idealCenter)
                    }

                    val anchor = Offset(activeX, activeY)
                    drawCircle(lineColor.copy(alpha = 0.22f), if (isScrubbing) anchorOuterScrub else anchorOuterIdle, anchor)
                    drawCircle(pointBorderColor, anchorBorderRadius, anchor)
                    drawCircle(lineColor, anchorInnerRadius, anchor)
                }
            },
    )
}

internal fun paceIndexOrLast(selectedIndex: Int, size: Int): Int =
    if (selectedIndex in 0 until size) selectedIndex else (size - 1)

internal fun isScrubbingIndex(selectedIndex: Int, size: Int): Boolean =
    selectedIndex != NO_SCRUB_INDEX && selectedIndex in 0 until size
