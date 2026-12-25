package com.example.chrema.ui

import android.content.res.Configuration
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.InfiniteAnimationPolicy
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.lerp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import com.example.chrema.R
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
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
private const val HALO_BASE_ALPHA = 0.34f
private const val SECONDARY_SATELLITE_ALPHA = 0.72f
private const val ENTRANCE_INITIAL_SCALE = 0.84f

@Immutable
data class ChremaEmptyStateAction(
    val label: String,
    val onClick: () -> Unit,
    @param:DrawableRes val iconRes: Int? = null,
)

@Immutable
data class ChremaEmptyStateColors(
    val containerColor: Color,
    val badgeContainerColor: Color,
    val badgeHaloColor: Color,
    val badgeAccentColor: Color,
    val badgeSecondaryAccentColor: Color,
    val iconTint: Color,
    val titleColor: Color,
    val descriptionColor: Color,
)

enum class ChremaEmptyStateSize {
    Standard,
    Compact,
}

enum class ChremaEmptyStateActionStyle {
    Filled,
    Tonal,
}

object ChremaEmptyStateDefaults {

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    val PrimaryPolygons: List<RoundedPolygon> = listOf(
        MaterialShapes.Cookie9Sided,
        MaterialShapes.SoftBurst,
        MaterialShapes.Clover8Leaf,
        MaterialShapes.Flower,
    )

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    val SecondaryPolygons: List<RoundedPolygon> = listOf(
        MaterialShapes.Cookie6Sided,
        MaterialShapes.Clover4Leaf,
        MaterialShapes.Sunny,
        MaterialShapes.Puffy,
    )

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    val TertiaryPolygons: List<RoundedPolygon> = listOf(
        MaterialShapes.SoftBoom,
        MaterialShapes.Cookie7Sided,
        MaterialShapes.Sunny,
        MaterialShapes.PuffyDiamond,
    )

    @Composable
    fun colors(
        containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
        badgeContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
        badgeHaloColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = HALO_BASE_ALPHA),
        badgeAccentColor: Color = MaterialTheme.colorScheme.tertiaryContainer,
        badgeSecondaryAccentColor: Color = MaterialTheme.colorScheme.secondaryContainer.copy(
            alpha = SECONDARY_SATELLITE_ALPHA,
        ),
        iconTint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
        titleColor: Color = MaterialTheme.colorScheme.onSurface,
        descriptionColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    ): ChremaEmptyStateColors = ChremaEmptyStateColors(
        containerColor = containerColor,
        badgeContainerColor = badgeContainerColor,
        badgeHaloColor = badgeHaloColor,
        badgeAccentColor = badgeAccentColor,
        badgeSecondaryAccentColor = badgeSecondaryAccentColor,
        iconTint = iconTint,
        titleColor = titleColor,
        descriptionColor = descriptionColor,
    )

    @Composable
    fun secondaryColors(
        containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
        badgeContainerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
        badgeHaloColor: Color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = HALO_BASE_ALPHA),
        badgeAccentColor: Color = MaterialTheme.colorScheme.primaryContainer,
        badgeSecondaryAccentColor: Color = MaterialTheme.colorScheme.tertiaryContainer.copy(
            alpha = SECONDARY_SATELLITE_ALPHA,
        ),
        iconTint: Color = MaterialTheme.colorScheme.onSecondaryContainer,
        titleColor: Color = MaterialTheme.colorScheme.onSurface,
        descriptionColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    ): ChremaEmptyStateColors = ChremaEmptyStateColors(
        containerColor = containerColor,
        badgeContainerColor = badgeContainerColor,
        badgeHaloColor = badgeHaloColor,
        badgeAccentColor = badgeAccentColor,
        badgeSecondaryAccentColor = badgeSecondaryAccentColor,
        iconTint = iconTint,
        titleColor = titleColor,
        descriptionColor = descriptionColor,
    )

    @Composable
    fun tertiaryColors(
        containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
        badgeContainerColor: Color = MaterialTheme.colorScheme.tertiaryContainer,
        badgeHaloColor: Color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = HALO_BASE_ALPHA),
        badgeAccentColor: Color = MaterialTheme.colorScheme.secondaryContainer,
        badgeSecondaryAccentColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(
            alpha = SECONDARY_SATELLITE_ALPHA,
        ),
        iconTint: Color = MaterialTheme.colorScheme.onTertiaryContainer,
        titleColor: Color = MaterialTheme.colorScheme.onSurface,
        descriptionColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    ): ChremaEmptyStateColors = ChremaEmptyStateColors(
        containerColor = containerColor,
        badgeContainerColor = badgeContainerColor,
        badgeHaloColor = badgeHaloColor,
        badgeAccentColor = badgeAccentColor,
        badgeSecondaryAccentColor = badgeSecondaryAccentColor,
        iconTint = iconTint,
        titleColor = titleColor,
        descriptionColor = descriptionColor,
    )
}

@Composable
fun ChremaEmptyState(
    @DrawableRes iconRes: Int,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    primaryAction: ChremaEmptyStateAction? = null,
    secondaryAction: ChremaEmptyStateAction? = null,
    size: ChremaEmptyStateSize = ChremaEmptyStateSize.Standard,
    colors: ChremaEmptyStateColors = ChremaEmptyStateDefaults.colors(),
    badgePolygons: List<RoundedPolygon> = ChremaEmptyStateDefaults.PrimaryPolygons,
    primaryActionStyle: ChremaEmptyStateActionStyle = ChremaEmptyStateActionStyle.Filled,
) {
    val spacing = ChremaThemeDefaults.spacing
    val isStandard = size == ChremaEmptyStateSize.Standard
    val containerShape = if (isStandard) {
        MaterialTheme.shapes.extraLargeIncreased
    } else {
        MaterialTheme.shapes.extraLarge
    }
    val horizontalPadding = if (isStandard) {
        spacing.emptyStateHorizontal
    } else {
        spacing.emptyStateCompactHorizontal
    }
    val verticalPadding = if (isStandard) {
        spacing.emptyStateVertical
    } else {
        spacing.emptyStateCompactVertical
    }

    Surface(
        modifier = modifier,
        shape = containerShape,
        color = colors.containerColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ChremaEmptyStateAnimatedBadge(
                iconRes = iconRes,
                colors = colors,
                polygons = badgePolygons,
                stageSize = if (isStandard) 136.dp else 98.dp,
                badgeSize = if (isStandard) 92.dp else 68.dp,
                iconSize = if (isStandard) 38.dp else 28.dp,
                floatAmplitude = if (isStandard) 3.dp else 2.dp,
            )

            Spacer(modifier = Modifier.height(if (isStandard) spacing.xl else spacing.md))

            Text(
                text = title,
                style = if (isStandard) {
                    MaterialTheme.typography.headlineSmallEmphasized
                } else {
                    MaterialTheme.typography.titleLargeEmphasized
                },
                color = colors.titleColor,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(if (isStandard) spacing.sm else spacing.compactGap))

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.descriptionColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 300.dp),
            )

            if ((primaryAction != null) || (secondaryAction != null)) {
                Spacer(
                    modifier = Modifier.height(
                        if (isStandard) spacing.xl + spacing.sm else spacing.xl,
                    ),
                )

                ChremaEmptyStateActionGroup(
                    primaryAction = primaryAction,
                    secondaryAction = secondaryAction,
                    isStandard = isStandard,
                    primaryActionStyle = primaryActionStyle,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ChremaEmptyStateAnimatedBadge(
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

    LaunchedEffect(Unit) {
        if (!isInPreview) {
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
            }
        }
    }

    val morphSequence = remember(polygons) {
        buildMorphSequence(polygons)
    }
    val badgeScaleFactor = remember(polygons) {
        calculatePolygonScaleFactor(polygons)
    }
    val haloScaleFactor = remember {
        calculatePolygonScaleFactor(listOf(MaterialShapes.SoftBurst))
    }
    val haloBasePath = MaterialShapes.SoftBurst.toPath()
    val accentBasePath = MaterialShapes.Clover4Leaf.toPath()
    val secondaryAccentBasePath = MaterialShapes.Pill.toPath()
    val staticBadgeBasePath = polygons.first().toPath()

    val morphProgress = remember { Animatable(0f) }
    val stepRotation = remember { Animatable(0f) }
    var currentMorphIndex by remember(polygons) { mutableIntStateOf(0) }

    LaunchedEffect(morphSequence, isInPreview) {
        if (isInPreview || morphSequence.isEmpty()) return@LaunchedEffect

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

    val infiniteTransition = rememberInfiniteTransition(label = "emptyStateAmbient")
    val ambientRotation by infiniteTransition.animateFloat(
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
    val floatPhase by infiniteTransition.animateFloat(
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
                val effectivePhase = if (isInPreview) 0.5f else floatPhase
                val effectiveAmbient = if (isInPreview) 0f else ambientRotation
                val amplitudePx = floatAmplitude.toPx()

                // 1. Outer soft breathing & counter-rotating expressive halo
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

                // 2. Top-right expressive Clover4Leaf accent satellite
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

                // 3. Bottom-left expressive Pill accent satellite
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

                // 4. Center morphing MaterialShapes badge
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
                    val effectivePhase = if (isInPreview) 0.5f else floatPhase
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

@Composable
private fun ChremaEmptyStateActionGroup(
    primaryAction: ChremaEmptyStateAction?,
    secondaryAction: ChremaEmptyStateAction?,
    isStandard: Boolean,
    primaryActionStyle: ChremaEmptyStateActionStyle,
    modifier: Modifier = Modifier,
) {
    val buttonHeight = if (isStandard) {
        ButtonDefaults.MediumContainerHeight
    } else {
        ButtonDefaults.MinHeight
    }
    val primaryShapes = ButtonDefaults.shapesFor(buttonHeight)
    val iconSize = ButtonDefaults.iconSizeFor(buttonHeight)
    val iconSpacing = ButtonDefaults.iconSpacingFor(buttonHeight)
    val primaryTextStyle = if (isStandard) {
        MaterialTheme.typography.titleMediumEmphasized
    } else {
        MaterialTheme.typography.labelLargeEmphasized
    }

    val spacing = ChremaThemeDefaults.spacing
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(
            spacing.inlineGap,
            Alignment.CenterHorizontally,
        ),
        verticalArrangement = Arrangement.spacedBy(
            spacing.inlineGap,
            Alignment.CenterVertically,
        ),
    ) {
        if (primaryAction != null) {
            val contentPadding = ButtonDefaults.contentPaddingFor(
                buttonHeight = buttonHeight,
                hasStartIcon = primaryAction.iconRes != null,
            )
            when (primaryActionStyle) {
                ChremaEmptyStateActionStyle.Filled -> {
                    Button(
                        onClick = primaryAction.onClick,
                        shapes = primaryShapes,
                        contentPadding = contentPadding,
                        modifier = Modifier.heightIn(min = buttonHeight),
                    ) {
                        ActionButtonContent(
                            action = primaryAction,
                            iconSize = iconSize,
                            iconSpacing = iconSpacing,
                            textStyle = primaryTextStyle,
                        )
                    }
                }

                ChremaEmptyStateActionStyle.Tonal -> {
                    FilledTonalButton(
                        onClick = primaryAction.onClick,
                        shapes = primaryShapes,
                        contentPadding = contentPadding,
                        modifier = Modifier.heightIn(min = buttonHeight),
                    ) {
                        ActionButtonContent(
                            action = primaryAction,
                            iconSize = iconSize,
                            iconSpacing = iconSpacing,
                            textStyle = primaryTextStyle,
                        )
                    }
                }
            }
        }

        if (secondaryAction != null) {
            val secondaryHeight = ButtonDefaults.MinHeight
            val secondaryShapes = ButtonDefaults.shapesFor(secondaryHeight)
            val secondaryIconSize = ButtonDefaults.iconSizeFor(secondaryHeight)
            val secondaryIconSpacing = ButtonDefaults.iconSpacingFor(secondaryHeight)

            TextButton(
                onClick = secondaryAction.onClick,
                shapes = secondaryShapes,
                modifier = Modifier.heightIn(min = secondaryHeight),
            ) {
                ActionButtonContent(
                    action = secondaryAction,
                    iconSize = secondaryIconSize,
                    iconSpacing = secondaryIconSpacing,
                    textStyle = MaterialTheme.typography.labelLargeEmphasized,
                )
            }
        }
    }
}

@Composable
private fun ActionButtonContent(
    action: ChremaEmptyStateAction,
    iconSize: Dp,
    iconSpacing: Dp,
    textStyle: TextStyle,
) {
    if (action.iconRes != null) {
        Icon(
            painter = painterResource(action.iconRes),
            contentDescription = null,
            modifier = Modifier.size(iconSize),
        )
        Spacer(modifier = Modifier.width(iconSpacing))
    }
    Text(
        text = action.label,
        style = textStyle,
    )
}

private fun buildMorphSequence(polygons: List<RoundedPolygon>): List<Morph> {
    if (polygons.size < 2) return emptyList()
    return buildList(polygons.size) {
        for (index in polygons.indices) {
            val start = polygons[index].normalized()
            val end = polygons[(index + 1) % polygons.size].normalized()
            add(Morph(start, end))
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

@Preview(name = "Standard Primary - Light", showBackground = true)
@Preview(
    name = "Standard Primary - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ChremaEmptyStatePrimaryPreview() {
    ChremaTheme {
        Surface {
            ChremaEmptyState(
                iconRes = R.drawable.ic_transactions_outlined,
                title = "No transactions yet",
                description = "Log your expenses, income, and transfers to see where your money goes in real time.",
                primaryAction = ChremaEmptyStateAction(
                    label = "Add transaction",
                    onClick = {},
                    iconRes = R.drawable.ic_add,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(ChremaThemeDefaults.spacing.screenHorizontal),
            )
        }
    }
}

@Preview(name = "Standard Secondary - Light", showBackground = true)
@Preview(
    name = "Standard Secondary - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ChremaEmptyStateSecondaryPreview() {
    ChremaTheme {
        Surface {
            ChremaEmptyState(
                iconRes = R.drawable.ic_accounts_outlined,
                title = "No accounts yet",
                description = "Add your bank accounts, e-wallets, or cash to track your available balance in one place.",
                primaryAction = ChremaEmptyStateAction(
                    label = "Add account",
                    onClick = {},
                    iconRes = R.drawable.ic_add,
                ),
                colors = ChremaEmptyStateDefaults.secondaryColors(),
                badgePolygons = ChremaEmptyStateDefaults.SecondaryPolygons,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(ChremaThemeDefaults.spacing.screenHorizontal),
            )
        }
    }
}

@Preview(name = "Compact Filtered - Light", showBackground = true)
@Preview(
    name = "Compact Filtered - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ChremaEmptyStateCompactPreview() {
    ChremaTheme {
        Surface {
            ChremaEmptyState(
                iconRes = R.drawable.ic_search,
                title = "No matching transactions",
                description = "No transactions match your current period or filters.",
                primaryAction = ChremaEmptyStateAction(
                    label = "Reset filters",
                    onClick = {},
                ),
                secondaryAction = ChremaEmptyStateAction(
                    label = "View all time",
                    onClick = {},
                ),
                size = ChremaEmptyStateSize.Compact,
                colors = ChremaEmptyStateDefaults.tertiaryColors(),
                badgePolygons = ChremaEmptyStateDefaults.TertiaryPolygons,
                primaryActionStyle = ChremaEmptyStateActionStyle.Tonal,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(ChremaThemeDefaults.spacing.screenHorizontal),
            )
        }
    }
}
