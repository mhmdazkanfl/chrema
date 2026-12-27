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
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import com.example.chrema.ui.chart.populateMonotoneCubicPath
import com.example.chrema.ui.theme.ChremaThemeDefaults

private const val MAX_STATIC_DOT_POINTS = 12
private const val FILL_ALPHA_EPSILON = 0.001f

@Composable
internal fun NetWorthLineChartCanvas(
    yDomain: ChartYDomain,
    highLabel: String?,
    lowLabel: String?,
    zeroLabel: String,
    selectedIndexProvider: () -> Int,
    lineColorProvider: () -> Color,
    negativeTrendProgressProvider: () -> Float,
    positiveLineColor: Color,
    negativeLineColor: Color,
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

    val morphState = rememberNetWorthChartMorphState(yDomain = yDomain)
    val linePath = remember { Path() }
    val fillPath = remember { Path() }
    val morphLinePath = remember { Path() }
    val morphFillPath = remember { Path() }
    val morphYs = remember { FloatArray(NET_WORTH_MORPH_SAMPLE_COUNT) }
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
                val morphXs = FloatArray(NET_WORTH_MORPH_SAMPLE_COUNT) { index ->
                    plotLeft + (plotWidth * (index.toFloat() / (NET_WORTH_MORPH_SAMPLE_COUNT - 1)))
                }

                if (normalized.size > 1) {
                    populateMonotoneCubicPath(xs = xs, ys = ys, pointCount = normalized.size, targetPath = linePath)
                    fillPath.rewind()
                    fillPath.addPath(linePath)
                    fillPath.lineTo(xs[xs.lastIndex], plotBottom)
                    fillPath.lineTo(xs[0], plotBottom)
                    fillPath.close()
                }

                val positiveActiveFillBrush = Brush.verticalGradient(
                    colors = listOf(positiveLineColor.copy(alpha = 0.22f), Color.Transparent),
                    startY = plotTop,
                    endY = plotBottom,
                )
                val negativeActiveFillBrush = Brush.verticalGradient(
                    colors = listOf(negativeLineColor.copy(alpha = 0.22f), Color.Transparent),
                    startY = plotTop,
                    endY = plotBottom,
                )
                val positiveDimFillBrush = Brush.verticalGradient(
                    colors = listOf(positiveLineColor.copy(alpha = 0.06f), Color.Transparent),
                    startY = plotTop,
                    endY = plotBottom,
                )
                val negativeDimFillBrush = Brush.verticalGradient(
                    colors = listOf(negativeLineColor.copy(alpha = 0.06f), Color.Transparent),
                    startY = plotTop,
                    endY = plotBottom,
                )

                val styledLabel = labelStyle.copy(color = labelColor)
                val zeroLayout = textMeasurer.measure(text = zeroLabel, style = styledLabel)
                val highLayout = highLabel?.let {
                    textMeasurer.measure(text = it, style = styledLabel)
                }
                val lowLayout = lowLabel?.let {
                    textMeasurer.measure(text = it, style = styledLabel)
                }

                val pointDenom = (normalized.size - 1).coerceAtLeast(1).toFloat()
                val peakFraction = if (normalized.size <= 1) 0.5f else yDomain.peakIndex / pointDenom
                val troughFraction = if (normalized.size <= 1) 0.5f else yDomain.troughIndex / pointDenom

                val horizontalLabelInset = horizontalContentPadding.toPx()
                val labelGapPx = labelGapDp.toPx()
                val labelFloatOffsetPx = 6.dp.toPx()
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
                    val isMorphing = morphState.isMorphing && !isScrubbing
                    val morphProgress = if (isMorphing) morphState.morphProgress else 1f
                    val effectsAlpha = if (isMorphing) morphState.effectsAlpha else 1f
                    val negProgress = negativeTrendProgressProvider().coerceIn(0f, 1f)

                    val highlightedIndex = if (isScrubbing) {
                        rawSelected.coerceIn(0, xs.lastIndex)
                    } else {
                        xs.lastIndex
                    }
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

                    // Zero baseline whenever net worth crosses 0 (with morph glide & fade)
                    val zeroFraction = if (isMorphing) {
                        morphState.resolveZeroFraction(morphProgress)
                    } else {
                        yDomain.zeroFraction
                    }
                    val zeroAlpha = if (isMorphing) {
                        morphState.resolveZeroAlpha(effectsAlpha)
                    } else if (zeroFraction != null) {
                        1f
                    } else {
                        0f
                    }
                    if ((zeroFraction != null) && (zeroAlpha > FILL_ALPHA_EPSILON)) {
                        val zeroY = plotBottom - (zeroFraction * plotHeight)
                        drawLine(
                            color = zeroLineColor.copy(alpha = zeroLineColor.alpha * zeroAlpha),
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
                            alpha = zeroAlpha,
                        )
                    }

                    if (isMorphing) {
                        morphState.populateMorphedYs(
                            plotBottom = plotBottom,
                            plotHeight = plotHeight,
                            progress = morphProgress,
                            outYs = morphYs,
                        )
                        populateSampledPaths(
                            xs = morphXs,
                            ys = morphYs,
                            plotBottom = plotBottom,
                            linePath = morphLinePath,
                            fillPath = morphFillPath,
                        )
                        drawBlendedSeries(
                            linePath = morphLinePath,
                            fillPath = morphFillPath,
                            positiveFillBrush = positiveActiveFillBrush,
                            negativeFillBrush = negativeActiveFillBrush,
                            negativeProgress = negProgress,
                            lineColor = lineColor,
                            stroke = lineStroke,
                        )
                    } else if (xs.size > 1) {
                        val highlightX = xs[highlightedIndex]
                        if (isScrubbing) {
                            clipRect(right = highlightX) {
                                drawBlendedSeries(
                                    linePath = linePath,
                                    fillPath = fillPath,
                                    positiveFillBrush = positiveActiveFillBrush,
                                    negativeFillBrush = negativeActiveFillBrush,
                                    negativeProgress = negProgress,
                                    lineColor = lineColor,
                                    stroke = lineStroke,
                                )
                            }
                            clipRect(left = highlightX) {
                                drawBlendedSeries(
                                    linePath = linePath,
                                    fillPath = fillPath,
                                    positiveFillBrush = positiveDimFillBrush,
                                    negativeFillBrush = negativeDimFillBrush,
                                    negativeProgress = negProgress,
                                    lineColor = lineColor.copy(alpha = 0.28f),
                                    stroke = lineStroke,
                                )
                            }
                        } else {
                            drawBlendedSeries(
                                linePath = linePath,
                                fillPath = fillPath,
                                positiveFillBrush = positiveActiveFillBrush,
                                negativeFillBrush = negativeActiveFillBrush,
                                negativeProgress = negProgress,
                                lineColor = lineColor,
                                stroke = lineStroke,
                            )
                        }
                    }

                    if ((xs.size <= MAX_STATIC_DOT_POINTS) && (effectsAlpha > FILL_ALPHA_EPSILON)) {
                        for (index in xs.indices) {
                            if (index != highlightedIndex) {
                                val baseAlpha = if (isScrubbing && (index > highlightedIndex)) 0.28f else 0.78f
                                val dotAlpha = baseAlpha * effectsAlpha
                                val dotY = if (isMorphing) {
                                    val fraction = if (xs.size == 1) 0.5f else index / pointDenom
                                    plotBottom - (morphState.sampleNormalizedAtFraction(fraction, morphProgress) * plotHeight)
                                } else {
                                    ys[index]
                                }
                                val center = Offset(xs[index], dotY)
                                drawCircle(
                                    color = pointBorderColor.copy(alpha = effectsAlpha),
                                    radius = stepDotHaloRadius,
                                    center = center,
                                )
                                drawCircle(
                                    color = lineColor.copy(alpha = dotAlpha),
                                    radius = stepDotRadius,
                                    center = center,
                                )
                            }
                        }
                    }

                    val highlightX = xs[highlightedIndex]
                    val highlightY = if (isMorphing) {
                        if (xs.size == 1) {
                            plotBottom - (morphState.sampleNormalizedAtFraction(0.5f, morphProgress) * plotHeight)
                        } else {
                            morphYs[morphYs.lastIndex]
                        }
                    } else {
                        ys[highlightedIndex]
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

                    val floatOffset = if (isMorphing) (1f - effectsAlpha) * labelFloatOffsetPx else 0f
                    if (highLayout != null) {
                        val peakX = xs[yDomain.peakIndex]
                        val peakY = if (isMorphing) {
                            plotBottom - (morphState.sampleNormalizedAtFraction(peakFraction, morphProgress) * plotHeight)
                        } else {
                            ys[yDomain.peakIndex]
                        }
                        val labelX = (peakX - (highLayout.size.width / 2f))
                            .coerceIn(horizontalLabelInset, (size.width - horizontalLabelInset - highLayout.size.width).coerceAtLeast(horizontalLabelInset))
                        drawCachedPinnedLabel(
                            layoutResult = highLayout,
                            backdropColor = pointBorderColor,
                            x = labelX,
                            anchorY = peakY - labelGapPx - floatOffset,
                            backdropPadX = padXPx,
                            backdropPadY = padYPx,
                            cornerRadiusPx = labelCornerPx,
                            alpha = effectsAlpha,
                        )
                    }
                    if (lowLayout != null) {
                        val troughX = xs[yDomain.troughIndex]
                        val troughY = if (isMorphing) {
                            plotBottom - (morphState.sampleNormalizedAtFraction(troughFraction, morphProgress) * plotHeight)
                        } else {
                            ys[yDomain.troughIndex]
                        }
                        val labelX = (troughX - (lowLayout.size.width / 2f))
                            .coerceIn(horizontalLabelInset, (size.width - horizontalLabelInset - lowLayout.size.width).coerceAtLeast(horizontalLabelInset))
                        val anchorY = troughY + labelGapPx + lowLayout.size.height + floatOffset
                        drawCachedPinnedLabel(
                            layoutResult = lowLayout,
                            backdropColor = pointBorderColor,
                            x = labelX,
                            anchorY = anchorY,
                            backdropPadX = padXPx,
                            backdropPadY = padYPx,
                            cornerRadiusPx = labelCornerPx,
                            alpha = effectsAlpha,
                        )
                    }
                }
            },
    )
}

private fun populateSampledPaths(
    xs: FloatArray,
    ys: FloatArray,
    plotBottom: Float,
    linePath: Path,
    fillPath: Path,
) {
    linePath.rewind()
    fillPath.rewind()
    val count = xs.size
    if (count < 2) return
    linePath.moveTo(xs[0], ys[0])
    for (i in 1 until count) {
        linePath.lineTo(xs[i], ys[i])
    }
    fillPath.addPath(linePath)
    fillPath.lineTo(xs[count - 1], plotBottom)
    fillPath.lineTo(xs[0], plotBottom)
    fillPath.close()
}

private fun DrawScope.drawBlendedSeries(
    linePath: Path,
    fillPath: Path,
    positiveFillBrush: Brush,
    negativeFillBrush: Brush,
    negativeProgress: Float,
    lineColor: Color,
    stroke: Stroke,
) {
    val positiveAlpha = 1f - negativeProgress
    if (positiveAlpha > FILL_ALPHA_EPSILON) {
        drawPath(path = fillPath, brush = positiveFillBrush, alpha = positiveAlpha)
    }
    if (negativeProgress > FILL_ALPHA_EPSILON) {
        drawPath(path = fillPath, brush = negativeFillBrush, alpha = negativeProgress)
    }
    drawPath(path = linePath, color = lineColor, style = stroke)
}
