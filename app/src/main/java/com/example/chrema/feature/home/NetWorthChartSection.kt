package com.example.chrema.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.core.format.formatSignedCurrency
import com.example.chrema.core.format.formatSignedPercent
import com.example.chrema.ui.ChremaEmptyState
import com.example.chrema.ui.ChremaEmptyStateDefaults
import com.example.chrema.ui.ChremaEmptyStateSize
import com.example.chrema.ui.chart.NO_SCRUB_INDEX
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.floor

private val MIN_TICK_SPACING = 72.dp
private val COMPACT_CHART_HEIGHT = 212.dp
private val WIDE_CHART_HEIGHT = 268.dp

@Immutable
private data class NetWorthReadoutValues(
    val deltaAmount: BigDecimal,
    val changePercent: Double?,
    val isNegativeTrend: Boolean,
)

@Immutable
private data class NetWorthDeltaSnapshot(
    val range: NetWorthRange,
    val baselineAmount: BigDecimal,
    val latestAmount: BigDecimal,
)

@Composable
fun NetWorthChartSection(
    series: PreparedNetWorthSeries,
    selectedRange: NetWorthRange,
    onSelectRange: (NetWorthRange) -> Unit,
    isBalanceVisible: Boolean,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val points = series.points

    if (points.isEmpty()) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(top = spacing.sm),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal),
            ) {
                Text(
                    text = stringResource(R.string.home_net_worth_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(spacing.md))
                ChremaEmptyState(
                    iconRes = R.drawable.ic_trending_up,
                    title = stringResource(R.string.home_net_worth_empty),
                    description = stringResource(R.string.home_accounts_empty_subtitle),
                    size = ChremaEmptyStateSize.Compact,
                    colors = ChremaEmptyStateDefaults.colors(),
                    badgePolygons = ChremaEmptyStateDefaults.PrimaryPolygons,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(modifier = Modifier.height(spacing.lg))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        }
        return
    }

    val scrubbedIndexState = remember(points, selectedRange) { mutableIntStateOf(NO_SCRUB_INDEX) }
    val baselineAmount = points.first().amount
    val latestAmount = points.last().amount
    val isOverallNegative = latestAmount < baselineAmount

    val positiveLineColor = MaterialTheme.colorScheme.primary
    val negativeLineColor = ChremaThemeDefaults.extendedColors.expense
    val targetLineColor = if (isOverallNegative) negativeLineColor else positiveLineColor
    val lineColorState = animateColorAsState(
        targetValue = targetLineColor,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "netWorthLineColor",
    )
    val negativeTrendProgressState = animateFloatAsState(
        targetValue = if (isOverallNegative) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "netWorthNegativeTrendProgress",
    )

    val axisLabelStyle = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
    val yDomain = series.yDomain

    val highLabel = remember(points, yDomain.peakIndex, locale, isBalanceVisible) {
        if (isBalanceVisible) formatCurrency(points[yDomain.peakIndex].amount, locale) else null
    }
    val lowLabel = remember(points, yDomain.troughIndex, yDomain.isFlat, locale, isBalanceVisible) {
        if (isBalanceVisible && !yDomain.isFlat) {
            formatCurrency(points[yDomain.troughIndex].amount, locale)
        } else {
            null
        }
    }
    val zeroLabel = remember(locale) { NumberFormat.getIntegerInstance(locale).format(0) }
    val firstDate = remember(points, locale) { formatDateSkeleton(points.first().date, "yMMMd", locale) }
    val lastDate = remember(points, locale) { formatDateSkeleton(points.last().date, "yMMMd", locale) }
    val latestFormatted = remember(points, locale) { formatCurrency(points.last().amount, locale) }
    val chartDescription = when {
        (points.size == 1) && isBalanceVisible -> stringResource(
            R.string.home_net_worth_chart_description_single,
            firstDate,
            latestFormatted,
        )
        points.size == 1 -> stringResource(
            R.string.home_net_worth_chart_description_single_hidden,
            firstDate,
        )
        isBalanceVisible -> stringResource(
            R.string.home_net_worth_chart_description,
            firstDate,
            lastDate,
            latestFormatted,
        )
        else -> stringResource(
            R.string.home_net_worth_chart_description_hidden,
            firstDate,
            lastDate,
        )
    }

    val density = LocalDensity.current
    val containerSize = LocalWindowInfo.current.containerSize
    val containerWidthDp = with(density) { containerSize.width.toDp() }
    val isLandscape = containerSize.width > containerSize.height
    val chartHeight = if (isLandscape || (containerWidthDp >= 600.dp)) {
        WIDE_CHART_HEIGHT
    } else {
        COMPACT_CHART_HEIGHT
    }
    val plotWidthDp = (containerWidthDp - (spacing.screenHorizontal * 2)).coerceAtLeast(1.dp)
    val maxTicks = floor(plotWidthDp / MIN_TICK_SPACING).toInt().coerceIn(2, 10)
    val axisTicks = remember(points, series.axisSkeleton, locale, maxTicks) {
        buildNetWorthAxisTicks(
            points = points,
            skeleton = series.axisSkeleton,
            locale = locale,
            maxTicks = maxTicks,
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = spacing.sm),
    ) {
        NetWorthHeaderReadout(
            points = points,
            selectedIndexProvider = { scrubbedIndexState.intValue },
            selectedRange = selectedRange,
            isBalanceVisible = isBalanceVisible,
            locale = locale,
            modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
        )

        Spacer(modifier = Modifier.height(spacing.md))

        NetWorthLineChartCanvas(
            yDomain = yDomain,
            highLabel = highLabel,
            lowLabel = lowLabel,
            zeroLabel = zeroLabel,
            selectedIndexProvider = { scrubbedIndexState.intValue },
            lineColorProvider = { lineColorState.value },
            negativeTrendProgressProvider = { negativeTrendProgressState.value },
            positiveLineColor = positiveLineColor,
            negativeLineColor = negativeLineColor,
            pointBorderColor = MaterialTheme.colorScheme.surface,
            gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
            zeroLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
            cursorColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            labelStyle = axisLabelStyle,
            onSelectIndex = { scrubbedIndexState.intValue = it },
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
                .semantics { contentDescription = chartDescription },
        )

        Spacer(modifier = Modifier.height(spacing.compactGap))

        NetWorthAxisTickRow(
            selectedRange = selectedRange,
            axisTicks = axisTicks,
            selectedIndexProvider = { scrubbedIndexState.intValue },
            lineColorProvider = { lineColorState.value },
            labelStyle = axisLabelStyle,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal),
        )

        Spacer(modifier = Modifier.height(spacing.lg))

        NetWorthRangeSelector(
            selectedRange = selectedRange,
            onSelectRange = onSelectRange,
            modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
        )

        Spacer(modifier = Modifier.height(spacing.lg))

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    }
}

@Composable
private fun NetWorthHeaderReadout(
    points: List<NetWorthPoint>,
    selectedIndexProvider: () -> Int,
    selectedRange: NetWorthRange,
    isBalanceVisible: Boolean,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val motionScheme = MaterialTheme.motionScheme
    val rawIndex = selectedIndexProvider()
    val isScrubbing = rawIndex != NO_SCRUB_INDEX
    val activePoint = if (isScrubbing) {
        points[rawIndex.coerceIn(0, points.lastIndex)]
    } else {
        points.last()
    }
    val formattedActive = remember(activePoint.amount, locale) {
        formatCurrency(activePoint.amount, locale)
    }
    val deltaSnapshot = remember(selectedRange, points) {
        NetWorthDeltaSnapshot(
            range = selectedRange,
            baselineAmount = points.first().amount,
            latestAmount = points.last().amount,
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.listItemTextGap),
    ) {
        Text(
            text = stringResource(R.string.home_net_worth_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        SensitiveAmountText(
            isVisible = isBalanceVisible,
            formattedAmount = formattedActive,
            style = MaterialTheme.typography.headlineLargeEmphasized.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurface,
            label = "netWorthValueVisibility",
        )

        AnimatedContent(
            targetState = deltaSnapshot,
            contentKey = { it.range },
            transitionSpec = {
                val isExpanding = targetState.range.ordinal > initialState.range.ordinal
                val spatial = motionScheme.fastSpatialSpec<IntOffset>()
                val effects = motionScheme.fastEffectsSpec<Float>()
                val enterOffset: (Int) -> Int = { width -> if (isExpanding) width / 5 else -width / 5 }
                val exitOffset: (Int) -> Int = { width -> if (isExpanding) -width / 5 else width / 5 }
                (slideInHorizontally(animationSpec = spatial, initialOffsetX = enterOffset) +
                    fadeIn(animationSpec = effects))
                    .togetherWith(
                        slideOutHorizontally(animationSpec = spatial, targetOffsetX = exitOffset) +
                            fadeOut(animationSpec = effects),
                    )
                    .using(SizeTransform(clip = false))
            },
            label = "netWorthRangeDelta",
            modifier = Modifier.fillMaxWidth(),
        ) { snapshot ->
            val isActiveRange = snapshot.range == selectedRange
            val snapshotScrubIndex = if (isActiveRange) selectedIndexProvider() else NO_SCRUB_INDEX
            val isSnapshotScrubbing = isActiveRange && (snapshotScrubIndex != NO_SCRUB_INDEX)
            val snapshotPoint = if (isSnapshotScrubbing) {
                points[snapshotScrubIndex.coerceIn(0, points.lastIndex)]
            } else {
                null
            }
            val effectiveAmount = snapshotPoint?.amount ?: snapshot.latestAmount
            val values = remember(snapshot.baselineAmount, effectiveAmount) {
                val delta = effectiveAmount.subtract(snapshot.baselineAmount)
                NetWorthReadoutValues(
                    deltaAmount = delta,
                    changePercent = calculateNetWorthChangePercent(snapshot.baselineAmount, effectiveAmount),
                    isNegativeTrend = delta < BigDecimal.ZERO,
                )
            }
            val deltaColor = animateColorAsState(
                targetValue = if (values.isNegativeTrend) {
                    ChremaThemeDefaults.extendedColors.expense
                } else {
                    ChremaThemeDefaults.extendedColors.income
                },
                animationSpec = motionScheme.defaultEffectsSpec(),
                label = "netWorthDeltaColor",
            )
            val formattedDelta = remember(values.deltaAmount, locale) {
                formatSignedCurrency(values.deltaAmount, locale)
            }
            val formattedPercent = remember(values.changePercent, locale) {
                values.changePercent?.let { formatSignedPercent(it, locale) }
            }
            val deltaDisplayText = when {
                !isBalanceVisible -> formattedPercent
                formattedPercent != null -> stringResource(
                    R.string.home_net_worth_delta_with_percent,
                    formattedDelta,
                    formattedPercent,
                )
                else -> formattedDelta
            }
            val periodOrDateText = if (snapshotPoint != null) {
                formatDateSkeleton(snapshotPoint.date, "yMMMd", locale)
            } else {
                stringResource(snapshot.range.periodLabelRes)
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.compactGap),
                verticalArrangement = Arrangement.Center,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                if (deltaDisplayText != null) {
                    Text(
                        text = deltaDisplayText,
                        style = MaterialTheme.typography.labelLargeEmphasized.copy(fontFeatureSettings = "tnum"),
                        color = deltaColor.value,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Text(
                    text = periodOrDateText,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = if (isSnapshotScrubbing) {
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
}
