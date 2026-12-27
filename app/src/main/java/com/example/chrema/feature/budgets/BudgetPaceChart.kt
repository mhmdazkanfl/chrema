package com.example.chrema.feature.budgets

import android.content.res.Configuration
import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.data.local.entity.BudgetPeriod
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

private enum class PaceScrubStartOutcome {
    SCRUBBING,
    CANCELLED,
}

@Immutable
private data class PaceAxisTick(
    val dayOffset: Int,
    val label: String,
)

@Composable
fun BudgetPaceChartCard(
    points: List<BudgetPacePoint>,
    window: BudgetCycleWindow,
    effectiveLimit: BigDecimal,
    projectedSpend: BigDecimal?,
    status: BudgetHealthStatus,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val (indicatorColor) = budgetStatusPalette(status)
    var scrubbedIndex by remember(points) { mutableStateOf<Int?>(null) }

    val hasAnySpend = remember(points) {
        points.any { it.cumulativeSpent > BigDecimal.ZERO }
    }
    val activeIndex = scrubbedIndex?.takeIf { it in points.indices }
    val isScrubbing = activeIndex != null
    val activePoint = activeIndex?.let(points::get) ?: points.lastOrNull()

    val formattedActiveSpent = remember(activePoint, locale) {
        activePoint?.let { formatCurrency(amount = it.cumulativeSpent, locale = locale) }
    }
    val formattedActiveIdeal = remember(activePoint, locale) {
        activePoint?.let { formatCurrency(amount = it.idealCumulative, locale = locale) }
    }
    val formattedLimit = remember(effectiveLimit, locale) {
        formatCurrency(amount = effectiveLimit, locale = locale)
    }

    val fullDateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "yMMMd"), locale)
    }
    val axisDateSkeleton = remember(window) {
        resolvePaceAxisDateSkeleton(window = window)
    }
    val axisDateFormatter = remember(locale, axisDateSkeleton) {
        DateTimeFormatter.ofPattern(
            DateFormat.getBestDateTimePattern(locale, axisDateSkeleton),
            locale,
        )
    }
    val axisLabelStyle = MaterialTheme.typography.labelSmall.copy(
        fontFeatureSettings = "tnum",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
        ) {
            // Fixed-height header above the chart (updates in place on scrub with zero layout jump)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.budget_detail_pace_chart_title),
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (hasAnySpend && (activePoint != null)) {
                        Text(
                            text = formatShortDate(date = activePoint.date, locale = locale),
                            style = if (isScrubbing) {
                                MaterialTheme.typography.labelLargeEmphasized.copy(
                                    fontFeatureSettings = "tnum",
                                )
                            } else {
                                MaterialTheme.typography.labelMedium.copy(
                                    fontFeatureSettings = "tnum",
                                )
                            },
                            color = if (isScrubbing) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                        )
                    }
                }

                if (hasAnySpend && (formattedActiveSpent != null) && (formattedActiveIdeal != null)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(spacing.compactGap),
                        verticalArrangement = Arrangement.Center,
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(
                                R.string.budget_detail_pace_scrub_actual,
                                formattedActiveSpent,
                            ),
                            style = MaterialTheme.typography.labelMediumEmphasized.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = indicatorColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        Text(
                            text = stringResource(
                                R.string.budget_detail_pace_scrub_ideal,
                                formattedActiveIdeal,
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = if (isScrubbing) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (points.isEmpty() || !hasAnySpend) {
                Text(
                    text = stringResource(R.string.budget_detail_pace_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = spacing.md),
                )
            } else {
                val totalDays = window.totalDays.coerceAtLeast(1)
                val limitFloat = effectiveLimit.toFloat().coerceAtLeast(1f)
                val maxActualFloat = remember(points) {
                    points.maxOfOrNull { it.cumulativeSpent.toFloat() } ?: 0f
                }
                val projectedFloat = projectedSpend?.toFloat() ?: 0f
                val yMax = remember(limitFloat, maxActualFloat, projectedFloat) {
                    max(limitFloat, max(maxActualFloat, projectedFloat)) * 1.12f
                }

                val limitLabel = "${stringResource(R.string.budget_detail_pace_limit)}: $formattedLimit"
                val latestSpentText = remember(points, locale) {
                    formatCurrency(amount = points.last().cumulativeSpent, locale = locale)
                }
                val chartDescription = stringResource(
                    R.string.budget_detail_pace_chart_description,
                    window.startDate.format(fullDateFormatter),
                    window.endDate.format(fullDateFormatter),
                    latestSpentText,
                    formattedLimit,
                )

                val plotHorizontalInset = PACE_PLOT_HORIZONTAL_INSET
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val plotWidthDp = (maxWidth - (plotHorizontalInset * 2)).coerceAtLeast(1.dp)
                    val maxTicks = floor(plotWidthDp / PACE_MIN_TICK_SPACING).toInt().coerceIn(2, 6)
                    val axisTicks = remember(window, axisDateFormatter, maxTicks) {
                        buildPaceAxisTicks(
                            window = window,
                            formatter = axisDateFormatter,
                            maxTicks = maxTicks,
                        )
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        BudgetPaceLineChartCanvas(
                            points = points,
                            totalDays = totalDays,
                            isCurrentCycle = window.isCurrentCycle,
                            limitFloat = limitFloat,
                            projectedSpend = projectedSpend,
                            yMax = yMax,
                            selectedIndex = activeIndex,
                            limitLabel = limitLabel,
                            lineColor = indicatorColor,
                            pointBorderColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                            limitColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                            idealColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            cursorColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            labelStyle = axisLabelStyle,
                            onSelectIndex = { scrubbedIndex = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(PACE_CHART_HEIGHT)
                                .semantics { contentDescription = chartDescription },
                        )

                        Spacer(modifier = Modifier.height(spacing.compactGap))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = plotHorizontalInset),
                            horizontalArrangement = if (axisTicks.size <= 1) {
                                Arrangement.Center
                            } else {
                                Arrangement.SpaceBetween
                            },
                        ) {
                            val activeDayOffset = activePoint?.let { it.dayIndex - 1 }
                            axisTicks.forEach { (dayOffset, label) ->
                                val isHighlighted = isScrubbing && (dayOffset == activeDayOffset)
                                Text(
                                    text = label,
                                    style = axisLabelStyle,
                                    color = if (isHighlighted) {
                                        indicatorColor
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    PaceLegendItem(
                        color = indicatorColor,
                        label = stringResource(R.string.budget_detail_pace_actual),
                    )
                    PaceLegendItem(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        label = stringResource(R.string.budget_detail_pace_ideal),
                    )
                    if (window.isCurrentCycle && (projectedSpend != null)) {
                        PaceLegendItem(
                            color = indicatorColor.copy(alpha = 0.55f),
                            label = stringResource(R.string.budget_detail_pace_projected),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetPaceLineChartCanvas(
    points: List<BudgetPacePoint>,
    totalDays: Int,
    isCurrentCycle: Boolean,
    limitFloat: Float,
    projectedSpend: BigDecimal?,
    yMax: Float,
    selectedIndex: Int?,
    limitLabel: String,
    lineColor: Color,
    pointBorderColor: Color,
    gridColor: Color,
    limitColor: Color,
    idealColor: Color,
    cursorColor: Color,
    labelColor: Color,
    labelStyle: TextStyle,
    onSelectIndex: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val plotHorizontalInset = PACE_PLOT_HORIZONTAL_INSET
    val plotVerticalInset = spacing.xl + spacing.xxs
    val labelGapDp = spacing.compactGap
    val labelBackdropPadX = spacing.xs
    val labelBackdropPadY = spacing.xxs / 2
    val hapticFeedback = LocalHapticFeedback.current
    val textMeasurer = rememberTextMeasurer()
    val currentOnSelectIndex by rememberUpdatedState(onSelectIndex)

    Canvas(
        modifier = modifier.pointerInput(points, totalDays, plotHorizontalInset) {
            if (points.isEmpty()) return@pointerInput
            val plotInsetPx = plotHorizontalInset.toPx()
            val touchSlop = viewConfiguration.touchSlop
            val hapticStep = (points.size / PACE_MAX_SCRUB_HAPTIC_TICKS).coerceAtLeast(1)

            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val pointerId = down.id
                val startPosition = down.position
                var currentPosition = startPosition
                var outcome: PaceScrubStartOutcome? = null

                // Capture scrubbing only after a ~150 ms hold or once horizontal drag dominates
                val timeoutResult = withTimeoutOrNull(PACE_SCRUB_HOLD_TIMEOUT_MS) {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) {
                            outcome = PaceScrubStartOutcome.CANCELLED
                            break
                        }
                        currentPosition = change.position
                        val dx = abs(currentPosition.x - startPosition.x)
                        val dy = abs(currentPosition.y - startPosition.y)
                        if ((dx > touchSlop) || (dy > touchSlop)) {
                            outcome = if (dx > (dy * PACE_HORIZONTAL_DRAG_BIAS)) {
                                change.consume()
                                PaceScrubStartOutcome.SCRUBBING
                            } else {
                                PaceScrubStartOutcome.CANCELLED
                            }
                            break
                        }
                    }
                }

                val shouldScrub = (timeoutResult == null) ||
                    (outcome == PaceScrubStartOutcome.SCRUBBING)
                if (!shouldScrub) return@awaitEachGesture

                var lastScrubbedIndex: Int? = null
                var lastHapticIndex: Int? = null

                fun updateSelection(x: Float, forceHaptic: Boolean = false) {
                    val plotWidth = (size.width - (2f * plotInsetPx)).coerceAtLeast(0f)
                    val index = nearestPacePointIndex(
                        x = x - plotInsetPx,
                        width = plotWidth,
                        totalDays = totalDays,
                        pointCount = points.size,
                    )
                    if ((index != null) && (index != lastScrubbedIndex)) {
                        lastScrubbedIndex = index
                        val prevHaptic = lastHapticIndex
                        if (
                            forceHaptic ||
                            (prevHaptic == null) ||
                            (abs(index - prevHaptic) >= hapticStep)
                        ) {
                            lastHapticIndex = index
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        currentOnSelectIndex(index)
                    }
                }

                updateSelection(x = currentPosition.x, forceHaptic = true)

                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        change.consume()
                        updateSelection(x = change.position.x)
                    }
                } finally {
                    currentOnSelectIndex(null)
                }
            }
        },
    ) {
        if (points.isEmpty()) return@Canvas

        val plotLeft = plotHorizontalInset.toPx()
        val plotRight = (size.width - plotLeft).coerceAtLeast(plotLeft)
        val plotTop = plotVerticalInset.toPx()
        val plotBottom = (size.height - plotTop).coerceAtLeast(plotTop)
        val plotWidth = plotRight - plotLeft
        val plotHeight = (plotBottom - plotTop).coerceAtLeast(1f)
        val denomDays = (totalDays - 1).coerceAtLeast(1).toFloat()

        fun xForDay(dayIndex: Int): Float = if (totalDays <= 1) {
            plotLeft + (plotWidth / 2f)
        } else {
            plotLeft + (plotWidth * ((dayIndex - 1).coerceAtLeast(0).toFloat() / denomDays))
        }

        fun yForValue(value: Float): Float {
            val normalized = (value / yMax).coerceIn(0f, 1f)
            return plotBottom - (normalized * plotHeight)
        }

        val dashEffect = PathEffect.dashPathEffect(
            intervals = floatArrayOf(4.dp.toPx(), 4.dp.toPx()),
        )

        // Subtle horizontal guide lines
        val gridLineCount = 3
        for (i in 0 until gridLineCount) {
            val fraction = i.toFloat() / (gridLineCount - 1)
            val y = plotTop + (plotHeight * fraction)
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dashEffect,
            )
        }

        // Distinct budget limit guide line + pinned value label
        val limitY = yForValue(limitFloat)
        drawLine(
            color = limitColor,
            start = Offset(0f, limitY),
            end = Offset(size.width, limitY),
            strokeWidth = 1.25.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(
                intervals = floatArrayOf(6.dp.toPx(), 4.dp.toPx()),
            ),
        )
        drawPinnedPaceLabel(
            textMeasurer = textMeasurer,
            text = limitLabel,
            style = labelStyle.copy(color = labelColor),
            backdropColor = pointBorderColor,
            x = plotLeft,
            anchorY = limitY - labelGapDp.toPx(),
            backdropPadX = labelBackdropPadX.toPx(),
            backdropPadY = labelBackdropPadY.toPx(),
        )

        // Ideal linear pace diagonal guide line (aligned with day-1 through final-day idealCumulative)
        if (totalDays > 1) {
            val dayOneIdealY = yForValue(limitFloat / totalDays.toFloat())
            drawLine(
                color = idealColor,
                start = Offset(plotLeft, dayOneIdealY),
                end = Offset(plotRight, limitY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(
                    intervals = floatArrayOf(8.dp.toPx(), 6.dp.toPx()),
                ),
            )
        }

        val coordinates = points.map { point ->
            Offset(
                x = xForDay(point.dayIndex),
                y = yForValue(point.cumulativeSpent.toFloat()),
            )
        }

        val highlightedIndex = selectedIndex ?: coordinates.lastIndex
        val highlightedPoint = coordinates[highlightedIndex]

        if (coordinates.size > 1) {
            val linePath = buildPaceMonotonePath(coordinates)
            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(coordinates.last().x, plotBottom)
                lineTo(coordinates.first().x, plotBottom)
                close()
            }
            val stroke = Stroke(
                width = 2.5.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            )

            if (selectedIndex != null) {
                // Full intensity up to the scrub crosshair
                clipRect(right = highlightedPoint.x) {
                    drawPaceSeriesWithFill(
                        linePath = linePath,
                        fillPath = fillPath,
                        lineColor = lineColor,
                        fillTopAlpha = 0.22f,
                        plotTop = plotTop,
                        plotBottom = plotBottom,
                        stroke = stroke,
                    )
                }
                // Faded trailing segment after the scrub crosshair
                clipRect(left = highlightedPoint.x) {
                    drawPaceSeriesWithFill(
                        linePath = linePath,
                        fillPath = fillPath,
                        lineColor = lineColor.copy(alpha = 0.28f),
                        fillTopAlpha = 0.06f,
                        plotTop = plotTop,
                        plotBottom = plotBottom,
                        stroke = stroke,
                    )
                }
            } else {
                drawPaceSeriesWithFill(
                    linePath = linePath,
                    fillPath = fillPath,
                    lineColor = lineColor,
                    fillTopAlpha = 0.22f,
                    plotTop = plotTop,
                    plotBottom = plotBottom,
                    stroke = stroke,
                )
            }
        }

        // Projected end-of-cycle dotted extension (dimmed while scrubbing)
        val lastPoint = points.last()
        val lastCoordinate = coordinates.last()
        if (isCurrentCycle && (projectedSpend != null) && (lastPoint.dayIndex < totalDays)) {
            val endY = yForValue(projectedSpend.toFloat())
            val projectedAlpha = if (selectedIndex != null) 0.25f else 0.65f
            drawLine(
                color = lineColor.copy(alpha = projectedAlpha),
                start = lastCoordinate,
                end = Offset(plotRight, endY),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(
                    intervals = floatArrayOf(4.dp.toPx(), 5.dp.toPx()),
                ),
            )
            drawCircle(
                color = lineColor.copy(alpha = projectedAlpha),
                radius = 3.5.dp.toPx(),
                center = Offset(plotRight, endY),
            )
        }

        // Static point markers only for sparse datasets (<= 12 days)
        if (coordinates.size <= PACE_MAX_STATIC_DOT_POINTS) {
            val stepDotRadius = 2.5.dp.toPx()
            val stepDotHaloRadius = 4.dp.toPx()
            coordinates.forEachIndexed { index, point ->
                if (index != highlightedIndex) {
                    val isAfterCrosshair = (selectedIndex != null) && (index > selectedIndex)
                    val dotAlpha = if (isAfterCrosshair) 0.28f else 0.78f
                    drawCircle(
                        color = pointBorderColor,
                        radius = stepDotHaloRadius,
                        center = point,
                    )
                    drawCircle(
                        color = lineColor.copy(alpha = dotAlpha),
                        radius = stepDotRadius,
                        center = point,
                    )
                }
            }
        }

        // Vertical dashed crosshair + ideal pace intersection marker while scrubbing
        if (selectedIndex != null) {
            drawLine(
                color = cursorColor,
                start = Offset(highlightedPoint.x, plotTop),
                end = Offset(highlightedPoint.x, plotBottom),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dashEffect,
            )

            val idealY = yForValue(points[highlightedIndex].idealCumulative.toFloat())
            drawCircle(
                color = pointBorderColor,
                radius = 4.5.dp.toPx(),
                center = Offset(highlightedPoint.x, idealY),
            )
            drawCircle(
                color = labelColor,
                radius = 2.5.dp.toPx(),
                center = Offset(highlightedPoint.x, idealY),
            )
        }

        // Triple-ring anchor marker on latest point (idle) or snapped point (scrubbing)
        val outerHaloRadius = if (selectedIndex != null) 11.dp.toPx() else 9.dp.toPx()
        drawCircle(
            color = lineColor.copy(alpha = 0.22f),
            radius = outerHaloRadius,
            center = highlightedPoint,
        )
        drawCircle(
            color = pointBorderColor,
            radius = 6.dp.toPx(),
            center = highlightedPoint,
        )
        drawCircle(
            color = lineColor,
            radius = 4.dp.toPx(),
            center = highlightedPoint,
        )
    }
}

private fun DrawScope.drawPaceSeriesWithFill(
    linePath: Path,
    fillPath: Path,
    lineColor: Color,
    fillTopAlpha: Float,
    plotTop: Float,
    plotBottom: Float,
    stroke: Stroke,
) {
    drawPath(
        path = fillPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                lineColor.copy(alpha = fillTopAlpha),
                lineColor.copy(alpha = 0f),
            ),
            startY = plotTop,
            endY = plotBottom,
        ),
    )
    drawPath(
        path = linePath,
        color = lineColor,
        style = stroke,
    )
}

private fun DrawScope.drawPinnedPaceLabel(
    textMeasurer: TextMeasurer,
    text: String,
    style: TextStyle,
    backdropColor: Color,
    x: Float,
    anchorY: Float,
    backdropPadX: Float,
    backdropPadY: Float,
) {
    val layoutResult = textMeasurer.measure(text = text, style = style)
    val textWidth = layoutResult.size.width.toFloat()
    val textHeight = layoutResult.size.height.toFloat()
    val maxX = (size.width - x - textWidth).coerceAtLeast(x)
    val clampedX = x.coerceIn(0f, maxX)
    val y = (anchorY - textHeight).coerceIn(0f, (size.height - textHeight).coerceAtLeast(0f))
    drawRoundRect(
        color = backdropColor.copy(alpha = 0.92f),
        topLeft = Offset(x = clampedX - backdropPadX, y = y - backdropPadY),
        size = Size(width = textWidth + (2f * backdropPadX), height = textHeight + (2f * backdropPadY)),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
    )
    drawText(
        textLayoutResult = layoutResult,
        topLeft = Offset(x = clampedX, y = y),
    )
}

private fun buildPaceMonotonePath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    if (points.size == 1) return path
    if (points.size == 2) {
        path.lineTo(points[1].x, points[1].y)
        return path
    }

    val n = points.size
    val dx = FloatArray(n - 1) { i -> points[i + 1].x - points[i].x }
    val slopes = FloatArray(n - 1) { i ->
        if (dx[i] == 0f) 0f else (points[i + 1].y - points[i].y) / dx[i]
    }
    val tangents = FloatArray(n)
    tangents[0] = slopes[0]
    tangents[n - 1] = slopes[n - 2]

    // Fritsch–Carlson monotone cubic interpolation preserves monotonic spend curves without overshoot
    for (i in 1 until (n - 1)) {
        val prevSlope = slopes[i - 1]
        val nextSlope = slopes[i]
        tangents[i] = if ((prevSlope * nextSlope) <= 0f) {
            0f
        } else {
            val w1 = (2f * dx[i]) + dx[i - 1]
            val w2 = dx[i] + (2f * dx[i - 1])
            (w1 + w2) / ((w1 / prevSlope) + (w2 / nextSlope))
        }
    }

    for (i in 0 until (n - 1)) {
        val stepX = dx[i] / 3f
        val p0 = points[i]
        val p1 = points[i + 1]
        val cp1 = Offset(p0.x + stepX, p0.y + (tangents[i] * stepX))
        val cp2 = Offset(p1.x - stepX, p1.y - (tangents[i + 1] * stepX))
        path.cubicTo(cp1.x, cp1.y, cp2.x, cp2.y, p1.x, p1.y)
    }
    return path
}

private fun nearestPacePointIndex(
    x: Float,
    width: Float,
    totalDays: Int,
    pointCount: Int,
): Int? {
    if (pointCount <= 0) return null
    if ((pointCount == 1) || (totalDays <= 1) || (width <= 0f)) return 0
    val clampedFraction = (x / width).coerceIn(0f, 1f)
    val dayOffset = (clampedFraction * (totalDays - 1)).roundToInt()
    return dayOffset.coerceIn(0, pointCount - 1)
}

private fun resolvePaceAxisDateSkeleton(window: BudgetCycleWindow): String = when {
    window.totalDays <= 1 -> "MMMd"
    window.totalDays <= 7 -> "EEE"
    (window.totalDays > 90) && (window.startDate.year != window.endDate.year) -> "yyMMM"
    window.totalDays > 90 -> "MMM"
    else -> "MMMd"
}

private fun buildPaceAxisTicks(
    window: BudgetCycleWindow,
    formatter: DateTimeFormatter,
    maxTicks: Int,
): List<PaceAxisTick> {
    val totalDays = window.totalDays.coerceAtLeast(1)
    if (maxTicks <= 0) return emptyList()
    if (totalDays == 1) {
        return listOf(PaceAxisTick(dayOffset = 0, label = window.startDate.format(formatter)))
    }

    val count = maxTicks.coerceAtLeast(2).coerceAtMost(totalDays)
    val lastOffset = totalDays - 1
    val offsets = (0 until count)
        .asSequence()
        .map { step -> ((step.toFloat() / (count - 1)) * lastOffset).roundToInt() }
        .distinct()
        .toList()

    val ticks = ArrayList<PaceAxisTick>(offsets.size)
    val seenLabels = HashSet<String>(offsets.size)
    offsets.forEach { offset ->
        val label = window.startDate.plusDays(offset.toLong()).format(formatter)
        if (seenLabels.add(label)) {
            ticks.add(PaceAxisTick(dayOffset = offset, label = label))
        }
    }
    return ticks
}

private val PACE_PLOT_HORIZONTAL_INSET = 10.dp
private val PACE_MIN_TICK_SPACING = 72.dp
private val PACE_CHART_HEIGHT = 180.dp

private const val PACE_MAX_STATIC_DOT_POINTS = 12
private const val PACE_MAX_SCRUB_HAPTIC_TICKS = 24
private const val PACE_SCRUB_HOLD_TIMEOUT_MS = 150L
private const val PACE_HORIZONTAL_DRAG_BIAS = 1.25f

@Composable
private fun PaceLegendItem(
    color: Color,
    label: String,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier.size(8.dp),
            shape = CircleShape,
            color = color,
            content = {},
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
fun BudgetCycleHistoryCard(
    period: BudgetPeriod,
    history: List<BudgetCycleHistoryEntry>,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val onTrackCount = remember(history) { history.count { !it.isOverBudget } }
    val maxBarValue = remember(history) {
        history.maxOfOrNull { entry ->
            max(entry.spent.toFloat(), entry.effectiveLimit.toFloat())
        }?.coerceAtLeast(1f) ?: 1f
    }

    val incomeColor = ChremaThemeDefaults.extendedColors.income
    val expenseColor = ChremaThemeDefaults.extendedColors.expense
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val limitLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.budget_detail_history_title),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = stringResource(
                            R.string.budget_detail_history_adherence,
                            onTrackCount,
                            history.size,
                        ),
                        style = MaterialTheme.typography.labelSmallEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(
                            horizontal = spacing.badgeHorizontal,
                            vertical = spacing.xs,
                        ),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.Bottom,
            ) {
                history.forEach { entry ->
                    val barLabel = formatShortHistoryLabel(
                        period = period,
                        window = entry.window,
                        locale = locale,
                    )
                    val spentRatio = (entry.spent.toFloat() / maxBarValue).coerceIn(0f, 1f)
                    val limitRatio = (entry.effectiveLimit.toFloat() / maxBarValue).coerceIn(0f, 1f)
                    val barColor = when {
                        entry.isOverBudget -> expenseColor
                        entry.isSelected -> incomeColor
                        else -> incomeColor.copy(alpha = 0.62f)
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            Canvas(modifier = Modifier.fillMaxWidth().height(104.dp)) {
                                val barWidth = (size.width * 0.62f).coerceAtMost(28.dp.toPx())
                                val left = (size.width - barWidth) / 2f
                                val radius = CornerRadius(8.dp.toPx(), 8.dp.toPx())

                                // Background capsule track
                                drawRoundRect(
                                    color = trackColor,
                                    topLeft = Offset(left, 0f),
                                    size = Size(barWidth, size.height),
                                    cornerRadius = radius,
                                )

                                // Actual spend fill
                                val fillHeight = (size.height * spentRatio).coerceAtLeast(
                                    if (entry.spent > BigDecimal.ZERO) 6.dp.toPx() else 0f,
                                )
                                if (fillHeight > 0f) {
                                    drawRoundRect(
                                        color = barColor,
                                        topLeft = Offset(left, size.height - fillHeight),
                                        size = Size(barWidth, fillHeight),
                                        cornerRadius = radius,
                                    )
                                }

                                // Limit tick line
                                val limitY = size.height * (1f - limitRatio)
                                drawLine(
                                    color = limitLineColor,
                                    start = Offset(left - 3.dp.toPx(), limitY),
                                    end = Offset(left + barWidth + 3.dp.toPx(), limitY),
                                    strokeWidth = 1.5.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                            }
                        }

                        Text(
                            text = barLabel,
                            style = if (entry.isSelected) {
                                MaterialTheme.typography.labelSmallEmphasized
                            } else {
                                MaterialTheme.typography.labelSmall
                            },
                            color = if (entry.isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Pace Chart - Light", showBackground = true)
@Preview(
    name = "Pace Chart - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun BudgetPaceChartPreview() {
    val start = LocalDate.of(2026, 12, 1)
    val window = BudgetCycleWindow(
        startDate = start,
        endDate = LocalDate.of(2026, 12, 31),
        totalDays = 31,
        elapsedDays = 18,
        remainingDays = 14,
        isCurrentCycle = true,
        isPastCycle = false,
        isFutureCycle = false,
    )
    val points = (1..18).map { day ->
        BudgetPacePoint(
            date = start.plusDays((day - 1).toLong()),
            dayIndex = day,
            cumulativeSpent = BigDecimal(day * 16),
            idealCumulative = BigDecimal(day * 15),
        )
    }
    ChremaTheme {
        Surface {
            BudgetPaceChartCard(
                points = points,
                window = window,
                effectiveLimit = BigDecimal("450"),
                projectedSpend = BigDecimal("496"),
                status = BudgetHealthStatus.PACING_FAST,
                locale = Locale.US,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}
