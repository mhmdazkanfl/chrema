package com.example.chrema.feature.budgets.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.chrema.R

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BudgetUsageRing(
    progress: Float,
    usagePercent: Int,
    palette: BudgetStatusPalette,
    isActiveCycle: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 88.dp,
) {
    val clampedProgress = progress.coerceIn(0f, 1f)
    val animatedProgress = animateFloatAsState(
        targetValue = clampedProgress,
        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "budgetUsageRingProgress",
    )
    val density = LocalDensity.current
    val ringStroke = remember(density) {
        Stroke(width = with(density) { 4.5.dp.toPx() }, cap = StrokeCap.Round)
    }
    val shouldAnimateWave = isActiveCycle && (clampedProgress > 0f) && (clampedProgress < 1f)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        CircularWavyProgressIndicator(
            progress = { animatedProgress.value },
            modifier = Modifier.fillMaxSize(),
            color = palette.indicator,
            trackColor = palette.track,
            stroke = ringStroke,
            trackStroke = ringStroke,
            gapSize = 5.dp,
            amplitude = { p -> if ((p <= 0.04f) || (p >= 0.98f)) 0f else 1f },
            wavelength = WavyProgressIndicatorDefaults.CircularWavelength,
            waveSpeed = if (shouldAnimateWave) 10.dp else 0.dp,
        )

        Text(
            text = stringResource(R.string.budgets_hero_used_percent, usagePercent),
            style = MaterialTheme.typography.titleMediumEmphasized.copy(
                fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BudgetPaceProgressBar(
    progress: Float,
    timeProgress: Float,
    showPaceMarker: Boolean,
    indicatorColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    thickness: Dp = 7.dp,
    animateWave: Boolean = false,
) {
    val clampedProgress = progress.coerceIn(0f, 1f)
    val animatedProgress = animateFloatAsState(
        targetValue = clampedProgress,
        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "budgetPaceProgress",
    )
    val density = LocalDensity.current
    val strokePx = with(density) { thickness.toPx() }
    val indicatorStroke = remember(strokePx) {
        Stroke(width = strokePx, cap = StrokeCap.Round)
    }
    val trackStroke = remember(strokePx) {
        Stroke(width = strokePx, cap = StrokeCap.Round)
    }
    val markerOutlineColor = MaterialTheme.colorScheme.surfaceContainerLow
    val markerFillColor = MaterialTheme.colorScheme.onSurface
    val shouldAnimateWave = animateWave && showPaceMarker && (clampedProgress > 0f) && (clampedProgress < 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness + 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        LinearWavyProgressIndicator(
            progress = { animatedProgress.value },
            modifier = Modifier
                .fillMaxWidth()
                .height(thickness + 6.dp),
            color = indicatorColor,
            trackColor = trackColor,
            stroke = indicatorStroke,
            trackStroke = trackStroke,
            gapSize = 4.dp,
            stopSize = 0.dp,
            amplitude = { p -> if ((p <= 0.04f) || (p >= 0.98f)) 0f else 0.72f },
            wavelength = 26.dp,
            waveSpeed = if (shouldAnimateWave) 14.dp else 0.dp,
        )

        if (showPaceMarker && (timeProgress in 0.04f..0.96f)) {
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(thickness + 10.dp)
                    .drawWithCache {
                        val x = size.width * timeProgress.coerceIn(0.04f, 0.96f)
                        val markerWidth = 3.dp.toPx()
                        val haloWidth = 6.dp.toPx()
                        val verticalInset = 1.dp.toPx()
                        val haloRadius = CornerRadius(haloWidth / 2f, haloWidth / 2f)
                        val markerRadius = CornerRadius(markerWidth / 2f, markerWidth / 2f)
                        val haloTopLeft = Offset(x = x - (haloWidth / 2f), y = 0f)
                        val haloSize = Size(width = haloWidth, height = size.height)
                        val markerTopLeft = Offset(x = x - (markerWidth / 2f), y = verticalInset)
                        val markerSize = Size(
                            width = markerWidth,
                            height = (size.height - (2f * verticalInset)).coerceAtLeast(2f),
                        )
                        onDrawBehind {
                            drawRoundRect(
                                color = markerOutlineColor,
                                topLeft = haloTopLeft,
                                size = haloSize,
                                cornerRadius = haloRadius,
                            )
                            drawRoundRect(
                                color = markerFillColor,
                                topLeft = markerTopLeft,
                                size = markerSize,
                                cornerRadius = markerRadius,
                            )
                        }
                    },
            )
        }
    }
}
