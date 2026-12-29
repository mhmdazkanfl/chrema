package com.example.chrema.ui

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarArrangement
import androidx.compose.material3.ShortNavigationBarDefaults
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import com.example.chrema.R
import com.example.chrema.navigation.AccountsNavKey
import com.example.chrema.navigation.HomeNavKey
import com.example.chrema.navigation.MENU_NAV_KEYS
import com.example.chrema.navigation.MenuDestination
import com.example.chrema.navigation.TopLevelDestination
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import com.example.chrema.ui.theme.ChremaTileShapes
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

internal val DEFAULT_COLLAPSED_NAV_BAR_HEIGHT = 64.dp

private val EXPANDED_TOP_CORNER_RADIUS = 28.dp
private val EXPANDED_SHADOW_ELEVATION = 6.dp
private val DRAG_HANDLE_WIDTH = 32.dp
private val DRAG_HANDLE_DRAGGING_WIDTH = 40.dp
private val DRAG_HANDLE_HEIGHT = 4.dp
private val DRAG_HANDLE_TOUCH_HEIGHT = 24.dp
private val FALLBACK_MENU_HEIGHT = 320.dp
private val FLING_VELOCITY_THRESHOLD = 350.dp
private val MENU_TILE_MIN_HEIGHT = 56.dp

private const val DRAG_HANDLE_IDLE_ALPHA = 0.4f
private const val DRAG_HANDLE_ACTIVE_ALPHA = 0.72f
private const val MENU_VISIBILITY_EPSILON = 0.001f
private const val SETTLE_PROGRESS_THRESHOLD = 0.5f
private const val OVERDRAG_RESISTANCE = 0.15f
private const val MAX_OVERDRAG_PROGRESS = 1.06f
private const val MAX_PROGRESS_VELOCITY = 12f

@Stable
internal class ChremaNavMenuState(initialExpanded: Boolean) {
    private val progressAnimatable = Animatable(if (initialExpanded) 1f else 0f)

    var isDragging by mutableStateOf(false)
        internal set

    internal var targetExpanded: Boolean = initialExpanded
        private set

    internal var measuredMenuHeightPx: Int = 0
    internal var measuredHandleHeightPx: Int = 0

    val progress: Float
        get() = progressAnimatable.value

    val isVisible: Boolean
        get() = isDragging || (progressAnimatable.value > MENU_VISIBILITY_EPSILON)

    suspend fun snapByDelta(
        deltaPx: Float,
        fallbackMenuHeightPx: Float,
    ) {
        val totalHeightPx = totalExpandableHeightPx(fallbackMenuHeightPx)
        val current = progressAnimatable.value
        val effectiveDelta = if ((current >= 1f) && (deltaPx < 0f)) {
            deltaPx * OVERDRAG_RESISTANCE
        } else {
            deltaPx
        }
        val next = (current - (effectiveDelta / totalHeightPx))
            .coerceIn(0f, MAX_OVERDRAG_PROGRESS)
        progressAnimatable.snapTo(next)
    }

    fun resolveTargetExpanded(
        velocityPxPerSec: Float,
        flingVelocityThresholdPx: Float,
    ): Boolean = when {
        velocityPxPerSec <= -flingVelocityThresholdPx -> true
        velocityPxPerSec >= flingVelocityThresholdPx -> false
        else -> progressAnimatable.value >= SETTLE_PROGRESS_THRESHOLD
    }

    suspend fun settle(
        targetExpanded: Boolean,
        velocityPxPerSec: Float,
        fallbackMenuHeightPx: Float,
        openSpec: AnimationSpec<Float>,
        closeSpec: AnimationSpec<Float>,
    ) {
        val totalHeightPx = totalExpandableHeightPx(fallbackMenuHeightPx)
        val progressVelocity = (-velocityPxPerSec / totalHeightPx)
            .coerceIn(-MAX_PROGRESS_VELOCITY, MAX_PROGRESS_VELOCITY)
        animateTo(
            expanded = targetExpanded,
            animationSpec = if (targetExpanded) openSpec else closeSpec,
            initialVelocity = progressVelocity,
        )
    }

    suspend fun animateTo(
        expanded: Boolean,
        animationSpec: AnimationSpec<Float>,
        initialVelocity: Float = 0f,
    ) {
        targetExpanded = expanded
        val targetValue = if (expanded) 1f else 0f
        if ((abs(progressAnimatable.value - targetValue) <= MENU_VISIBILITY_EPSILON) &&
            (initialVelocity == 0f)
        ) {
            progressAnimatable.snapTo(targetValue)
            return
        }
        progressAnimatable.animateTo(
            targetValue = targetValue,
            animationSpec = animationSpec,
            initialVelocity = initialVelocity,
        )
    }

    suspend fun snapTo(expanded: Boolean) {
        isDragging = false
        targetExpanded = expanded
        progressAnimatable.snapTo(if (expanded) 1f else 0f)
    }

    private fun totalExpandableHeightPx(fallbackMenuHeightPx: Float): Float {
        val menuHeight = if (measuredMenuHeightPx > 0) {
            measuredMenuHeightPx.toFloat()
        } else {
            fallbackMenuHeightPx
        }
        return (menuHeight + measuredHandleHeightPx).coerceAtLeast(1f)
    }
}

@Composable
internal fun rememberChremaNavMenuState(initialExpanded: Boolean): ChremaNavMenuState =
    remember { ChremaNavMenuState(initialExpanded = initialExpanded) }

@Composable
internal fun ChremaNavigationBar(
    selectedDestination: NavKey,
    isMenuExpanded: Boolean,
    onSelectTopLevelDestination: (TopLevelDestination) -> Unit,
    onSelectMenuDestination: (MenuDestination) -> Unit,
    onToggleMenu: () -> Unit,
    onSetMenuExpanded: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    menuState: ChremaNavMenuState = rememberChremaNavMenuState(initialExpanded = isMenuExpanded),
) {
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val openSpatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val closeSpatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val currentOnSetMenuExpanded by rememberUpdatedState(onSetMenuExpanded)

    val expandedShadowElevationPx = with(density) { EXPANDED_SHADOW_ELEVATION.toPx() }
    val fallbackMenuHeightPx = with(density) { FALLBACK_MENU_HEIGHT.toPx() }
    val flingVelocityThresholdPx = with(density) { FLING_VELOCITY_THRESHOLD.toPx() }

    LaunchedEffect(isMenuExpanded) {
        if (!menuState.isDragging && (menuState.targetExpanded != isMenuExpanded)) {
            menuState.animateTo(
                expanded = isMenuExpanded,
                animationSpec = if (isMenuExpanded) openSpatialSpec else closeSpatialSpec,
            )
        }
    }

    val isContentVisible by remember(menuState) {
        derivedStateOf { menuState.isVisible }
    }
    val showCloseIcon by remember(menuState, isMenuExpanded) {
        derivedStateOf {
            if (menuState.isDragging) {
                menuState.progress >= SETTLE_PROGRESS_THRESHOLD
            } else {
                isMenuExpanded
            }
        }
    }

    val currentSettleDrag by rememberUpdatedState<(Float) -> Unit> { velocityPxPerSec ->
        menuState.isDragging = false
        val targetExpanded = menuState.resolveTargetExpanded(
            velocityPxPerSec = velocityPxPerSec,
            flingVelocityThresholdPx = flingVelocityThresholdPx,
        )
        currentOnSetMenuExpanded(targetExpanded)
        coroutineScope.launch {
            menuState.settle(
                targetExpanded = targetExpanded,
                velocityPxPerSec = velocityPxPerSec,
                fallbackMenuHeightPx = fallbackMenuHeightPx,
                openSpec = openSpatialSpec,
                closeSpec = closeSpatialSpec,
            )
        }
    }

    val draggableState = rememberDraggableState { delta ->
        coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
            menuState.snapByDelta(
                deltaPx = delta,
                fallbackMenuHeightPx = fallbackMenuHeightPx,
            )
        }
    }

    val menuNestedScrollConnection = remember(menuState, fallbackMenuHeightPx) {
        var isNestedDragging = false
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if ((source != NestedScrollSource.UserInput) || (available.y >= 0f)) {
                    return Offset.Zero
                }
                if (menuState.progress < 1f) {
                    isNestedDragging = true
                    menuState.isDragging = true
                    coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                        menuState.snapByDelta(
                            deltaPx = available.y,
                            fallbackMenuHeightPx = fallbackMenuHeightPx,
                        )
                    }
                    return Offset(x = 0f, y = available.y)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if ((source != NestedScrollSource.UserInput) || (available.y <= 0f)) {
                    return Offset.Zero
                }
                isNestedDragging = true
                menuState.isDragging = true
                coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    menuState.snapByDelta(
                        deltaPx = available.y,
                        fallbackMenuHeightPx = fallbackMenuHeightPx,
                    )
                }
                return Offset(x = 0f, y = available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!isNestedDragging) return Velocity.Zero
                isNestedDragging = false
                currentSettleDrag(available.y)
                return available
            }
        }
    }

    val isMenuSelected = showCloseIcon || (selectedDestination in MENU_NAV_KEYS)
    val menuIconContentDescription = stringResource(
        if (showCloseIcon) R.string.nav_menu_close else R.string.nav_menu_open,
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val clamped = menuState.progress.coerceIn(0f, 1f)
                shape = if (clamped > 0f) {
                    ChremaTileShapes.topRounded(EXPANDED_TOP_CORNER_RADIUS * clamped)
                } else {
                    RectangleShape
                }
                clip = clamped > 0f
                shadowElevation = expandedShadowElevationPx * clamped
            },
        shape = RectangleShape,
        color = ShortNavigationBarDefaults.containerColor,
        contentColor = ShortNavigationBarDefaults.contentColor,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(ShortNavigationBarDefaults.windowInsets),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .draggable(
                        state = draggableState,
                        orientation = Orientation.Vertical,
                        onDragStarted = {
                            menuState.isDragging = true
                        },
                        onDragStopped = { velocity ->
                            currentSettleDrag(velocity)
                        },
                    ),
            ) {
                if (isContentVisible) {
                    RevealVertical(
                        progress = { menuState.progress },
                        allowOvershoot = false,
                        onFullHeightMeasured = { height ->
                            menuState.measuredHandleHeightPx = height
                        },
                    ) {
                        MenuDragHandle(
                            isDragging = menuState.isDragging,
                            onClick = { onSetMenuExpanded(false) },
                        )
                    }
                }

                ShortNavigationBar(
                    modifier = Modifier.heightIn(min = DEFAULT_COLLAPSED_NAV_BAR_HEIGHT),
                    containerColor = Color.Transparent,
                    contentColor = ShortNavigationBarDefaults.contentColor,
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    arrangement = ShortNavigationBarArrangement.EqualWeight,
                ) {
                    TopLevelDestination.entries.forEach { destination ->
                        val isSelected = !showCloseIcon && (selectedDestination == destination.navKey)
                        val label = stringResource(destination.labelRes)
                        val iconRes = if (isSelected) {
                            destination.selectedIconRes
                        } else {
                            destination.unselectedIconRes
                        }

                        ShortNavigationBarItem(
                            selected = isSelected,
                            onClick = { onSelectTopLevelDestination(destination) },
                            icon = {
                                Icon(
                                    painter = painterResource(iconRes),
                                    contentDescription = label,
                                )
                            },
                            label = { Text(text = label) },
                        )
                    }

                    val iconFadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                    val iconScaleSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

                    ShortNavigationBarItem(
                        selected = isMenuSelected,
                        onClick = onToggleMenu,
                        icon = {
                            AnimatedContent(
                                targetState = showCloseIcon,
                                transitionSpec = {
                                    (fadeIn(iconFadeSpec) +
                                        scaleIn(
                                            initialScale = 0.85f,
                                            animationSpec = iconScaleSpec,
                                        )) togetherWith
                                        (fadeOut(iconFadeSpec) +
                                            scaleOut(
                                                targetScale = 0.85f,
                                                animationSpec = iconScaleSpec,
                                            ))
                                },
                                label = "menuToggleIcon",
                            ) { expanded ->
                                Icon(
                                    painter = painterResource(
                                        if (expanded) R.drawable.ic_close else R.drawable.ic_menu,
                                    ),
                                    contentDescription = menuIconContentDescription,
                                )
                            }
                        },
                        label = { Text(text = stringResource(R.string.nav_menu)) },
                    )
                }
            }

            if (isContentVisible) {
                RevealVertical(
                    progress = { menuState.progress },
                    allowOvershoot = true,
                    onFullHeightMeasured = { height ->
                        menuState.measuredMenuHeightPx = height
                    },
                    modifier = Modifier.nestedScroll(menuNestedScrollConnection),
                ) {
                    ExpandedMenuContent(
                        selectedDestination = selectedDestination,
                        onSelectMenuDestination = onSelectMenuDestination,
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuDragHandle(
    isDragging: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val handleWidth by animateDpAsState(
        targetValue = if (isDragging) DRAG_HANDLE_DRAGGING_WIDTH else DRAG_HANDLE_WIDTH,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "menuDragHandleWidth",
    )
    val handleColor by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.onSurfaceVariant.copy(
            alpha = if (isDragging) DRAG_HANDLE_ACTIVE_ALPHA else DRAG_HANDLE_IDLE_ALPHA,
        ),
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "menuDragHandleColor",
    )
    val closeLabel = stringResource(R.string.nav_menu_close)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(DRAG_HANDLE_TOUCH_HEIGHT)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = closeLabel,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(handleWidth.coerceAtLeast(0.dp))
                .height(DRAG_HANDLE_HEIGHT)
                .clip(CircleShape)
                .background(handleColor),
        )
    }
}

@Composable
private fun RevealVertical(
    progress: () -> Float,
    allowOvershoot: Boolean,
    onFullHeightMeasured: (Int) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(
        content = content,
        modifier = modifier
            .clipToBounds()
            .graphicsLayer {
                alpha = progress().coerceIn(0f, 1f)
            },
    ) { measurables, constraints ->
        val measurable = measurables.firstOrNull()
            ?: return@Layout layout(0, 0) {}
        val placeable = measurable.measure(constraints)
        onFullHeightMeasured(placeable.height)
        val rawProgress = progress()
        val heightFraction = if (allowOvershoot) {
            rawProgress.coerceAtLeast(0f)
        } else {
            rawProgress.coerceIn(0f, 1f)
        }
        val revealedHeight = (placeable.height * heightFraction)
            .roundToInt()
            .coerceAtLeast(0)
        layout(placeable.width, revealedHeight) {
            placeable.placeRelative(0, 0)
        }
    }
}

@Composable
private fun ExpandedMenuContent(
    selectedDestination: NavKey,
    onSelectMenuDestination: (MenuDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val rows = remember { MenuDestination.entries.chunked(2) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
    ) {
        HorizontalDivider(
            modifier = Modifier.padding(spacing.screenHorizontalPadding),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.inlineGap),
        ) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
                ) {
                    rowItems.forEach { destination ->
                        val isSelected = selectedDestination == destination.navKey
                        MenuDestinationTile(
                            destination = destination,
                            selected = isSelected,
                            onClick = { onSelectMenuDestination(destination) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                    if (rowItems.size == 1) {
                        Box(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuDestinationTile(
    destination: MenuDestination,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val label = stringResource(destination.labelRes)
    val iconRes = if (selected) destination.selectedIconRes else destination.unselectedIconRes
    val shape = if (selected) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.large
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val iconTint = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.primary
    }

    Surface(
        modifier = modifier
            .clip(shape)
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = onClick,
            ),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MENU_TILE_MIN_HEIGHT)
                .padding(spacing.listItemContentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.listItemContentGap),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                style = if (selected) {
                    MaterialTheme.typography.labelLargeEmphasized
                } else {
                    MaterialTheme.typography.labelLarge
                },
                color = contentColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview(name = "Collapsed Light", showBackground = true)
@Preview(
    name = "Collapsed Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ChremaNavigationBarCollapsedPreview() {
    ChremaTheme {
        ChremaNavigationBar(
            selectedDestination = HomeNavKey,
            isMenuExpanded = false,
            onSelectTopLevelDestination = {},
            onSelectMenuDestination = {},
            onToggleMenu = {},
            onSetMenuExpanded = {},
        )
    }
}

@Preview(name = "Expanded Light", showBackground = true)
@Preview(
    name = "Expanded Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ChremaNavigationBarExpandedPreview() {
    ChremaTheme {
        ChremaNavigationBar(
            selectedDestination = AccountsNavKey,
            isMenuExpanded = true,
            onSelectTopLevelDestination = {},
            onSelectMenuDestination = {},
            onToggleMenu = {},
            onSetMenuExpanded = {},
        )
    }
}
