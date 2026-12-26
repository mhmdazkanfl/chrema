package com.example.chrema.feature.budgets

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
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
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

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
    val haptic = LocalHapticFeedback.current
    val latestPoints by rememberUpdatedState(points)
    var scrubbedIndex by remember(points) { mutableStateOf<Int?>(null) }

    val hasAnySpend = remember(points) {
        points.any { it.cumulativeSpent > BigDecimal.ZERO }
    }
    val scrubbedPoint = scrubbedIndex?.let { index -> points.getOrNull(index) }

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
                    text = stringResource(R.string.budget_detail_pace_chart_title),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                scrubbedPoint?.let { point ->
                    Text(
                        text = formatShortDate(date = point.date, locale = locale),
                        style = MaterialTheme.typography.labelLargeEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            if (scrubbedPoint != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.lg),
                ) {
                    Text(
                        text = stringResource(
                            R.string.budget_detail_pace_scrub_actual,
                            formatCurrency(amount = scrubbedPoint.cumulativeSpent, locale = locale),
                        ),
                        style = MaterialTheme.typography.labelMediumEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = indicatorColor,
                    )
                    Text(
                        text = stringResource(
                            R.string.budget_detail_pace_scrub_ideal,
                            formatCurrency(amount = scrubbedPoint.idealCumulative, locale = locale),
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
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
                val limitColor = MaterialTheme.colorScheme.outline
                val idealColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                val scrubberColor = MaterialTheme.colorScheme.onSurface
                val dotHaloColor = MaterialTheme.colorScheme.surfaceContainerLow

                val limitFloat = effectiveLimit.toFloat().coerceAtLeast(1f)
                val maxActualFloat = remember(points) {
                    points.maxOfOrNull { it.cumulativeSpent.toFloat() } ?: 0f
                }
                val projectedFloat = projectedSpend?.toFloat() ?: 0f
                val yMax = remember(limitFloat, maxActualFloat, projectedFloat) {
                    max(limitFloat, max(maxActualFloat, projectedFloat)) * 1.12f
                }
                val totalDays = window.totalDays.coerceAtLeast(1)

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                        .pointerInput(totalDays) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val currentPoints = latestPoints
                                if (currentPoints.isEmpty()) return@awaitEachGesture

                                fun resolveIndex(xPos: Float): Int {
                                    val chartWidth = size.width.toFloat().coerceAtLeast(1f)
                                    val dayFraction = (xPos / chartWidth).coerceIn(0f, 1f)
                                    val targetDay = (dayFraction * (totalDays - 1)).roundToInt() + 1
                                    return (targetDay - 1).coerceIn(0, currentPoints.lastIndex)
                                }

                                var lastIdx = resolveIndex(down.position.x)
                                scrubbedIndex = lastIdx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                                do {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull() ?: break
                                    if (!change.pressed) {
                                        break
                                    }
                                    val nextIdx = resolveIndex(change.position.x)
                                    if (nextIdx != lastIdx) {
                                        lastIdx = nextIdx
                                        scrubbedIndex = nextIdx
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                } while (true)
                                scrubbedIndex = null
                            }
                        },
                ) {
                    val topPad = 12.dp.toPx()
                    val bottomPad = 12.dp.toPx()
                    val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                    val chartWidth = size.width.coerceAtLeast(1f)
                    val denomDays = (totalDays - 1).coerceAtLeast(1).toFloat()

                    fun xForDay(dayIndex: Int): Float =
                        (((dayIndex - 1).coerceAtLeast(0).toFloat() / denomDays) * chartWidth)
                            .coerceIn(0f, chartWidth)

                    fun yForValue(value: Float): Float {
                        val normalized = (value / yMax).coerceIn(0f, 1f)
                        return topPad + ((1f - normalized) * chartHeight)
                    }

                    // Baseline
                    val baselineY = yForValue(0f)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, baselineY),
                        end = Offset(chartWidth, baselineY),
                        strokeWidth = 1.dp.toPx(),
                    )

                    // Budget limit horizontal guide line
                    val limitY = yForValue(limitFloat)
                    drawLine(
                        color = limitColor.copy(alpha = 0.65f),
                        start = Offset(0f, limitY),
                        end = Offset(chartWidth, limitY),
                        strokeWidth = 1.25.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                    )

                    // Ideal linear pace diagonal guide line
                    drawLine(
                        color = idealColor,
                        start = Offset(0f, baselineY),
                        end = Offset(chartWidth, limitY),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
                    )

                    // Actual cumulative spending path + gradient fill
                    val linePath = Path()
                    val fillPath = Path()
                    points.forEachIndexed { idx, pt ->
                        val x = xForDay(pt.dayIndex)
                        val y = yForValue(pt.cumulativeSpent.toFloat())
                        if (idx == 0) {
                            linePath.moveTo(x, y)
                            fillPath.moveTo(x, baselineY)
                            fillPath.lineTo(x, y)
                        } else {
                            linePath.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }
                    }
                    val lastPoint = points.last()
                    val lastX = xForDay(lastPoint.dayIndex)
                    val lastY = yForValue(lastPoint.cumulativeSpent.toFloat())
                    fillPath.lineTo(lastX, baselineY)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                indicatorColor.copy(alpha = 0.28f),
                                indicatorColor.copy(alpha = 0.02f),
                            ),
                            startY = topPad,
                            endY = baselineY,
                        ),
                    )

                    drawPath(
                        path = linePath,
                        color = indicatorColor,
                        style = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )

                    // Projected end-of-cycle dotted extension
                    if (window.isCurrentCycle && (projectedSpend != null) && (lastPoint.dayIndex < totalDays)) {
                        val endY = yForValue(projectedSpend.toFloat())
                        drawLine(
                            color = indicatorColor.copy(alpha = 0.65f),
                            start = Offset(lastX, lastY),
                            end = Offset(chartWidth, endY),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f), 0f),
                        )
                        drawCircle(
                            color = indicatorColor.copy(alpha = 0.7f),
                            radius = 3.5.dp.toPx(),
                            center = Offset(chartWidth, endY),
                        )
                    }

                    // Active point or scrubbed point marker
                    val activePoint = scrubbedPoint ?: lastPoint
                    val activeX = xForDay(activePoint.dayIndex)
                    val activeY = yForValue(activePoint.cumulativeSpent.toFloat())

                    if (scrubbedPoint != null) {
                        drawLine(
                            color = scrubberColor.copy(alpha = 0.25f),
                            start = Offset(activeX, topPad),
                            end = Offset(activeX, baselineY),
                            strokeWidth = 1.5.dp.toPx(),
                        )
                    }

                    drawCircle(
                        color = dotHaloColor,
                        radius = 7.dp.toPx(),
                        center = Offset(activeX, activeY),
                    )
                    drawCircle(
                        color = indicatorColor,
                        radius = 4.5.dp.toPx(),
                        center = Offset(activeX, activeY),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.lg),
                    verticalAlignment = Alignment.CenterVertically,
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
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "${stringResource(R.string.budget_detail_pace_limit)}: ${
                            formatCurrency(amount = effectiveLimit, locale = locale)
                        }",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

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
