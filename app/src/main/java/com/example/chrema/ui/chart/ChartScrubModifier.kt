package com.example.chrema.ui.chart

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.withTimeoutOrNull

const val NO_SCRUB_INDEX = -1

private const val SCRUB_HOLD_TIMEOUT_MS = 150L
private const val HORIZONTAL_DRAG_BIAS = 1.25f
private const val MAX_SCRUB_HAPTIC_TICKS = 24

private enum class ScrubStartOutcome {
    SCRUBBING,
    CANCELLED,
}

fun nearestChartPointIndex(
    x: Float,
    plotWidth: Float,
    slotCount: Int,
    pointCount: Int,
): Int {
    if (pointCount <= 0) return NO_SCRUB_INDEX
    if ((pointCount == 1) || (slotCount <= 1) || (plotWidth <= 0f)) return 0
    val clampedFraction = (x / plotWidth).coerceIn(0f, 1f)
    return (clampedFraction * (slotCount - 1)).roundToInt().coerceIn(0, pointCount - 1)
}

/**
 * Adds hold-or-horizontal-drag chart scrubbing with throttled haptic ticks.
 * Calls [onSelectIndex] with [NO_SCRUB_INDEX] when the gesture ends.
 */
@Composable
fun Modifier.chartScrubPointerInput(
    pointCount: Int,
    slotCount: Int = pointCount,
    horizontalInsetPx: Float = 0f,
    onSelectIndex: (Int) -> Unit,
): Modifier {
    val hapticFeedback = LocalHapticFeedback.current
    val currentOnSelectIndex by rememberUpdatedState(onSelectIndex)
    val hapticStep = (pointCount / MAX_SCRUB_HAPTIC_TICKS).coerceAtLeast(1)

    return pointerInput(pointCount, slotCount, horizontalInsetPx, hapticStep) {
        if (pointCount <= 0) return@pointerInput
        val touchSlop = viewConfiguration.touchSlop

        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val pointerId = down.id
            val startPosition = down.position
            var currentPosition = startPosition
            var outcome: ScrubStartOutcome? = null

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

            var lastScrubbedIndex = NO_SCRUB_INDEX
            var lastHapticIndex = NO_SCRUB_INDEX

            fun updateSelection(x: Float, forceHaptic: Boolean = false) {
                val plotWidth = (size.width - (2f * horizontalInsetPx)).coerceAtLeast(0f)
                val index = nearestChartPointIndex(
                    x = x - horizontalInsetPx,
                    plotWidth = plotWidth,
                    slotCount = slotCount,
                    pointCount = pointCount,
                )
                if ((index >= 0) && (index != lastScrubbedIndex)) {
                    lastScrubbedIndex = index
                    if (
                        forceHaptic ||
                        (lastHapticIndex < 0) ||
                        (abs(index - lastHapticIndex) >= hapticStep)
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
                currentOnSelectIndex(NO_SCRUB_INDEX)
            }
        }
    }
}
