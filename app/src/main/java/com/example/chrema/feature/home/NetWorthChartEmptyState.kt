package com.example.chrema.feature.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.ui.chart.drawCachedSeriesWithFill
import com.example.chrema.ui.chart.populateMonotoneCubicPath
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.util.Locale

private val EMPTY_CHART_COMPACT_HEIGHT = 208.dp
private val EMPTY_CHART_WIDE_HEIGHT = 240.dp
private val EMPTY_PLOT_HORIZONTAL_INSET = 14.dp
private val EMPTY_PLOT_VERTICAL_INSET = 16.dp
private val EMPTY_CARD_MAX_WIDTH = 296.dp
private const val BEACON_PULSE_DURATION_MS = 2200

private val GHOST_NORMALIZED_VALUES = floatArrayOf(
    0.16f,
    0.28f,
    0.22f,
    0.42f,
    0.36f,
    0.54f,
    0.48f,
    0.72f,
    0.65f,
    0.84f,
)

@Composable
internal fun NetWorthChartEmptyState(
    locale: Locale,
    onAddAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val formattedZero = remember(locale) {
        formatCurrency(amount = BigDecimal.ZERO, locale = locale)
    }

    val density = LocalDensity.current
    val containerSize = LocalWindowInfo.current.containerSize
    val containerWidthDp = with(density) { containerSize.width.toDp() }
    val isLandscape = containerSize.width > containerSize.height
    val stageHeight = if (isLandscape || (containerWidthDp >= 600.dp)) {
        EMPTY_CHART_WIDE_HEIGHT
    } else {
        EMPTY_CHART_COMPACT_HEIGHT
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = spacing.sm),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            Text(
                text = stringResource(R.string.home_net_worth_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = formattedZero,
                style = MaterialTheme.typography.displayMediumEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 22.sp,
                    maxFontSize = 44.sp,
                    stepSize = 1.sp,
                ),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.compactGap),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_trending_up),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.home_net_worth_empty_status),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.height(spacing.md))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = stageHeight),
            contentAlignment = Alignment.Center,
        ) {
            NetWorthGhostChartCanvas(
                lineColor = MaterialTheme.colorScheme.primary,
                gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                pointBorderColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .matchParentSize()
                    .clearAndSetSemantics {},
            )

            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.88f),
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f),
                ),
                modifier = Modifier
                    .padding(horizontal = spacing.screenHorizontal, vertical = spacing.lg)
                    .widthIn(max = EMPTY_CARD_MAX_WIDTH),
            ) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = spacing.xl,
                        vertical = spacing.lg,
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.home_net_worth_empty),
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(spacing.xs))

                    Text(
                        text = stringResource(R.string.home_net_worth_empty_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(spacing.md))

                    Button(
                        onClick = onAddAccount,
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(
                            horizontal = spacing.xl,
                            vertical = spacing.sm,
                        ),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(spacing.sm))
                        Text(
                            text = stringResource(R.string.accounts_add_button),
                            style = MaterialTheme.typography.labelLargeEmphasized,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(spacing.lg))

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    }
}

@Composable
private fun NetWorthGhostChartCanvas(
    lineColor: Color,
    gridColor: Color,
    pointBorderColor: Color,
    modifier: Modifier = Modifier,
) {
    val isInspectionMode = LocalInspectionMode.current
    val motionScheme = MaterialTheme.motionScheme
    val revealSpec = remember(motionScheme) { motionScheme.slowEffectsSpec<Float>() }
    val revealProgress = remember(isInspectionMode) {
        Animatable(initialValue = if (isInspectionMode) 1f else 0f)
    }

    LaunchedEffect(isInspectionMode) {
        if (!isInspectionMode) {
            revealProgress.animateTo(
                targetValue = 1f,
                animationSpec = revealSpec,
            )
        }
    }

    val beaconPulseState = if (isInspectionMode) {
        null
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "netWorthEmptyBeacon")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = BEACON_PULSE_DURATION_MS,
                    easing = FastOutSlowInEasing,
                ),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "netWorthEmptyBeaconPulse",
        )
    }

    val linePath = remember { Path() }
    val fillPath = remember { Path() }

    Spacer(
        modifier = modifier.drawWithCache {
            val plotLeft = EMPTY_PLOT_HORIZONTAL_INSET.toPx()
            val plotRight = (size.width - plotLeft).coerceAtLeast(plotLeft)
            val plotTop = EMPTY_PLOT_VERTICAL_INSET.toPx()
            val plotBottom = (size.height - plotTop).coerceAtLeast(plotTop)
            val plotWidth = plotRight - plotLeft
            val plotHeight = plotBottom - plotTop

            val gridDash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
            val curveDash = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))
            val gridStrokePx = 1.dp.toPx()
            val lineStroke = Stroke(
                width = 2.5.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = curveDash,
            )

            val pointCount = GHOST_NORMALIZED_VALUES.size
            val xs = FloatArray(pointCount) { index ->
                plotLeft + (plotWidth * (index.toFloat() / (pointCount - 1)))
            }
            val ys = FloatArray(pointCount) { index ->
                plotBottom - (GHOST_NORMALIZED_VALUES[index] * plotHeight)
            }

            populateMonotoneCubicPath(
                xs = xs,
                ys = ys,
                pointCount = pointCount,
                targetPath = linePath,
            )
            fillPath.rewind()
            fillPath.addPath(linePath)
            fillPath.lineTo(xs[xs.lastIndex], plotBottom)
            fillPath.lineTo(xs[0], plotBottom)
            fillPath.close()

            val fillBrush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.14f), Color.Transparent),
                startY = plotTop,
                endY = plotBottom,
            )
            val ghostStrokeColor = lineColor.copy(alpha = 0.45f)
            val endpointCenter = Offset(x = xs[xs.lastIndex], y = ys[ys.lastIndex])
            val minHaloRadius = 8.dp.toPx()
            val maxHaloRadius = 14.dp.toPx()
            val borderRadius = 6.dp.toPx()
            val dotRadius = 3.75.dp.toPx()
            val midY = plotTop + (plotHeight / 2f)

            onDrawBehind {
                drawLine(
                    color = gridColor,
                    start = Offset(0f, plotTop),
                    end = Offset(size.width, plotTop),
                    strokeWidth = gridStrokePx,
                    pathEffect = gridDash,
                )
                drawLine(
                    color = gridColor,
                    start = Offset(0f, midY),
                    end = Offset(size.width, midY),
                    strokeWidth = gridStrokePx,
                    pathEffect = gridDash,
                )
                drawLine(
                    color = gridColor,
                    start = Offset(0f, plotBottom),
                    end = Offset(size.width, plotBottom),
                    strokeWidth = gridStrokePx,
                    pathEffect = gridDash,
                )

                val progress = revealProgress.value.coerceIn(0f, 1f)
                if (progress > 0.001f) {
                    clipRect(right = size.width * progress) {
                        drawCachedSeriesWithFill(
                            linePath = linePath,
                            fillPath = fillPath,
                            fillBrush = fillBrush,
                            lineColor = ghostStrokeColor,
                            stroke = lineStroke,
                        )
                    }
                }

                if (progress >= 0.85f) {
                    val dotAlpha = ((progress - 0.85f) / 0.15f).coerceIn(0f, 1f)
                    val pulse = beaconPulseState?.value ?: 0.45f
                    val haloRadius = lerp(minHaloRadius, maxHaloRadius, pulse)
                    val haloAlpha = lerp(0.24f, 0.06f, pulse) * dotAlpha

                    drawCircle(
                        color = lineColor.copy(alpha = haloAlpha),
                        radius = haloRadius,
                        center = endpointCenter,
                    )
                    drawCircle(
                        color = pointBorderColor.copy(alpha = dotAlpha),
                        radius = borderRadius,
                        center = endpointCenter,
                    )
                    drawCircle(
                        color = lineColor.copy(alpha = 0.72f * dotAlpha),
                        radius = dotRadius,
                        center = endpointCenter,
                    )
                }
            }
        },
    )
}
