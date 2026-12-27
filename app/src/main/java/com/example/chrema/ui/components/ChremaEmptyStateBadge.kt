package com.example.chrema.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationEndReason
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.InfiniteAnimationPolicy
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.lerp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import com.example.chrema.ui.ChremaEmptyStateColors
import kotlin.math.max
import kotlin.math.min
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val MORPH_HOLD_DURATION = 2_400.milliseconds
private const val MORPH_STEP_ROTATION_DEGREES = 30f
private const val AMBIENT_ROTATION_DURATION_MILLIS = 36_000
private const val FLOAT_CYCLE_DURATION_MILLIS = 2_800
private const val ENTRANCE_INITIAL_SCALE = 0.84f

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ChremaEmptyStateAnimatedBadge(
    @DrawableRes iconRes: Int,
    colors: ChremaEmptyStateColors,
    polygons: List<RoundedPolygon>,
    stageSize: Dp,
    badgeSize: Dp,
    iconSize: Dp,
    floatAmplitude: Dp,
    modifier: Modifier = Modifier,
) {
    require(polygons.isNotEmpty()) { "badgePolygons must contain at least one RoundedPolygon." }

    val isInPreview = LocalInspectionMode.current
    val entranceSpatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val entranceEffectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    val entranceScale = remember { Animatable(if (isInPreview) 1f else ENTRANCE_INITIAL_SCALE) }
    val entranceAlpha = remember { Animatable(if (isInPreview) 1f else 0f) }

    val morphSequence = remember(polygons) { buildMorphSequence(polygons) }
    val badgeScaleFactor = remember(polygons) { calculatePolygonScaleFactor(polygons) }
    val haloScaleFactor = remember { calculatePolygonScaleFactor(listOf(MaterialShapes.SoftBurst)) }
    val haloBasePath = MaterialShapes.SoftBurst.toPath()
    val accentBasePath = MaterialShapes.Clover4Leaf.toPath()
    val secondaryAccentBasePath = MaterialShapes.Pill.toPath()
    val staticBadgeBasePath = polygons.first().toPath()

    val morphProgress = remember { Animatable(0f) }
    val stepRotation = remember { Animatable(0f) }
    var currentMorphIndex by remember(polygons) { mutableIntStateOf(0) }

    LaunchedEffect(morphSequence, isInPreview) {
        if (isInPreview) return@LaunchedEffect

        coroutineScope {
            launch {
                entranceScale.animateTo(
                    targetValue = 1f,
                    animationSpec = entranceSpatialSpec,
                )
            }
            launch {
                entranceAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = entranceEffectsSpec,
                )
            }
            if (morphSequence.isNotEmpty()) {
                launch {
                    val morphLoop: suspend () -> Unit = {
                        val morphSpring = spring(
                            dampingRatio = 0.72f,
                            stiffness = 135f,
                            visibilityThreshold = 0.01f,
                        )
                        while (true) {
                            delay(MORPH_HOLD_DURATION)
                            val targetRotation = stepRotation.value + MORPH_STEP_ROTATION_DEGREES
                            var finished = false
                            coroutineScope {
                                launch {
                                    val result = morphProgress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = morphSpring,
                                    )
                                    finished = result.endReason == AnimationEndReason.Finished
                                }
                                launch {
                                    stepRotation.animateTo(
                                        targetValue = targetRotation,
                                        animationSpec = morphSpring,
                                    )
                                }
                            }
                            if (finished) {
                                currentMorphIndex = (currentMorphIndex + 1) % morphSequence.size
                                morphProgress.snapTo(0f)
                            }
                        }
                    }

                    when (val policy = coroutineContext[InfiniteAnimationPolicy]) {
                        null -> morphLoop()
                        else -> policy.onInfiniteOperation(morphLoop)
                    }
                }
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "emptyStateAmbient")
    val ambientRotation = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = AMBIENT_ROTATION_DURATION_MILLIS,
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ambientRotation",
    )
    val floatPhase = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = FLOAT_CYCLE_DURATION_MILLIS,
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "floatPhase",
    )

    val workPath = remember { Path() }
    val workMatrix = remember { Matrix() }

    Box(
        modifier = modifier
            .size(stageSize)
            .graphicsLayer {
                val scale = entranceScale.value
                scaleX = scale
                scaleY = scale
                alpha = entranceAlpha.value
            }
            .drawBehind {
                val effectivePhase = if (isInPreview) 0.5f else floatPhase.value
                val effectiveAmbient = if (isInPreview) 0f else ambientRotation.value
                val amplitudePx = floatAmplitude.toPx()

                val haloScale = lerp(0.95f, 1.03f, effectivePhase)
                val haloDiameter = size.minDimension * 0.88f * haloScaleFactor
                scale(scale = haloScale, pivot = size.center) {
                    rotate(degrees = -effectiveAmbient, pivot = size.center) {
                        workPath.rewind()
                        workPath.addPath(haloBasePath)
                        drawPath(
                            path = scaleAndCenterPathAt(
                                path = workPath,
                                targetSize = haloDiameter,
                                targetCenter = size.center,
                                scaleMatrix = workMatrix,
                            ),
                            color = colors.badgeHaloColor,
                            style = Fill,
                        )
                    }
                }

                val accentDiameter = size.minDimension * 0.145f
                val accentBob = lerp(amplitudePx * 0.7f, -amplitudePx * 0.7f, effectivePhase)
                val accentPulse = lerp(0.92f, 1.08f, effectivePhase)
                val accentCenter = Offset(
                    x = size.center.x + (size.minDimension * 0.34f),
                    y = (size.center.y - (size.minDimension * 0.28f)) + accentBob,
                )
                scale(scale = accentPulse, pivot = accentCenter) {
                    rotate(degrees = effectiveAmbient * 1.4f, pivot = accentCenter) {
                        workPath.rewind()
                        workPath.addPath(accentBasePath)
                        drawPath(
                            path = scaleAndCenterPathAt(
                                path = workPath,
                                targetSize = accentDiameter,
                                targetCenter = accentCenter,
                                scaleMatrix = workMatrix,
                            ),
                            color = colors.badgeAccentColor,
                            style = Fill,
                        )
                    }
                }

                val secondaryDiameter = size.minDimension * 0.105f
                val secondaryBob = lerp(-amplitudePx * 0.55f, amplitudePx * 0.55f, effectivePhase)
                val secondaryCenter = Offset(
                    x = size.center.x - (size.minDimension * 0.32f),
                    y = (size.center.y + (size.minDimension * 0.27f)) + secondaryBob,
                )
                rotate(degrees = -28f - (effectiveAmbient * 0.5f), pivot = secondaryCenter) {
                    workPath.rewind()
                    workPath.addPath(secondaryAccentBasePath)
                    drawPath(
                        path = scaleAndCenterPathAt(
                            path = workPath,
                            targetSize = secondaryDiameter,
                            targetCenter = secondaryCenter,
                            scaleMatrix = workMatrix,
                        ),
                        color = colors.badgeSecondaryAccentColor,
                        style = Fill,
                    )
                }

                val badgeDiameter = badgeSize.toPx() * badgeScaleFactor
                val badgeRotation = if (isInPreview) {
                    0f
                } else {
                    stepRotation.value + (effectiveAmbient * 0.35f)
                }
                rotate(degrees = badgeRotation, pivot = size.center) {
                    val rawPath = if (morphSequence.isNotEmpty()) {
                        morphSequence[currentMorphIndex].toPath(
                            progress = morphProgress.value.coerceIn(0f, 1f),
                            path = workPath,
                            startAngle = 0,
                        )
                    } else {
                        workPath.rewind()
                        workPath.addPath(staticBadgeBasePath)
                        workPath
                    }
                    drawPath(
                        path = scaleAndCenterPathAt(
                            path = rawPath,
                            targetSize = badgeDiameter,
                            targetCenter = size.center,
                            scaleMatrix = workMatrix,
                        ),
                        color = colors.badgeContainerColor,
                        style = Fill,
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = colors.iconTint,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    val effectivePhase = if (isInPreview) 0.5f else floatPhase.value
                    val amplitudePx = floatAmplitude.toPx()
                    translationY = lerp(-amplitudePx, amplitudePx, effectivePhase)
                    rotationZ = lerp(-2.5f, 2.5f, effectivePhase)
                    val iconScale = lerp(0.98f, 1.03f, effectivePhase)
                    scaleX = iconScale
                    scaleY = iconScale
                },
        )
    }
}

private fun buildMorphSequence(polygons: List<RoundedPolygon>): List<Morph> {
    if (polygons.size < 2) return emptyList()
    return buildList(polygons.size) {
        for (index in polygons.indices) {
            add(Morph(polygons[index].normalized(), polygons[(index + 1) % polygons.size].normalized()))
        }
    }
}

private fun calculatePolygonScaleFactor(polygons: List<RoundedPolygon>): Float {
    var scaleFactor = 1f
    val bounds = FloatArray(size = 4)
    val maxBounds = FloatArray(size = 4)
    polygons.fastForEach { polygon ->
        val normalized = polygon.normalized()
        normalized.calculateBounds(bounds)
        normalized.calculateMaxBounds(maxBounds)
        val maxWidth = maxBounds[2] - maxBounds[0]
        val maxHeight = maxBounds[3] - maxBounds[1]
        if ((maxWidth > 0f) && (maxHeight > 0f)) {
            val scaleX = (bounds[2] - bounds[0]) / maxWidth
            val scaleY = (bounds[3] - bounds[1]) / maxHeight
            scaleFactor = min(scaleFactor, max(scaleX, scaleY))
        }
    }
    return scaleFactor
}

private fun scaleAndCenterPathAt(
    path: Path,
    targetSize: Float,
    targetCenter: Offset,
    scaleMatrix: Matrix,
): Path {
    scaleMatrix.reset()
    scaleMatrix.scale(x = targetSize, y = targetSize)
    path.transform(scaleMatrix)
    path.translate(targetCenter - path.getBounds().center)
    return path
}
