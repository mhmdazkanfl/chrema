package com.example.chrema.feature.home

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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.example.chrema.ui.chart.NO_SCRUB_INDEX
import com.example.chrema.ui.chart.chartScrubPointerInput
import com.example.chrema.ui.chart.drawCachedPinnedLabel
import com.example.chrema.ui.chart.drawCachedSeriesWithFill
import com.example.chrema.ui.chart.populateMonotoneCubicPath
import com.example.chrema.ui.theme.ChremaThemeDefaults

private const val MAX_STATIC_DOT_POINTS = 12

@Composable
internal fun NetWorthLineChartCanvas(
    yDomain: ChartYDomain,
    highLabel: String?,
    lowLabel: String?,
    zeroLabel: String,
    selectedIndexProvider: () -> Int,
    lineColorProvider: () -> Color,
    targetLineColor: Color,
    pointBorderColor: Color,
    gridColor: Color,
    zeroLineColor: Color,
    cursorColor: Color,
    labelColor: Color,
    labelStyle: TextStyle,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val density = LocalDensity.current
    val horizontalContentPadding = spacing.screenHorizontal
    val plotHorizontalInset = horizontalContentPadding / 2
    val plotInsetPx = remember(density, plotHorizontalInset) {
        with(density) { plotHorizontalInset.toPx() }
    }
    val plotVerticalInset = spacing.xl + spacing.xxs
    val labelGapDp = spacing.compactGap
    val zeroLabelGapDp = spacing.xxs
    val labelBackdropPadX = spacing.xs
    val labelBackdropPadY = spacing.xxs / 2
    val textMeasurer = rememberTextMeasurer()

    val linePath = remember { Path() }
    val fillPath = remember { Path() }
    val pointCount = yDomain.normalizedValues.size

    Spacer(
        modifier = modifier
            .chartScrubPointerInput(
                pointCount = pointCount,
                horizontalInsetPx = plotInsetPx,
                onSelectIndex = onSelectIndex,
            )
            .drawWithCache {
                val normalized = yDomain.normalizedValues
                val plotLeft = plotInsetPx
                val plotRight = (size.width - plotLeft).coerceAtLeast(plotLeft)
                val plotTop = plotVerticalInset.toPx()
                val plotBottom = (size.height - plotTop).coerceAtLeast(plotTop)
                val plotWidth = plotRight - plotLeft
                val plotHeight = plotBottom - plotTop

                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
                val zeroDashEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
                val gridStrokePx = 1.dp.toPx()
                val zeroStrokePx = 1.25.dp.toPx()
                val lineStroke = Stroke(
                    width = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )

                val xs = FloatArray(normalized.size) { index ->
                    if (normalized.size == 1) {
                        plotLeft + (plotWidth / 2f)
                    } else {
                        plotLeft + (plotWidth * (index.toFloat() / (normalized.size - 1)))
                    }
                }
                val ys = FloatArray(normalized.size) { index ->
                    plotBottom - (normalized[index] * plotHeight)
                }

                if (normalized.size > 1) {
                    populateMonotoneCubicPath(xs = xs, ys = ys, pointCount = normalized.size, targetPath = linePath)
                    fillPath.rewind()
                    fillPath.addPath(linePath)
                    fillPath.lineTo(xs[xs.lastIndex], plotBottom)
                    fillPath.lineTo(xs[0], plotBottom)
                    fillPath.close()
                }

                val activeFillBrush = Brush.verticalGradient(
                    colors = listOf(targetLineColor.copy(alpha = 0.22f), Color.Transparent),
                    startY = plotTop,
                    endY = plotBottom,
                )
                val dimFillBrush = Brush.verticalGradient(
                    colors = listOf(targetLineColor.copy(alpha = 0.06f), Color.Transparent),
                    startY = plotTop,
                    endY = plotBottom,
                )

                val styledLabel = labelStyle.copy(color = labelColor)
                val zeroLayout = yDomain.zeroFraction?.let {
                    textMeasurer.measure(text = zeroLabel, style = styledLabel)
                }
                val highLayout = highLabel?.let {
                    textMeasurer.measure(text = it, style = styledLabel)
                }
                val lowLayout = lowLabel?.let {
                    textMeasurer.measure(text = it, style = styledLabel)
                }

                val horizontalLabelInset = horizontalContentPadding.toPx()
                val labelGapPx = labelGapDp.toPx()
                val zeroLabelGapPx = zeroLabelGapDp.toPx()
                val padXPx = labelBackdropPadX.toPx()
                val padYPx = labelBackdropPadY.toPx()
                val labelCornerPx = 4.dp.toPx()
                val stepDotRadius = 2.5.dp.toPx()
                val stepDotHaloRadius = 4.dp.toPx()
                val idleHaloRadius = 9.dp.toPx()
                val scrubHaloRadius = 11.dp.toPx()
                val anchorBorderRadius = 6.dp.toPx()
                val anchorDotRadius = 4.dp.toPx()

                onDrawBehind {
                    if (normalized.isEmpty()) return@onDrawBehind

                    val rawSelected = selectedIndexProvider()
                    val isScrubbing = rawSelected != NO_SCRUB_INDEX
                    val highlightedIndex = if (isScrubbing) {
                        rawSelected.coerceIn(0, xs.lastIndex)
                    } else {
                        xs.lastIndex
                    }
                    val highlightX = xs[highlightedIndex]
                    val highlightY = ys[highlightedIndex]
                    val lineColor = lineColorProvider()

                    // Background horizontal guide lines
                    for (i in 0 until 3) {
                        val y = plotTop + (plotHeight * (i / 2f))
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = gridStrokePx,
                            pathEffect = dashEffect,
                        )
                    }

                    // Zero baseline whenever net worth crosses 0
                    val zeroFraction = yDomain.zeroFraction
                    if ((zeroFraction != null) && (zeroLayout != null)) {
                        val zeroY = plotBottom - (zeroFraction * plotHeight)
                        drawLine(
                            color = zeroLineColor,
                            start = Offset(0f, zeroY),
                            end = Offset(size.width, zeroY),
                            strokeWidth = zeroStrokePx,
                            pathEffect = zeroDashEffect,
                        )
                        val zeroLabelY = (zeroY - zeroLayout.size.height - zeroLabelGapPx)
                            .coerceIn(0f, (size.height - zeroLayout.size.height).coerceAtLeast(0f))
                        drawText(
                            textLayoutResult = zeroLayout,
                            topLeft = Offset(x = horizontalLabelInset, y = zeroLabelY),
                        )
                    }

                    if (xs.size > 1) {
                        if (isScrubbing) {
                            clipRect(right = highlightX) {
                                drawCachedSeriesWithFill(
                                    linePath = linePath,
                                    fillPath = fillPath,
                                    fillBrush = activeFillBrush,
                                    lineColor = lineColor,
                                    stroke = lineStroke,
                                )
                            }
                            clipRect(left = highlightX) {
                                drawCachedSeriesWithFill(
                                    linePath = linePath,
                                    fillPath = fillPath,
                                    fillBrush = dimFillBrush,
                                    lineColor = lineColor.copy(alpha = 0.28f),
                                    stroke = lineStroke,
                                )
                            }
                        } else {
                            drawCachedSeriesWithFill(
                                linePath = linePath,
                                fillPath = fillPath,
                                fillBrush = activeFillBrush,
                                lineColor = lineColor,
                                stroke = lineStroke,
                            )
                        }
                    }

                    if (xs.size <= MAX_STATIC_DOT_POINTS) {
                        for (index in xs.indices) {
                            if (index != highlightedIndex) {
                                val dotAlpha = if (isScrubbing && (index > highlightedIndex)) 0.28f else 0.78f
                                val center = Offset(xs[index], ys[index])
                                drawCircle(color = pointBorderColor, radius = stepDotHaloRadius, center = center)
                                drawCircle(color = lineColor.copy(alpha = dotAlpha), radius = stepDotRadius, center = center)
                            }
                        }
                    }

                    if (isScrubbing) {
                        drawLine(
                            color = cursorColor,
                            start = Offset(highlightX, plotTop),
                            end = Offset(highlightX, plotBottom),
                            strokeWidth = gridStrokePx,
                            pathEffect = dashEffect,
                        )
                    }

                    val highlightCenter = Offset(highlightX, highlightY)
                    drawCircle(
                        color = lineColor.copy(alpha = 0.22f),
                        radius = if (isScrubbing) scrubHaloRadius else idleHaloRadius,
                        center = highlightCenter,
                    )
                    drawCircle(color = pointBorderColor, radius = anchorBorderRadius, center = highlightCenter)
                    drawCircle(color = lineColor, radius = anchorDotRadius, center = highlightCenter)

                    if (highLayout != null) {
                        val peakX = xs[yDomain.peakIndex]
                        val peakY = ys[yDomain.peakIndex]
                        val labelX = (peakX - (highLayout.size.width / 2f))
                            .coerceIn(horizontalLabelInset, (size.width - horizontalLabelInset - highLayout.size.width).coerceAtLeast(horizontalLabelInset))
                        drawCachedPinnedLabel(
                            layoutResult = highLayout,
                            backdropColor = pointBorderColor,
                            x = labelX,
                            anchorY = peakY - labelGapPx,
                            backdropPadX = padXPx,
                            backdropPadY = padYPx,
                            cornerRadiusPx = labelCornerPx,
                        )
                    }
                    if (lowLayout != null) {
                        val troughX = xs[yDomain.troughIndex]
                        val troughY = ys[yDomain.troughIndex]
                        val labelX = (troughX - (lowLayout.size.width / 2f))
                            .coerceIn(horizontalLabelInset, (size.width - horizontalLabelInset - lowLayout.size.width).coerceAtLeast(horizontalLabelInset))
                        val anchorY = troughY + labelGapPx + lowLayout.size.height
                        drawCachedPinnedLabel(
                            layoutResult = lowLayout,
                            backdropColor = pointBorderColor,
                            x = labelX,
                            anchorY = anchorY,
                            backdropPadX = padXPx,
                            backdropPadY = padYPx,
                            cornerRadiusPx = labelCornerPx,
                        )
                    }
                }
            },
    )
}
