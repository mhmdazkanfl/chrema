package com.example.chrema.feature.budgets.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.feature.budgets.analytics.BudgetCycleWindow
import com.example.chrema.feature.budgets.analytics.BudgetHealthStatus
import com.example.chrema.feature.budgets.analytics.BudgetPacePoint
import com.example.chrema.ui.chart.ChartAxisTick
import com.example.chrema.ui.chart.NO_SCRUB_INDEX
import com.example.chrema.ui.chart.selectUniformAxisIndices
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale
import kotlin.math.floor
import kotlin.math.max

private val PACE_MIN_TICK_SPACING = 72.dp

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
    val indicatorColor = budgetStatusPalette(status).indicator
    var scrubbedIndex by remember(points) { mutableIntStateOf(NO_SCRUB_INDEX) }

    val hasAnySpend = remember(points) { points.any { it.cumulativeSpent > BigDecimal.ZERO } }
    val axisLabelStyle = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")

    val windowInfo = LocalWindowInfo.current
    val density = LocalDensity.current
    val maxTicks = remember(windowInfo.containerSize.width, density) {
        val screenWidthDp = with(density) { windowInfo.containerSize.width.toDp() }
        val plotWidthDp = (screenWidthDp - (spacing.screenHorizontal * 2) - (spacing.cardPadding * 2) - (PACE_PLOT_HORIZONTAL_INSET * 2))
            .coerceAtLeast(1.dp)
        floor(plotWidthDp / PACE_MIN_TICK_SPACING).toInt().coerceIn(2, 6)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.largeIncreased,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
        ) {
            PaceScrubHeader(
                points = points,
                hasAnySpend = hasAnySpend,
                selectedIndexProvider = { scrubbedIndex },
                indicatorColor = indicatorColor,
                locale = locale,
            )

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
                val maxActualFloat = remember(points) { points.maxOfOrNull { it.cumulativeSpent.toFloat() } ?: 0f }
                val projectedFloat = projectedSpend?.toFloat() ?: 0f
                val yMax = remember(limitFloat, maxActualFloat, projectedFloat) {
                    max(limitFloat, max(maxActualFloat, projectedFloat)) * 1.12f
                }
                val formattedLimit = remember(effectiveLimit, locale) {
                    formatCurrency(amount = effectiveLimit, locale = locale)
                }
                val limitLabel = "${stringResource(R.string.budget_detail_pace_limit)}: $formattedLimit"
                val latestSpentText = remember(points, locale) {
                    formatCurrency(amount = points.last().cumulativeSpent, locale = locale)
                }
                val chartDescription = stringResource(
                    R.string.budget_detail_pace_chart_description,
                    formatDateSkeleton(window.startDate, "yMMMd", locale),
                    formatDateSkeleton(window.endDate, "yMMMd", locale),
                    latestSpentText,
                    formattedLimit,
                )
                val axisTicks = remember(window, locale, maxTicks) {
                    buildPaceAxisTicks(window = window, locale = locale, maxTicks = maxTicks)
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    BudgetPaceLineChartCanvas(
                        points = points,
                        totalDays = totalDays,
                        isCurrentCycle = window.isCurrentCycle,
                        limitFloat = limitFloat,
                        projectedSpend = projectedSpend,
                        yMax = yMax,
                        selectedIndexProvider = { scrubbedIndex },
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

                    PaceAxisTickRow(
                        axisTicks = axisTicks,
                        points = points,
                        selectedIndexProvider = { scrubbedIndex },
                        highlightColor = indicatorColor,
                        labelStyle = axisLabelStyle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = PACE_PLOT_HORIZONTAL_INSET),
                    )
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
private fun PaceScrubHeader(
    points: List<BudgetPacePoint>,
    hasAnySpend: Boolean,
    selectedIndexProvider: () -> Int,
    indicatorColor: Color,
    locale: Locale,
) {
    val spacing = ChremaThemeDefaults.spacing
    val rawIndex = selectedIndexProvider()
    val isScrubbing = isScrubbingIndex(rawIndex, points.size)
    val activePoint = points.getOrNull(paceIndexOrLast(rawIndex, points.size))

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
                val dateText = remember(activePoint.date, locale) {
                    formatShortDate(date = activePoint.date, locale = locale)
                }
                Text(
                    text = dateText,
                    style = (if (isScrubbing) MaterialTheme.typography.labelLargeEmphasized else MaterialTheme.typography.labelMedium)
                        .copy(fontFeatureSettings = "tnum"),
                    color = if (isScrubbing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }

        if (hasAnySpend && (activePoint != null)) {
            val formattedSpent = remember(activePoint.cumulativeSpent, locale) {
                formatCurrency(amount = activePoint.cumulativeSpent, locale = locale)
            }
            val formattedIdeal = remember(activePoint.idealCumulative, locale) {
                formatCurrency(amount = activePoint.idealCumulative, locale = locale)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.compactGap),
                verticalArrangement = Arrangement.Center,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.budget_detail_pace_scrub_actual, formattedSpent),
                    style = MaterialTheme.typography.labelMediumEmphasized.copy(fontFeatureSettings = "tnum"),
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
                    text = stringResource(R.string.budget_detail_pace_scrub_ideal, formattedIdeal),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = if (isScrubbing) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PaceAxisTickRow(
    axisTicks: List<ChartAxisTick>,
    points: List<BudgetPacePoint>,
    selectedIndexProvider: () -> Int,
    highlightColor: Color,
    labelStyle: TextStyle,
    modifier: Modifier = Modifier,
) {
    val rawIndex = selectedIndexProvider()
    val isScrubbing = isScrubbingIndex(rawIndex, points.size)
    val activeDayOffset = if (isScrubbing) points[rawIndex].dayIndex - 1 else -1

    Row(
        modifier = modifier,
        horizontalArrangement = if (axisTicks.size <= 1) Arrangement.Center else Arrangement.SpaceBetween,
    ) {
        axisTicks.forEach { tick ->
            Text(
                text = tick.label,
                style = labelStyle,
                color = if (isScrubbing && (tick.index == activeDayOffset)) {
                    highlightColor
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PaceLegendItem(color: Color, label: String) {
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

private fun buildPaceAxisTicks(
    window: BudgetCycleWindow,
    locale: Locale,
    maxTicks: Int,
): List<ChartAxisTick> {
    val skeleton = when {
        window.totalDays <= 1 -> "MMMd"
        window.totalDays <= 7 -> "EEE"
        (window.totalDays > 90) && (window.startDate.year != window.endDate.year) -> "yyMMM"
        window.totalDays > 90 -> "MMM"
        else -> "MMMd"
    }
    val indices = selectUniformAxisIndices(pointCount = window.totalDays, maxLabels = maxTicks)
    val seen = HashSet<String>(indices.size)
    return buildList(indices.size) {
        for (offset in indices) {
            val label = formatDateSkeleton(window.startDate.plusDays(offset.toLong()), skeleton, locale)
            if (seen.add(label)) add(ChartAxisTick(index = offset, label = label))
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
