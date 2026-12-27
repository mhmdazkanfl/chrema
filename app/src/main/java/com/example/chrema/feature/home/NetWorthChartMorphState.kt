package com.example.chrema.feature.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

internal const val NET_WORTH_MORPH_SAMPLE_COUNT = 64
private const val MORPH_OVERSHOOT_MIN = -0.08f
private const val MORPH_OVERSHOOT_MAX = 1.08f

@Stable
internal class NetWorthChartMorphState {
    private val fromSamples = FloatArray(NET_WORTH_MORPH_SAMPLE_COUNT)
    private val toSamples = FloatArray(NET_WORTH_MORPH_SAMPLE_COUNT)
    private var fromZeroFraction: Float? = null
    private var toZeroFraction: Float? = null
    private var isInitialized = false
    private var lastDomain: ChartYDomain? = null
    private var hasPendingTransition = false
    private val morphAnimatable = Animatable(1f)
    private val effectsAnimatable = Animatable(1f)

    val isMorphing: Boolean
        get() = hasPendingTransition ||
            morphAnimatable.isRunning ||
            effectsAnimatable.isRunning ||
            (morphAnimatable.value != 1f) ||
            (effectsAnimatable.value != 1f)

    val morphProgress: Float
        get() = if (hasPendingTransition) 0f else morphAnimatable.value

    val effectsAlpha: Float
        get() = if (hasPendingTransition) 0f else effectsAnimatable.value.coerceIn(0f, 1f)

    fun syncWithDomain(yDomain: ChartYDomain) {
        if (!isInitialized) {
            resampleMonotoneCurve(yDomain.normalizedValues, fromSamples)
            fromSamples.copyInto(toSamples)
            fromZeroFraction = yDomain.zeroFraction
            toZeroFraction = yDomain.zeroFraction
            isInitialized = true
            lastDomain = yDomain
            hasPendingTransition = false
            return
        }
        if (yDomain == lastDomain) return

        val currentProgress = if (hasPendingTransition) 0f else morphAnimatable.value
        for (i in fromSamples.indices) {
            val start = fromSamples[i]
            val end = toSamples[i]
            fromSamples[i] = (start + ((end - start) * currentProgress))
                .coerceIn(MORPH_OVERSHOOT_MIN, MORPH_OVERSHOOT_MAX)
        }
        fromZeroFraction = resolveZeroFraction(currentProgress)

        resampleMonotoneCurve(yDomain.normalizedValues, toSamples)
        toZeroFraction = yDomain.zeroFraction
        lastDomain = yDomain
        hasPendingTransition = !fromSamples.contentEquals(toSamples) ||
            (fromZeroFraction != toZeroFraction)
    }

    suspend fun animatePendingTransition(
        spatialSpec: AnimationSpec<Float>,
        effectsSpec: AnimationSpec<Float>,
    ) {
        if (!hasPendingTransition) return
        morphAnimatable.snapTo(0f)
        effectsAnimatable.snapTo(0f)
        hasPendingTransition = false
        coroutineScope {
            launch { morphAnimatable.animateTo(targetValue = 1f, animationSpec = spatialSpec) }
            launch { effectsAnimatable.animateTo(targetValue = 1f, animationSpec = effectsSpec) }
        }
    }

    fun populateMorphedYs(
        plotBottom: Float,
        plotHeight: Float,
        progress: Float,
        outYs: FloatArray,
    ) {
        for (i in outYs.indices) {
            val start = fromSamples[i]
            val end = toSamples[i]
            val normalized = (start + ((end - start) * progress))
                .coerceIn(MORPH_OVERSHOOT_MIN, MORPH_OVERSHOOT_MAX)
            outYs[i] = plotBottom - (normalized * plotHeight)
        }
    }

    fun sampleNormalizedAtFraction(
        fraction: Float,
        progress: Float,
    ): Float {
        val lastIndex = fromSamples.lastIndex
        val pos = fraction.coerceIn(0f, 1f) * lastIndex
        val left = pos.toInt().coerceIn(0, lastIndex)
        val right = (left + 1).coerceAtMost(lastIndex)
        val localT = pos - left
        val startVal = fromSamples[left] + ((fromSamples[right] - fromSamples[left]) * localT)
        val endVal = toSamples[left] + ((toSamples[right] - toSamples[left]) * localT)
        return (startVal + ((endVal - startVal) * progress))
            .coerceIn(MORPH_OVERSHOOT_MIN, MORPH_OVERSHOOT_MAX)
    }

    fun resolveZeroFraction(progress: Float): Float? {
        val start = fromZeroFraction
        val end = toZeroFraction
        return when {
            (start != null) && (end != null) ->
                (start + ((end - start) * progress))
                    .coerceIn(MORPH_OVERSHOOT_MIN, MORPH_OVERSHOOT_MAX)
            end != null -> end
            start != null -> start
            else -> null
        }
    }

    fun resolveZeroAlpha(effectsAlpha: Float): Float {
        val hasStart = fromZeroFraction != null
        val hasEnd = toZeroFraction != null
        return when {
            hasStart && hasEnd -> 1f
            hasEnd -> effectsAlpha
            hasStart -> 1f - effectsAlpha
            else -> 0f
        }
    }
}

@Composable
internal fun rememberNetWorthChartMorphState(
    yDomain: ChartYDomain,
): NetWorthChartMorphState {
    val morphState = remember { NetWorthChartMorphState() }
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    morphState.syncWithDomain(yDomain)

    LaunchedEffect(yDomain) {
        morphState.animatePendingTransition(
            spatialSpec = spatialSpec,
            effectsSpec = effectsSpec,
        )
    }
    return morphState
}

/**
 * Evaluates the uniform-x Fritsch-Carlson monotone cubic spline matching
 * `populateMonotoneCubicPath` onto [out] so range morphs start and settle with zero visual pop.
 */
private fun resampleMonotoneCurve(
    normalizedValues: FloatArray,
    out: FloatArray,
) {
    val count = normalizedValues.size
    if (count == 0) {
        out.fill(0.5f)
        return
    }
    if (count == 1) {
        out.fill(normalizedValues[0])
        return
    }
    val outLast = out.lastIndex.coerceAtLeast(1)
    if (count == 2) {
        val v0 = normalizedValues[0]
        val delta = normalizedValues[1] - v0
        for (k in out.indices) {
            out[k] = v0 + (delta * (k.toFloat() / outLast))
        }
        return
    }

    val segments = count - 1
    val slopes = FloatArray(segments) { i -> normalizedValues[i + 1] - normalizedValues[i] }
    val tangents = FloatArray(count)
    tangents[0] = slopes[0]
    tangents[count - 1] = slopes[segments - 1]

    for (i in 1 until segments) {
        val prev = slopes[i - 1]
        val next = slopes[i]
        tangents[i] = if ((prev * next) <= 0f) {
            0f
        } else {
            (2f * prev * next) / (prev + next)
        }
    }

    for (k in out.indices) {
        val pos = (k.toFloat() / outLast) * segments
        val seg = pos.toInt().coerceIn(0, segments - 1)
        val s = (pos - seg).coerceIn(0f, 1f)
        val s2 = s * s
        val s3 = s2 * s
        val h00 = ((2f * s3) - (3f * s2)) + 1f
        val h10 = (s3 - (2f * s2)) + s
        val h01 = (-2f * s3) + (3f * s2)
        val h11 = s3 - s2
        out[k] = (h00 * normalizedValues[seg]) +
            (h10 * tangents[seg]) +
            (h01 * normalizedValues[seg + 1]) +
            (h11 * tangents[seg + 1])
    }
}
