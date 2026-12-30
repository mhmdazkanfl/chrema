package com.example.chrema.feature.liabilities.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.core.format.formatSignedCurrency
import com.example.chrema.core.format.formatSignedPercent
import com.example.chrema.feature.liabilities.analytics.LiabilityBalanceYDomain
import com.example.chrema.feature.liabilities.analytics.PreparedLiabilityBalanceSeries
import com.example.chrema.feature.liabilities.analytics.calculateBalancePercentChange
import com.example.chrema.ui.chart.ChartAxisTick
import com.example.chrema.ui.chart.NO_SCRUB_INDEX
import com.example.chrema.ui.chart.chartScrubPointerInput
import com.example.chrema.ui.chart.drawCachedPinnedLabel
import com.example.chrema.ui.chart.drawCachedSeriesWithFill
import com.example.chrema.ui.chart.populateMonotoneCubicPath
import com.example.chrema.ui.chart.selectUniformAxisIndices
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.util.Locale

private val CHART_HEIGHT = 188.dp
private val CHART_PLOT_HORIZONTAL_INSET = 10.dp
private val CHART_PLOT_VERTICAL_INSET = 22.dp

@Composable
internal fun LiabilityBalanceChartCard(
    series: PreparedLiabilityBalanceSeries,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val points = series.points

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
        ) {
            if (points.size < 2) {
                Text(
                    text = stringResource(R.string.liability_detail_chart_title),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.liability_detail_chart_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val scrubbedIndexState = remember(points) { mutableIntStateOf(NO_SCRUB_INDEX) }
                val scrubbedIndex = scrubbedIndexState.intValue
                val isScrubbing = scrubbedIndex != NO_SCRUB_INDEX
                val activePoint = if (isScrubbing) {
                    points[scrubbedIndex.coerceIn(0, points.lastIndex)]
                } else {
                    points.last()
                }
                val startBalance = points.first().balance
                val totalDelta = activePoint.balance.subtract(startBalance)
                val totalDeltaPercent = remember(startBalance, activePoint.balance) {
                    calculateBalancePercentChange(start = startBalance, end = activePoint.balance)
                }
                // For liabilities, a decrease in balance is positive progress (income/green),
                // while an increase in balance is unfavorable (expense/coral).
                val isBalanceIncreased = totalDelta > BigDecimal.ZERO
                val lineColor by animateColorAsState(
                    targetValue = if (isBalanceIncreased) {
                        ChremaThemeDefaults.extendedColors.expense
                    } else {
                        ChremaThemeDefaults.extendedColors.income
                    },
                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "liabilityChartLineColor",
                )

                val formattedActiveBalance = remember(activePoint.balance, locale) {
                    formatCurrency(activePoint.balance, locale)
                }
                val formattedActiveDate = remember(activePoint.date, locale) {
                    formatDateSkeleton(activePoint.date, "yMMMd", locale)
                }
                val formattedDelta = remember(totalDelta, locale) {
                    formatSignedCurrency(totalDelta, locale)
                }
                val formattedPercent = remember(totalDeltaPercent, locale) {
                    totalDeltaPercent?.let { formatSignedPercent(it, locale) }
                }

                val axisTicks = remember(points, series.axisSkeleton, locale) {
                    val indices = selectUniformAxisIndices(pointCount = points.size, maxLabels = 4)
                    indices.map { idx ->
                        ChartAxisTick(
                            index = idx,
                            label = formatDateSkeleton(points[idx].date, series.axisSkeleton, locale),
                        )
                    }
                }

                val peakBalanceLabel = remember(points, series.yDomain.peakIndex, locale) {
                    formatCurrency(points[series.yDomain.peakIndex].balance, locale)
                }
                val troughBalanceLabel = remember(points, series.yDomain, locale) {
                    if (series.yDomain.isFlat || (series.yDomain.troughIndex == series.yDomain.peakIndex)) {
                        null
                    } else {
                        formatCurrency(points[series.yDomain.troughIndex].balance, locale)
                    }
                }

                val chartStartLabel = remember(points, locale) {
                    formatDateSkeleton(points.first().date, "yMMMd", locale)
                }
                val chartEndLabel = remember(points, locale) {
                    formatDateSkeleton(points.last().date, "yMMMd", locale)
                }
                val chartLatestLabel = remember(points, locale) {
                    formatCurrency(points.last().balance, locale)
                }
                val chartAccessibility = stringResource(
                    R.string.liability_detail_chart_description,
                    chartStartLabel,
                    chartEndLabel,
                    chartLatestLabel,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                    ) {
                        Text(
                            text = if (isScrubbing) {
                                formattedActiveDate
                            } else {
                                stringResource(R.string.liability_detail_chart_title)
                            },
                            style = MaterialTheme.typography.titleMediumEmphasized.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val deltaLine = if (formattedPercent != null) {
                            "$formattedDelta ($formattedPercent)"
                        } else {
                            formattedDelta
                        }
                        Text(
                            text = stringResource(R.string.liability_detail_chart_change_label, deltaLine),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = lineColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Text(
                        text = formattedActiveBalance,
                        style = MaterialTheme.typography.titleMediumEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }

                LiabilityBalanceCanvas(
                    yDomain = series.yDomain,
                    pointCount = points.size,
                    selectedIndexProvider = { scrubbedIndexState.intValue },
                    onScrubIndexChanged = { scrubbedIndexState.intValue = it },
                    lineColor = lineColor,
                    highLabel = peakBalanceLabel,
                    lowLabel = troughBalanceLabel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(CHART_HEIGHT)
                        .semantics { contentDescription = chartAccessibility },
                )

                if (axisTicks.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CHART_PLOT_HORIZONTAL_INSET),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        axisTicks.forEach { tick ->
                            Text(
                                text = tick.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiabilityBalanceCanvas(
    yDomain: LiabilityBalanceYDomain,
    pointCount: Int,
    selectedIndexProvider: () -> Int,
    onScrubIndexChanged: (Int) -> Unit,
    lineColor: Color,
    highLabel: String,
    lowLabel: String?,
    modifier: Modifier = Modifier,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val cursorColor = MaterialTheme.colorScheme.outline
    val pointBorderColor = MaterialTheme.colorScheme.surfaceContainerLow
    val labelTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val labelTextStyle: TextStyle = MaterialTheme.typography.labelSmall.copy(
        fontFeatureSettings = "tnum",
    )
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val horizontalInsetPx = with(density) { CHART_PLOT_HORIZONTAL_INSET.toPx() }

    Spacer(
        modifier = modifier
            .chartScrubPointerInput(
                pointCount = pointCount,
                horizontalInsetPx = horizontalInsetPx,
                onSelectIndex = onScrubIndexChanged,
            )
            .drawWithCache {
                val normalized = yDomain.normalizedValues
                if (normalized.size < 2) {
                    return@drawWithCache onDrawBehind {}
                }

                val hInset = CHART_PLOT_HORIZONTAL_INSET.toPx()
                val vInset = CHART_PLOT_VERTICAL_INSET.toPx()
                val plotLeft = hInset
                val plotRight = (size.width - hInset).coerceAtLeast(plotLeft + 1f)
                val plotTop = vInset
                val plotBottom = (size.height - vInset).coerceAtLeast(plotTop + 1f)
                val plotWidth = plotRight - plotLeft
                val plotHeight = plotBottom - plotTop

                val xs = FloatArray(normalized.size) { i ->
                    plotLeft + (i.toFloat() / normalized.lastIndex.toFloat()) * plotWidth
                }
                val ys = FloatArray(normalized.size) { i ->
                    plotBottom - (normalized[i] * plotHeight)
                }

                val linePath = Path()
                populateMonotoneCubicPath(
                    xs = xs,
                    ys = ys,
                    pointCount = normalized.size,
                    targetPath = linePath,
                )

                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(xs[normalized.lastIndex], plotBottom)
                    lineTo(xs[0], plotBottom)
                    close()
                }

                val fillBrush = Brush.verticalGradient(
                    colors = listOf(
                        lineColor.copy(alpha = 0.22f),
                        lineColor.copy(alpha = 0.0f),
                    ),
                    startY = plotTop,
                    endY = plotBottom,
                )

                val lineStroke = Stroke(
                    width = 2.75.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )
                val gridStrokePx = 1.dp.toPx()
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx()))

                val styledLabel = labelTextStyle.copy(color = labelTextColor)
                val highLayout = textMeasurer.measure(text = highLabel, style = styledLabel)
                val lowLayout = lowLabel?.let { textMeasurer.measure(text = it, style = styledLabel) }
                val padX = 4.dp.toPx()
                val padY = 2.dp.toPx()
                val cornerRadiusPx = 6.dp.toPx()
                val labelGapPx = 6.dp.toPx()
                val dotOuterRadius = 5.5.dp.toPx()
                val dotInnerRadius = 3.5.dp.toPx()
                val scrubOuterRadius = 7.5.dp.toPx()
                val scrubInnerRadius = 4.5.dp.toPx()
                val midY = plotTop + (plotHeight / 2f)

                onDrawBehind {
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, plotTop),
                        end = Offset(size.width, plotTop),
                        strokeWidth = gridStrokePx,
                        pathEffect = dashEffect,
                    )
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, midY),
                        end = Offset(size.width, midY),
                        strokeWidth = gridStrokePx,
                        pathEffect = dashEffect,
                    )
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, plotBottom),
                        end = Offset(size.width, plotBottom),
                        strokeWidth = gridStrokePx,
                        pathEffect = dashEffect,
                    )

                    drawCachedSeriesWithFill(
                        linePath = linePath,
                        fillPath = fillPath,
                        fillBrush = fillBrush,
                        lineColor = lineColor,
                        stroke = lineStroke,
                    )

                    if (normalized.size <= 10) {
                        for (i in normalized.indices) {
                            val center = Offset(xs[i], ys[i])
                            drawCircle(
                                color = pointBorderColor,
                                radius = dotOuterRadius,
                                center = center,
                            )
                            drawCircle(
                                color = lineColor,
                                radius = dotInnerRadius,
                                center = center,
                            )
                        }
                    }

                    val selectedIndex = selectedIndexProvider()
                    if (selectedIndex != NO_SCRUB_INDEX) {
                        val safeIdx = selectedIndex.coerceIn(0, normalized.lastIndex)
                        val x = xs[safeIdx]
                        val y = ys[safeIdx]
                        drawLine(
                            color = cursorColor,
                            start = Offset(x, plotTop),
                            end = Offset(x, plotBottom),
                            strokeWidth = 1.25.dp.toPx(),
                            pathEffect = dashEffect,
                        )
                        drawCircle(
                            color = pointBorderColor,
                            radius = scrubOuterRadius,
                            center = Offset(x, y),
                        )
                        drawCircle(
                            color = lineColor,
                            radius = scrubInnerRadius,
                            center = Offset(x, y),
                        )
                    } else {
                        val peakX = xs[yDomain.peakIndex] - (highLayout.size.width / 2f)
                        drawCachedPinnedLabel(
                            layoutResult = highLayout,
                            backdropColor = pointBorderColor,
                            x = peakX,
                            anchorY = ys[yDomain.peakIndex] - labelGapPx,
                            backdropPadX = padX,
                            backdropPadY = padY,
                            cornerRadiusPx = cornerRadiusPx,
                        )
                        if (lowLayout != null) {
                            val troughX = xs[yDomain.troughIndex] - (lowLayout.size.width / 2f)
                            drawCachedPinnedLabel(
                                layoutResult = lowLayout,
                                backdropColor = pointBorderColor,
                                x = troughX,
                                anchorY = ys[yDomain.troughIndex] + lowLayout.size.height + labelGapPx,
                                backdropPadX = padX,
                                backdropPadY = padY,
                                cornerRadiusPx = cornerRadiusPx,
                            )
                        }
                    }
                }
            },
    )
}
