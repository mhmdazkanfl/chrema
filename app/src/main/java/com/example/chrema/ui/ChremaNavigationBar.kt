package com.example.chrema.ui

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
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

internal val DEFAULT_COLLAPSED_NAV_BAR_HEIGHT = 64.dp

private val EXPANDED_TOP_CORNER_RADIUS = 28.dp
private val EXPANDED_SHADOW_ELEVATION = 6.dp
private val DRAG_HANDLE_WIDTH = 32.dp
private val DRAG_HANDLE_HEIGHT = 4.dp
private val DRAG_EXPAND_THRESHOLD = 36.dp
private val DRAG_COLLAPSE_THRESHOLD = 40.dp
private val MENU_TILE_MIN_HEIGHT = 56.dp

@Composable
internal fun ChremaNavigationBar(
    selectedDestination: NavKey,
    isMenuExpanded: Boolean,
    onSelectTopLevelDestination: (TopLevelDestination) -> Unit,
    onSelectMenuDestination: (MenuDestination) -> Unit,
    onToggleMenu: () -> Unit,
    onSetMenuExpanded: (Boolean) -> Unit,
    onCollapsedBarHeightChanged: (Dp) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val density = LocalDensity.current
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Dp>()

    val topCornerRadius by animateDpAsState(
        targetValue = if (isMenuExpanded) EXPANDED_TOP_CORNER_RADIUS else 0.dp,
        animationSpec = effectsSpec,
        label = "navBarTopCornerRadius",
    )
    val shadowElevation by animateDpAsState(
        targetValue = if (isMenuExpanded) EXPANDED_SHADOW_ELEVATION else 0.dp,
        animationSpec = effectsSpec,
        label = "navBarShadowElevation",
    )
    val safeTopCornerRadius = topCornerRadius.coerceAtLeast(0.dp)
    val safeShadowElevation = shadowElevation.coerceAtLeast(0.dp)

    val expandThresholdPx = with(density) { DRAG_EXPAND_THRESHOLD.toPx() }
    val collapseThresholdPx = with(density) { DRAG_COLLAPSE_THRESHOLD.toPx() }
    var accumulatedDrag by remember { mutableFloatStateOf(0f) }

    val isMenuSelected = isMenuExpanded || (selectedDestination in MENU_NAV_KEYS)
    val menuIconContentDescription = stringResource(
        if (isMenuExpanded) R.string.nav_menu_close else R.string.nav_menu_open,
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(isMenuExpanded, expandThresholdPx, collapseThresholdPx) {
                detectVerticalDragGestures(
                    onDragStart = { accumulatedDrag = 0f },
                    onDragEnd = { accumulatedDrag = 0f },
                    onDragCancel = { accumulatedDrag = 0f },
                ) { change, dragAmount ->
                    accumulatedDrag += dragAmount
                    if (!isMenuExpanded && (accumulatedDrag <= -expandThresholdPx)) {
                        change.consume()
                        accumulatedDrag = 0f
                        onSetMenuExpanded(true)
                    } else if (isMenuExpanded && (accumulatedDrag >= collapseThresholdPx)) {
                        change.consume()
                        accumulatedDrag = 0f
                        onSetMenuExpanded(false)
                    }
                }
            },
        shape = RoundedCornerShape(
            topStart = safeTopCornerRadius,
            topEnd = safeTopCornerRadius,
        ),
        color = ShortNavigationBarDefaults.containerColor,
        contentColor = ShortNavigationBarDefaults.contentColor,
        shadowElevation = safeShadowElevation,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(ShortNavigationBarDefaults.windowInsets),
        ) {
            AnimatedVisibility(
                visible = isMenuExpanded,
                enter = expandVertically(
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    expandFrom = Alignment.Top,
                ) + fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
                exit = shrinkVertically(
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    shrinkTowards = Alignment.Top,
                ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = spacing.sm, bottom = spacing.xxs),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(DRAG_HANDLE_WIDTH)
                            .height(DRAG_HANDLE_HEIGHT)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
                    )
                }
            }

            ShortNavigationBar(
                modifier = Modifier.onSizeChanged { size ->
                    if (size.height > 0) {
                        onCollapsedBarHeightChanged(with(density) { size.height.toDp() })
                    }
                },
                containerColor = Color.Transparent,
                contentColor = ShortNavigationBarDefaults.contentColor,
                windowInsets = WindowInsets(0, 0, 0, 0),
                arrangement = ShortNavigationBarArrangement.EqualWeight,
            ) {
                TopLevelDestination.entries.forEach { destination ->
                    val isSelected = !isMenuExpanded && (selectedDestination == destination.navKey)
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
                            targetState = isMenuExpanded,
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

            AnimatedVisibility(
                visible = isMenuExpanded,
                enter = expandVertically(
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    expandFrom = Alignment.Top,
                ) + fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                exit = shrinkVertically(
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    shrinkTowards = Alignment.Top,
                ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
            ) {
                ExpandedMenuContent(
                    selectedDestination = selectedDestination,
                    onSelectMenuDestination = onSelectMenuDestination,
                )
            }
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
            onCollapsedBarHeightChanged = {},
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
            onCollapsedBarHeightChanged = {},
        )
    }
}
