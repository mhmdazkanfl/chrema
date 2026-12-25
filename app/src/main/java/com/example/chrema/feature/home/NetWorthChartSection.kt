package com.example.chrema.feature.home

import android.content.res.Configuration
import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonSize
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
import androidx.compose.ui.platform.LocalConfiguration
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin

@Immutable
data class NetWorthPoint(
    val date: LocalDate,
    val amount: BigDecimal,
)

enum class NetWorthRange(
    @param:StringRes val labelRes: Int,
    @param:StringRes val contentDescriptionRes: Int,
    @param:StringRes val periodLabelRes: Int,
) {
    ONE_WEEK(
        labelRes = R.string.home_net_worth_range_1w,
        contentDescriptionRes = R.string.home_net_worth_range_1w_description,
        periodLabelRes = R.string.home_net_worth_period_1w,
    ),
    ONE_MONTH(
        labelRes = R.string.home_net_worth_range_1m,
        contentDescriptionRes = R.string.home_net_worth_range_1m_description,
        periodLabelRes = R.string.home_net_worth_period_1m,
    ),
    SIX_MONTHS(
        labelRes = R.string.home_net_worth_range_6m,
        contentDescriptionRes = R.string.home_net_worth_range_6m_description,
        periodLabelRes = R.string.home_net_worth_period_6m,
    ),
    ONE_YEAR(
        labelRes = R.string.home_net_worth_range_1y,
        contentDescriptionRes = R.string.home_net_worth_range_1y_description,
        periodLabelRes = R.string.home_net_worth_period_1y,
    ),
    MAX(
        labelRes = R.string.home_net_worth_range_max,
        contentDescriptionRes = R.string.home_net_worth_range_max_description,
        periodLabelRes = R.string.home_net_worth_period_max,
    ),
}

private enum class ScrubStartOutcome {
    SCRUBBING,
    CANCELLED,
}

@Immutable
private data class ChartYDomain(
    val min: Double,
    val max: Double,
    val normalizedValues: List<Float>,
    val peakIndex: Int,
    val troughIndex: Int,
    val isFlat: Boolean,
    val zeroFraction: Float?,
)

@Composable
fun NetWorthChartSection(
    points: List<NetWorthPoint>,
    selectedRange: NetWorthRange,
    onSelectRange: (NetWorthRange) -> Unit,
    isBalanceVisible: Boolean,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val visiblePoints = remember(points, selectedRange) {
        prepareNetWorthSeries(rawPoints = points, range = selectedRange)
    }

    var scrubbedIndex by remember(visiblePoints) { mutableStateOf<Int?>(null) }

    val fullDateFormatter = remember(locale) {
        val pattern = DateFormat.getBestDateTimePattern(locale, "yMMMd")
        DateTimeFormatter.ofPattern(pattern, locale)
    }
    val axisDateFormatter = remember(locale, selectedRange, visiblePoints) {
        val skeleton = resolveAxisDateSkeleton(
            range = selectedRange,
            points = visiblePoints,
        )
        val pattern = DateFormat.getBestDateTimePattern(locale, skeleton)
        DateTimeFormatter.ofPattern(pattern, locale)
    }

    val activeIndex = scrubbedIndex?.coerceIn(0, (visiblePoints.lastIndex).coerceAtLeast(0))
    val isScrubbing = activeIndex != null
    val activePoint = if (visiblePoints.isNotEmpty()) {
        visiblePoints[activeIndex ?: visiblePoints.lastIndex]
    } else {
        null
    }
    val baselinePoint = visiblePoints.firstOrNull()

    val deltaAmount = remember(baselinePoint, activePoint) {
        if ((baselinePoint != null) && (activePoint != null)) {
            activePoint.amount.subtract(baselinePoint.amount)
        } else {
            null
        }
    }
    val changePercent = remember(baselinePoint, activePoint) {
        if ((baselinePoint != null) && (activePoint != null)) {
            calculateNetWorthChangePercent(
                start = baselinePoint.amount,
                end = activePoint.amount,
            )
        } else {
            null
        }
    }
    val isNegativeTrend = remember(deltaAmount) {
        (deltaAmount != null) && (deltaAmount < BigDecimal.ZERO)
    }

    val lineColor by animateColorAsState(
        targetValue = if (isNegativeTrend) {
            ChremaThemeDefaults.extendedColors.expense
        } else {
            MaterialTheme.colorScheme.primary
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "netWorthLineColor",
    )
    val deltaTextColor by animateColorAsState(
        targetValue = if (isNegativeTrend) {
            ChremaThemeDefaults.extendedColors.expense
        } else {
            ChremaThemeDefaults.extendedColors.income
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "netWorthDeltaColor",
    )

    val formattedActiveAmount = remember(activePoint, locale) {
        if (activePoint != null) {
            formatCurrency(amount = activePoint.amount, locale = locale)
        } else {
            ""
        }
    }
    val formattedDeltaAmount = remember(deltaAmount, locale) {
        deltaAmount?.let { formatSignedCurrencyDelta(delta = it, locale = locale) }
    }
    val formattedChangePercent = remember(changePercent, locale) {
        changePercent?.let { formatSignedPercent(value = it, locale = locale) }
    }
    val deltaDisplayText = when {
        !isBalanceVisible -> formattedChangePercent
        (formattedDeltaAmount != null) && (formattedChangePercent != null) -> stringResource(
            R.string.home_net_worth_delta_with_percent,
            formattedDeltaAmount,
            formattedChangePercent,
        )

        else -> formattedDeltaAmount ?: formattedChangePercent
    }

    val periodOrDateText = if (isScrubbing && (activePoint != null)) {
        activePoint.date.format(fullDateFormatter)
    } else {
        stringResource(selectedRange.periodLabelRes)
    }

    val hiddenText = stringResource(R.string.home_balance_hidden)
    val headlineStyle = MaterialTheme.typography.headlineLargeEmphasized.copy(
        fontFeatureSettings = "tnum",
    )
    val deltaStyle = MaterialTheme.typography.labelLargeEmphasized.copy(
        fontFeatureSettings = "tnum",
    )
    val metaStyle = MaterialTheme.typography.bodySmall.copy(
        fontFeatureSettings = "tnum",
    )
    val axisLabelStyle = MaterialTheme.typography.labelSmall.copy(
        fontFeatureSettings = "tnum",
    )

    val spacing = ChremaThemeDefaults.spacing
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = spacing.sm),
    ) {
        if (visiblePoints.isEmpty()) {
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.home_net_worth_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.height(spacing.lg))
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )
            return@Column
        }

        // Fixed header above the chart (updates in place on scrub)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(spacing.listItemTextGap),
        ) {
            Text(
                text = stringResource(R.string.home_net_worth_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
            AnimatedContent(
                targetState = isBalanceVisible,
                transitionSpec = {
                    fadeIn(animationSpec = fadeSpec) togetherWith
                        fadeOut(animationSpec = fadeSpec)
                },
                label = "netWorthValueVisibility",
            ) { visible ->
                Text(
                    text = if (visible) formattedActiveAmount else hiddenText,
                    style = headlineStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.compactGap),
                verticalArrangement = Arrangement.Center,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                if (deltaDisplayText != null) {
                    Text(
                        text = deltaDisplayText,
                        style = deltaStyle,
                        color = deltaTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "•",
                        style = metaStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Text(
                    text = periodOrDateText,
                    style = metaStyle,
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

        Spacer(modifier = Modifier.height(spacing.md))

        val isLandscape = LocalConfiguration.current.orientation ==
            Configuration.ORIENTATION_LANDSCAPE
        val yDomain = remember(visiblePoints) { computeChartYDomain(visiblePoints) }
        val highLabel = remember(visiblePoints, yDomain, locale, isBalanceVisible) {
            if (isBalanceVisible && visiblePoints.isNotEmpty()) {
                formatCurrency(
                    amount = visiblePoints[yDomain.peakIndex].amount,
                    locale = locale,
                )
            } else {
                null
            }
        }
        val lowLabel = remember(visiblePoints, yDomain, locale, isBalanceVisible) {
            if (isBalanceVisible && visiblePoints.isNotEmpty() && !yDomain.isFlat) {
                formatCurrency(
                    amount = visiblePoints[yDomain.troughIndex].amount,
                    locale = locale,
                )
            } else {
                null
            }
        }
        val zeroLabel = remember(locale) {
            NumberFormat.getIntegerInstance(locale).format(0)
        }
        val chartDescription = buildChartContentDescription(
            points = visiblePoints,
            isBalanceVisible = isBalanceVisible,
            locale = locale,
            dateFormatter = fullDateFormatter,
        )

        // Full-bleed chart canvas + width-adaptive X-axis ticks
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val chartHeight = resolveChartHeight(
                availableWidth = maxWidth,
                isLandscape = isLandscape,
            )
            val plotWidthDp = (maxWidth - (spacing.screenHorizontal * 2)).coerceAtLeast(1.dp)
            val maxTicks = floor(plotWidthDp / MIN_TICK_SPACING).toInt().coerceIn(2, 10)
            val axisTicks = remember(visiblePoints, axisDateFormatter, maxTicks) {
                buildAxisTicks(
                    points = visiblePoints,
                    formatter = axisDateFormatter,
                    maxTicks = maxTicks,
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                NetWorthLineChartCanvas(
                    points = visiblePoints,
                    yDomain = yDomain,
                    selectedIndex = activeIndex,
                    highLabel = highLabel,
                    lowLabel = lowLabel,
                    zeroLabel = zeroLabel,
                    lineColor = lineColor,
                    pointBorderColor = MaterialTheme.colorScheme.surface,
                    gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    zeroLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                    cursorColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    labelStyle = axisLabelStyle,
                    onSelectIndex = { scrubbedIndex = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(chartHeight)
                        .semantics { contentDescription = chartDescription },
                )

                Spacer(modifier = Modifier.height(spacing.compactGap))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenHorizontal),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    axisTicks.forEach { (index, label) ->
                        val isHighlighted = index == activeIndex
                        Text(
                            text = label,
                            style = axisLabelStyle,
                            color = if (isHighlighted) {
                                lineColor
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(spacing.lg))

        NetWorthRangeSelector(
            selectedRange = selectedRange,
            onSelectRange = onSelectRange,
            modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
        )

        Spacer(modifier = Modifier.height(spacing.lg))

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        )
    }
}

@Composable
private fun NetWorthRangeSelector(
    selectedRange: NetWorthRange,
    onSelectRange: (NetWorthRange) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val ranges = NetWorthRange.entries
    val labelStyle = MaterialTheme.typography.labelMediumEmphasized.copy(
        fontFeatureSettings = "tnum",
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        ranges.forEachIndexed { index, range ->
            val checked = range == selectedRange
            val description = stringResource(range.contentDescriptionRes)
            val shapes = when (index) {
                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                ranges.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }

            FilledTonalToggleButton(
                checked = checked,
                onCheckedChange = { isChecked ->
                    if (isChecked) {
                        onSelectRange(range)
                    }
                },
                buttonSize = ToggleButtonSize.ExtraSmall,
                shapes = shapes,
                contentPadding = PaddingValues(
                    horizontal = spacing.xs,
                    vertical = spacing.pillVertical,
                ),
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = description },
            ) {
                Text(
                    text = stringResource(range.labelRes),
                    style = labelStyle,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun buildChartContentDescription(
    points: List<NetWorthPoint>,
    isBalanceVisible: Boolean,
    locale: Locale,
    dateFormatter: DateTimeFormatter,
): String {
    if (points.isEmpty()) return stringResource(R.string.home_net_worth_empty)
    val firstDate = points.first().date.format(dateFormatter)
    val lastDate = points.last().date.format(dateFormatter)
    val latestValue = remember(points, locale) {
        formatCurrency(amount = points.last().amount, locale = locale)
    }
    return when {
        (points.size == 1) && isBalanceVisible -> stringResource(
            R.string.home_net_worth_chart_description_single,
            firstDate,
            latestValue,
        )

        points.size == 1 -> stringResource(
            R.string.home_net_worth_chart_description_single_hidden,
            firstDate,
        )

        isBalanceVisible -> stringResource(
            R.string.home_net_worth_chart_description,
            firstDate,
            lastDate,
            latestValue,
        )

        else -> stringResource(
            R.string.home_net_worth_chart_description_hidden,
            firstDate,
            lastDate,
        )
    }
}

@Composable
private fun NetWorthLineChartCanvas(
    points: List<NetWorthPoint>,
    yDomain: ChartYDomain,
    selectedIndex: Int?,
    highLabel: String?,
    lowLabel: String?,
    zeroLabel: String,
    lineColor: Color,
    pointBorderColor: Color,
    gridColor: Color,
    zeroLineColor: Color,
    cursorColor: Color,
    labelColor: Color,
    labelStyle: TextStyle,
    onSelectIndex: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val horizontalContentPadding = spacing.screenHorizontal
    val plotHorizontalInset = horizontalContentPadding / 2
    val plotVerticalInset = spacing.xl + spacing.xxs
    val labelGapDp = spacing.compactGap
    val zeroLabelGapDp = spacing.xxs
    val labelBackdropPadX = spacing.xs
    val labelBackdropPadY = spacing.xxs / 2
    val hapticFeedback = LocalHapticFeedback.current
    val textMeasurer = rememberTextMeasurer()
    val currentOnSelectIndex by rememberUpdatedState(onSelectIndex)

    Canvas(
        modifier = modifier.pointerInput(points, plotHorizontalInset) {
            val plotInsetPx = plotHorizontalInset.toPx()
            val touchSlop = viewConfiguration.touchSlop
            val hapticStep = (points.size / MAX_SCRUB_HAPTIC_TICKS).coerceAtLeast(1)

            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val pointerId = down.id
                val startPosition = down.position
                var currentPosition = startPosition
                var outcome: ScrubStartOutcome? = null

                // Capture scrubbing only after a ~150 ms hold or once horizontal drag dominates
                val timeoutResult = withTimeoutOrNull(SCRUB_HOLD_TIMEOUT_MS) {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) {
                            outcome = ScrubStartOutcome.CANCELLED
                            break
                        }
                        currentPosition = change.position
                        val dx = abs(currentPosition.x - startPosition.x)
                        val dy = abs(currentPosition.y - startPosition.y)
                        if ((dx > touchSlop) || (dy > touchSlop)) {
                            outcome = if (dx > (dy * HORIZONTAL_DRAG_BIAS)) {
                                change.consume()
                                ScrubStartOutcome.SCRUBBING
                            } else {
                                ScrubStartOutcome.CANCELLED
                            }
                            break
                        }
                    }
                }

                val shouldScrub = (timeoutResult == null) ||
                    (outcome == ScrubStartOutcome.SCRUBBING)
                if (!shouldScrub) return@awaitEachGesture

                var lastScrubbedIndex: Int? = null
                var lastHapticIndex: Int? = null

                fun updateSelection(x: Float, forceHaptic: Boolean = false) {
                    val plotWidth = (size.width - (2f * plotInsetPx)).coerceAtLeast(0f)
                    val index = nearestSnapshotIndex(
                        x = x - plotInsetPx,
                        width = plotWidth,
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
        val normalizedValues = yDomain.normalizedValues
        if (normalizedValues.isEmpty()) return@Canvas

        val plotLeft = plotHorizontalInset.toPx()
        val plotRight = (size.width - plotLeft).coerceAtLeast(plotLeft)
        val plotTop = plotVerticalInset.toPx()
        val plotBottom = (size.height - plotTop).coerceAtLeast(plotTop)
        val plotWidth = plotRight - plotLeft
        val plotHeight = plotBottom - plotTop

        val dashEffect = PathEffect.dashPathEffect(
            intervals = floatArrayOf(4.dp.toPx(), 4.dp.toPx()),
        )

        // Subtle background horizontal guide lines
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

        // Distinct zero baseline whenever net worth crosses 0
        val zeroFraction = yDomain.zeroFraction
        if (zeroFraction != null) {
            val zeroY = plotBottom - (zeroFraction * plotHeight)
            drawLine(
                color = zeroLineColor,
                start = Offset(0f, zeroY),
                end = Offset(size.width, zeroY),
                strokeWidth = 1.25.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(
                    intervals = floatArrayOf(6.dp.toPx(), 4.dp.toPx()),
                ),
            )
            val zeroLayout = textMeasurer.measure(
                text = zeroLabel,
                style = labelStyle.copy(color = labelColor),
            )
            val zeroLabelY = (zeroY - zeroLayout.size.height - zeroLabelGapDp.toPx())
                .coerceIn(0f, (size.height - zeroLayout.size.height).coerceAtLeast(0f))
            drawText(
                textLayoutResult = zeroLayout,
                topLeft = Offset(x = horizontalContentPadding.toPx(), y = zeroLabelY),
            )
        }

        val coordinates = normalizedValues.mapIndexed { index, normalizedY ->
            val x = if (normalizedValues.size == 1) {
                plotLeft + (plotWidth / 2f)
            } else {
                plotLeft + (plotWidth * (index.toFloat() / (normalizedValues.size - 1)))
            }
            val y = plotBottom - (normalizedY * plotHeight)
            Offset(x = x, y = y)
        }

        val highlightedIndex = selectedIndex ?: coordinates.lastIndex
        val highlightedPoint = coordinates[highlightedIndex]

        if (coordinates.size > 1) {
            val linePath = buildMonotonePath(coordinates)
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
                    drawSeriesWithFill(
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
                    drawSeriesWithFill(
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
                drawSeriesWithFill(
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

        // Static point markers only for sparse datasets (<= 12 snapshots)
        if (coordinates.size <= MAX_STATIC_DOT_POINTS) {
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

        // Vertical crosshair while scrubbing
        if (selectedIndex != null) {
            drawLine(
                color = cursorColor,
                start = Offset(highlightedPoint.x, plotTop),
                end = Offset(highlightedPoint.x, plotBottom),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dashEffect,
            )
        }

        // Anchor marker on latest point (idle) or snapped point (scrubbing)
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

        // Pin High and Low value labels directly above peak and below trough
        val horizontalLabelInset = horizontalContentPadding.toPx()
        val labelGap = labelGapDp.toPx()
        val backdropPadX = labelBackdropPadX.toPx()
        val backdropPadY = labelBackdropPadY.toPx()
        if (highLabel != null) {
            val peakPoint = coordinates[yDomain.peakIndex]
            drawPinnedValueLabel(
                textMeasurer = textMeasurer,
                text = highLabel,
                style = labelStyle.copy(color = labelColor),
                backdropColor = pointBorderColor,
                anchorX = peakPoint.x,
                anchorY = peakPoint.y - labelGap,
                alignAbove = true,
                horizontalInset = horizontalLabelInset,
                backdropPadX = backdropPadX,
                backdropPadY = backdropPadY,
            )
        }
        if (lowLabel != null) {
            val troughPoint = coordinates[yDomain.troughIndex]
            drawPinnedValueLabel(
                textMeasurer = textMeasurer,
                text = lowLabel,
                style = labelStyle.copy(color = labelColor),
                backdropColor = pointBorderColor,
                anchorX = troughPoint.x,
                anchorY = troughPoint.y + labelGap,
                alignAbove = false,
                horizontalInset = horizontalLabelInset,
                backdropPadX = backdropPadX,
                backdropPadY = backdropPadY,
            )
        }
    }
}

private fun DrawScope.drawSeriesWithFill(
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

private fun DrawScope.drawPinnedValueLabel(
    textMeasurer: TextMeasurer,
    text: String,
    style: TextStyle,
    backdropColor: Color,
    anchorX: Float,
    anchorY: Float,
    alignAbove: Boolean,
    horizontalInset: Float,
    backdropPadX: Float,
    backdropPadY: Float,
) {
    val layoutResult = textMeasurer.measure(text = text, style = style)
    val textWidth = layoutResult.size.width.toFloat()
    val textHeight = layoutResult.size.height.toFloat()
    val maxX = (size.width - horizontalInset - textWidth).coerceAtLeast(horizontalInset)
    val x = (anchorX - (textWidth / 2f)).coerceIn(horizontalInset, maxX)
    val rawY = if (alignAbove) anchorY - textHeight else anchorY
    val y = rawY.coerceIn(0f, (size.height - textHeight).coerceAtLeast(0f))
    drawRoundRect(
        color = backdropColor.copy(alpha = 0.92f),
        topLeft = Offset(x = x - backdropPadX, y = y - backdropPadY),
        size = Size(width = textWidth + (2f * backdropPadX), height = textHeight + (2f * backdropPadY)),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
    )
    drawText(
        textLayoutResult = layoutResult,
        topLeft = Offset(x = x, y = y),
    )
}

@Immutable
private data class AxisTick(
    val index: Int,
    val label: String,
)

private fun prepareNetWorthSeries(
    rawPoints: List<NetWorthPoint>,
    range: NetWorthRange,
): List<NetWorthPoint> {
    if (rawPoints.size <= 1) return rawPoints

    val dailySnapshots = buildContinuousDailySnapshots(rawPoints)
    val latestDate = dailySnapshots.last().date
    val startDate = when (range) {
        NetWorthRange.ONE_WEEK -> latestDate.minusDays(6)
        NetWorthRange.ONE_MONTH -> latestDate.minusMonths(1)
        NetWorthRange.SIX_MONTHS -> latestDate.minusMonths(6)
        NetWorthRange.ONE_YEAR -> latestDate.minusYears(1)
        NetWorthRange.MAX -> dailySnapshots.first().date
    }

    // Clamp to actual available span so short histories still fill the full X-axis
    val ranged = dailySnapshots.filter { (date, _) -> !date.isBefore(startDate) }
        .ifEmpty { dailySnapshots }

    return when (range) {
        NetWorthRange.ONE_WEEK,
        NetWorthRange.ONE_MONTH,
            -> ranged

        NetWorthRange.SIX_MONTHS -> downsampleByStep(points = ranged, stepDays = 3)
        NetWorthRange.ONE_YEAR -> downsampleByStep(points = ranged, stepDays = 7)
        NetWorthRange.MAX -> downsampleForMaxRange(ranged)
    }
}

private fun buildContinuousDailySnapshots(rawPoints: List<NetWorthPoint>): List<NetWorthPoint> {
    val sortedByDate = LinkedHashMap<LocalDate, BigDecimal>(rawPoints.size)
    rawPoints
        .sortedBy(NetWorthPoint::date)
        .forEach { (date, amount) -> sortedByDate[date] = amount }

    val dates = sortedByDate.keys
    val firstDate = dates.first()
    val lastDate = dates.last()
    val totalDays = ChronoUnit.DAYS.between(firstDate, lastDate).toInt()
    if (totalDays <= 0) {
        return listOf(NetWorthPoint(date = lastDate, amount = sortedByDate.getValue(lastDate)))
    }

    var carriedBalance = sortedByDate.getValue(firstDate)
    return List(totalDays + 1) { offset ->
        val date = firstDate.plusDays(offset.toLong())
        carriedBalance = sortedByDate[date] ?: carriedBalance
        NetWorthPoint(date = date, amount = carriedBalance)
    }
}

private fun downsampleByStep(
    points: List<NetWorthPoint>,
    stepDays: Int,
): List<NetWorthPoint> {
    if (points.size <= MAX_STATIC_DOT_POINTS) return points
    val result = ArrayList<NetWorthPoint>((points.size / stepDays) + 2)
    var index = 0
    while (index < points.lastIndex) {
        result.add(points[index])
        index += stepDays
    }
    result.add(points.last())
    return result
}

private fun downsampleForMaxRange(points: List<NetWorthPoint>): List<NetWorthPoint> {
    if (points.size <= 90) return points

    // Group by calendar month and take each month's end-of-month closing snapshot
    val monthlySnapshots = LinkedHashMap<YearMonth, NetWorthPoint>()
    points.forEach { point ->
        monthlySnapshots[YearMonth.from(point.date)] = point
    }
    val eomPoints = monthlySnapshots.values.toList()
    if (eomPoints.size < 12) {
        return downsampleByStep(points = points, stepDays = 7)
    }
    val firstPoint = points.first()
    return if (eomPoints.first().date != firstPoint.date) {
        buildList(eomPoints.size + 1) {
            add(firstPoint)
            addAll(eomPoints)
        }
    } else {
        eomPoints
    }
}

private fun resolveAxisDateSkeleton(
    range: NetWorthRange,
    points: List<NetWorthPoint>,
): String {
    if (points.size < 2) return "MMMd"
    val firstDate = points.first().date
    val lastDate = points.last().date
    val spansMultipleYears = firstDate.year != lastDate.year

    return when (range) {
        NetWorthRange.ONE_WEEK -> "EEE"
        NetWorthRange.ONE_MONTH -> "MMMd"
        NetWorthRange.SIX_MONTHS -> if (spansMultipleYears) "yyMMM" else "MMM"
        NetWorthRange.ONE_YEAR -> if (spansMultipleYears) "yyMMM" else "MMM"
        NetWorthRange.MAX -> {
            val spanMonths = ChronoUnit.MONTHS.between(firstDate, lastDate)
            val distinctYears = (lastDate.year - firstDate.year) + 1
            when {
                (spanMonths >= 18L) && (distinctYears >= 3) -> "yyyy"
                spansMultipleYears -> "yyMMM"
                spanMonths >= 3L -> "MMM"
                else -> "MMMd"
            }
        }
    }
}

private fun buildAxisTicks(
    points: List<NetWorthPoint>,
    formatter: DateTimeFormatter,
    maxTicks: Int,
): List<AxisTick> {
    if (points.isEmpty() || (maxTicks <= 0)) return emptyList()
    if (points.size == 1) {
        return listOf(AxisTick(index = 0, label = points.first().date.format(formatter)))
    }

    val indices = selectAxisLabelIndices(pointCount = points.size, maxLabels = maxTicks)
    val ticks = ArrayList<AxisTick>(indices.size)
    val seenLabels = HashSet<String>(indices.size)
    indices.forEach { index ->
        val label = points[index].date.format(formatter)
        if (seenLabels.add(label)) {
            ticks.add(AxisTick(index = index, label = label))
        }
    }
    return ticks
}

private fun computeChartYDomain(points: List<NetWorthPoint>): ChartYDomain {
    if (points.isEmpty()) {
        return ChartYDomain(
            min = 0.0,
            max = 1.0,
            normalizedValues = emptyList(),
            peakIndex = 0,
            troughIndex = 0,
            isFlat = true,
            zeroFraction = null,
        )
    }

    val values = points.map { (_, amount) -> amount.toDouble() }
    var minVal = values.first()
    var maxVal = values.first()
    var peakIndex = 0
    var troughIndex = 0
    values.forEachIndexed { index, value ->
        if (value >= maxVal) {
            maxVal = value
            peakIndex = index
        }
        if (value <= minVal) {
            minVal = value
            troughIndex = index
        }
    }

    val rawRange = maxVal - minVal
    val isFlat = rawRange == 0.0
    val domainMin: Double
    val domainMax: Double
    if (isFlat) {
        val buffer = if (minVal == 0.0) 1.0 else abs(minVal) * FLAT_DOMAIN_BUFFER_RATIO
        domainMin = minVal - buffer
        domainMax = maxVal + buffer
    } else {
        val padding = rawRange * DOMAIN_PADDING_RATIO
        domainMin = minVal - padding
        domainMax = maxVal + padding
    }

    val domainSpan = (domainMax - domainMin).coerceAtLeast(1e-9)
    val normalized = values.map { value ->
        ((value - domainMin) / domainSpan).toFloat().coerceIn(0f, 1f)
    }
    val zeroFraction = if ((domainMin < 0.0) && (domainMax > 0.0)) {
        ((0.0 - domainMin) / domainSpan).toFloat().coerceIn(0f, 1f)
    } else {
        null
    }

    return ChartYDomain(
        min = domainMin,
        max = domainMax,
        normalizedValues = normalized,
        peakIndex = peakIndex,
        troughIndex = troughIndex,
        isFlat = isFlat,
        zeroFraction = zeroFraction,
    )
}

private fun resolveChartHeight(
    availableWidth: Dp,
    isLandscape: Boolean,
): Dp = if (isLandscape || (availableWidth >= 600.dp)) {
    WIDE_CHART_HEIGHT
} else {
    COMPACT_CHART_HEIGHT
}

private fun buildMonotonePath(points: List<Offset>): Path {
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

    // Fritsch–Carlson monotone cubic interpolation prevents overshoot beyond real balances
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

    for (i in 0 until n - 1) {
        val stepX = dx[i] / 3f
        val p0 = points[i]
        val p1 = points[i + 1]
        val cp1 = Offset(p0.x + stepX, p0.y + (tangents[i] * stepX))
        val cp2 = Offset(p1.x - stepX, p1.y - (tangents[i + 1] * stepX))
        path.cubicTo(cp1.x, cp1.y, cp2.x, cp2.y, p1.x, p1.y)
    }
    return path
}

private fun nearestSnapshotIndex(
    x: Float,
    width: Float,
    pointCount: Int,
): Int? {
    if (pointCount <= 0) return null
    if ((pointCount == 1) || (width <= 0f)) return 0
    val clampedFraction = (x / width).coerceIn(0f, 1f)
    return (clampedFraction * (pointCount - 1)).roundToInt().coerceIn(0, pointCount - 1)
}

private fun selectAxisLabelIndices(
    pointCount: Int,
    maxLabels: Int,
): List<Int> {
    if ((pointCount <= 0) || (maxLabels <= 0)) return emptyList()
    if (pointCount == 1) return listOf(0)
    if (pointCount <= maxLabels) return (0 until pointCount).toList()

    val count = maxLabels.coerceAtLeast(2)
    val lastIndex = pointCount - 1
    return (0 until count)
        .asSequence()
        .map { step -> ((step.toFloat() / (count - 1)) * lastIndex).roundToInt() }
        .distinct()
        .toList()
}

private fun calculateNetWorthChangePercent(
    start: BigDecimal,
    end: BigDecimal,
): Double? {
    if (start.compareTo(BigDecimal.ZERO) == 0) return null
    val delta = end.subtract(start)
    return delta
        .divide(start.abs(), 6, RoundingMode.HALF_UP)
        .toDouble()
}

private fun formatSignedCurrencyDelta(
    delta: BigDecimal,
    locale: Locale,
): String {
    val formattedAbs = formatCurrency(amount = delta.abs(), locale = locale)
    return when {
        delta > BigDecimal.ZERO -> "+$formattedAbs"
        delta < BigDecimal.ZERO -> "-$formattedAbs"
        else -> formattedAbs
    }
}

private fun formatSignedPercent(
    value: Double,
    locale: Locale,
): String {
    val formatter = NumberFormat.getPercentInstance(locale).apply {
        minimumFractionDigits = 1
        maximumFractionDigits = 1
    }
    val formatted = formatter.format(abs(value))
    return when {
        value > 0.0 -> "+$formatted"
        value < 0.0 -> "-$formatted"
        else -> formatted
    }
}

private val MIN_TICK_SPACING = 72.dp
private val COMPACT_CHART_HEIGHT = 212.dp
private val WIDE_CHART_HEIGHT = 268.dp

private const val MAX_STATIC_DOT_POINTS = 12
private const val MAX_SCRUB_HAPTIC_TICKS = 24
private const val SCRUB_HOLD_TIMEOUT_MS = 150L
private const val HORIZONTAL_DRAG_BIAS = 1.25f
private const val DOMAIN_PADDING_RATIO = 0.10
private const val FLAT_DOMAIN_BUFFER_RATIO = 0.05

internal val DEFAULT_PREVIEW_END_DATE: LocalDate = LocalDate.of(2026, 12, 21)

private const val SAMPLE_TOTAL_DAYS = 900
private const val SAMPLE_TOTAL_GROWTH = 640_000.0

fun sampleDailyNetWorthHistory(
    endDate: LocalDate = LocalDate.now(),
    latestBalance: BigDecimal = BigDecimal("1000000"),
): List<NetWorthPoint> {
    val rawOffsets = DoubleArray(SAMPLE_TOTAL_DAYS) { index ->
        val progress = index.toDouble() / (SAMPLE_TOTAL_DAYS - 1)
        val trend = progress * SAMPLE_TOTAL_GROWTH
        val seasonalWave = (sin(index * 0.035) * 44_000.0) + (cos(index * 0.014) * 30_000.0)
        val monthlyCycle = (((index % 30) - 15) * -1_400.0) + if ((index % 30) < 4) 24_000.0 else 0.0
        val weeklyDip = (sin(index * 0.85) * 7_500.0) + (cos(index * 1.9) * 3_500.0)
        trend + seasonalWave + monthlyCycle + weeklyDip
    }
    val finalRawOffset = rawOffsets.last()

    return List(SAMPLE_TOTAL_DAYS) { index ->
        val daysBeforeEnd = (SAMPLE_TOTAL_DAYS - 1 - index).toLong()
        val deltaFromLatest = if (index == (SAMPLE_TOTAL_DAYS - 1)) {
            0L
        } else {
            (((rawOffsets[index] - finalRawOffset) / 1_000.0).roundToLong()) * 1_000L
        }
        NetWorthPoint(
            date = endDate.minusDays(daysBeforeEnd),
            amount = latestBalance.add(BigDecimal.valueOf(deltaFromLatest)),
        )
    }
}

@Preview(name = "Net Worth - 1M Light", showBackground = true)
@Preview(
    name = "Net Worth - 1M Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun NetWorthChartSectionPreview() {
    ChremaTheme {
        Surface {
            NetWorthChartSection(
                points = sampleDailyNetWorthHistory(endDate = DEFAULT_PREVIEW_END_DATE),
                selectedRange = NetWorthRange.ONE_MONTH,
                onSelectRange = {},
                isBalanceVisible = true,
                locale = Locale.US,
            )
        }
    }
}

@Preview(name = "Net Worth - 1W", showBackground = true)
@Composable
private fun NetWorthChartSectionWeekPreview() {
    ChremaTheme {
        Surface {
            NetWorthChartSection(
                points = sampleDailyNetWorthHistory(endDate = DEFAULT_PREVIEW_END_DATE),
                selectedRange = NetWorthRange.ONE_WEEK,
                onSelectRange = {},
                isBalanceVisible = true,
                locale = Locale.US,
            )
        }
    }
}

@Preview(name = "Net Worth - 6M", showBackground = true)
@Composable
private fun NetWorthChartSectionSixMonthsPreview() {
    ChremaTheme {
        Surface {
            NetWorthChartSection(
                points = sampleDailyNetWorthHistory(endDate = DEFAULT_PREVIEW_END_DATE),
                selectedRange = NetWorthRange.SIX_MONTHS,
                onSelectRange = {},
                isBalanceVisible = true,
                locale = Locale.US,
            )
        }
    }
}

@Preview(name = "Net Worth - 1Y", showBackground = true)
@Composable
private fun NetWorthChartSectionYearPreview() {
    ChremaTheme {
        Surface {
            NetWorthChartSection(
                points = sampleDailyNetWorthHistory(endDate = DEFAULT_PREVIEW_END_DATE),
                selectedRange = NetWorthRange.ONE_YEAR,
                onSelectRange = {},
                isBalanceVisible = true,
                locale = Locale.US,
            )
        }
    }
}

@Preview(name = "Net Worth - Max", showBackground = true)
@Composable
private fun NetWorthChartSectionMaxPreview() {
    ChremaTheme {
        Surface {
            NetWorthChartSection(
                points = sampleDailyNetWorthHistory(endDate = DEFAULT_PREVIEW_END_DATE),
                selectedRange = NetWorthRange.MAX,
                onSelectRange = {},
                isBalanceVisible = true,
                locale = Locale.US,
            )
        }
    }
}

@Preview(name = "Net Worth - Negative Crossing Zero", showBackground = true)
@Composable
private fun NetWorthChartSectionNegativeZeroPreview() {
    val points = remember {
        listOf(
            BigDecimal("-120000"),
            BigDecimal("-95000"),
            BigDecimal("-105000"),
            BigDecimal("-45000"),
            BigDecimal("-15000"),
            BigDecimal("20000"),
            BigDecimal("65000"),
        ).mapIndexed { index, amount ->
            NetWorthPoint(
                date = DEFAULT_PREVIEW_END_DATE.minusDays((6 - index).toLong()),
                amount = amount,
            )
        }
    }
    ChremaTheme {
        Surface {
            NetWorthChartSection(
                points = points,
                selectedRange = NetWorthRange.ONE_WEEK,
                onSelectRange = {},
                isBalanceVisible = true,
                locale = Locale.US,
            )
        }
    }
}

@Preview(name = "Net Worth - Hidden Balance", showBackground = true)
@Composable
private fun NetWorthChartSectionHiddenPreview() {
    ChremaTheme {
        Surface {
            NetWorthChartSection(
                points = sampleDailyNetWorthHistory(endDate = DEFAULT_PREVIEW_END_DATE),
                selectedRange = NetWorthRange.ONE_MONTH,
                onSelectRange = {},
                isBalanceVisible = false,
                locale = Locale.US,
            )
        }
    }
}
