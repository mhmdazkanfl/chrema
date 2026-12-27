package com.example.chrema.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorPosition
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.ui.theme.ChremaThemeDefaults

@Immutable
data class ChremaSortOption<T>(
    val value: T,
    @param:StringRes val labelRes: Int,
    @param:StringRes val descriptionRes: Int,
    @param:DrawableRes val iconRes: Int,
)

@Composable
fun <T> ChremaSortSplitButton(
    selectedValue: T,
    defaultValue: T,
    options: List<ChremaSortOption<T>>,
    isAscending: Boolean,
    isDirectionReversed: Boolean,
    fieldContentDescription: String,
    orderContentDescription: String,
    onSelectValue: (T) -> Unit,
    onToggleDirection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val hapticFeedback = LocalHapticFeedback.current
    var menuExpanded by remember { mutableStateOf(false) }

    val isFieldHighlighted = (selectedValue != defaultValue) || menuExpanded
    val selectedOption = remember(options, selectedValue) {
        options.firstOrNull { it.value == selectedValue } ?: options.first()
    }

    val fieldContainerColor by animateColorAsState(
        targetValue = if (isFieldHighlighted) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "sortFieldContainerColor",
    )
    val fieldContentColor by animateColorAsState(
        targetValue = if (isFieldHighlighted) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "sortFieldContentColor",
    )
    val orderContainerColor by animateColorAsState(
        targetValue = if (isDirectionReversed) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "sortOrderContainerColor",
    )
    val orderContentColor by animateColorAsState(
        targetValue = if (isDirectionReversed) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "sortOrderContentColor",
    )

    val chevronRotation = animateFloatAsState(
        targetValue = if (menuExpanded) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "sortFieldChevronRotation",
    )
    val arrowRotation = animateFloatAsState(
        targetValue = if (isAscending) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "sortOrderArrowRotation",
    )

    val motionScheme = MaterialTheme.motionScheme

    Box(modifier = modifier) {
        SplitButtonLayout(
            leadingButton = {
                SplitButtonDefaults.TonalLeadingButton(
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        menuExpanded = !menuExpanded
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = fieldContainerColor,
                        contentColor = fieldContentColor,
                    ),
                    shapes = SplitButtonDefaults.leadingButtonShapesFor(
                        SplitButtonDefaults.SmallContainerHeight,
                    ),
                    contentPadding = PaddingValues(
                        start = spacing.compactButtonHorizontal,
                        end = spacing.sm,
                    ),
                    modifier = Modifier.semantics {
                        contentDescription = fieldContentDescription
                    },
                ) {
                    AnimatedContent(
                        targetState = selectedOption,
                        transitionSpec = {
                            val spatial = motionScheme.fastSpatialSpec<IntOffset>()
                            val effects = motionScheme.fastEffectsSpec<Float>()
                            (slideInVertically(animationSpec = spatial) { height -> height / 2 } +
                                fadeIn(animationSpec = effects))
                                .togetherWith(
                                    slideOutVertically(animationSpec = spatial) { height -> -height / 2 } +
                                        fadeOut(animationSpec = effects),
                                )
                                .using(SizeTransform(clip = true))
                        },
                        label = "sortFieldLabel",
                    ) { option ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.compactGap),
                        ) {
                            Icon(
                                painter = painterResource(option.iconRes),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(option.labelRes),
                                style = if (option.value != defaultValue) {
                                    MaterialTheme.typography.labelLargeEmphasized
                                } else {
                                    MaterialTheme.typography.labelLarge
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(spacing.xs))

                    Icon(
                        painter = painterResource(R.drawable.ic_keyboard_arrow_down),
                        contentDescription = null,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { rotationZ = chevronRotation.value },
                    )
                }
            },
            trailingButton = {
                SplitButtonDefaults.TonalTrailingButton(
                    checked = isDirectionReversed,
                    onCheckedChange = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleDirection()
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = orderContainerColor,
                        contentColor = orderContentColor,
                    ),
                    shapes = SplitButtonDefaults.trailingButtonShapesFor(
                        SplitButtonDefaults.SmallContainerHeight,
                    ),
                    modifier = Modifier.semantics {
                        contentDescription = orderContentDescription
                    },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_downward),
                        contentDescription = null,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { rotationZ = arrowRotation.value },
                    )
                }
            },
        )

        DropdownMenuPopup(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            popupPositionProvider = MenuDefaults.rememberDropdownMenuPopupPositionProvider(
                dropdownMenuAnchorPosition = MenuAnchorPosition.Below,
                offset = DpOffset(x = spacing.none, y = spacing.xs),
            ),
            modifier = Modifier.padding(
                start = spacing.dropdownMenuShadowHorizontal,
                top = spacing.dropdownMenuShadowTop,
                end = spacing.dropdownMenuShadowHorizontal,
                bottom = spacing.dropdownMenuShadowBottom,
            ),
        ) {
            DropdownMenuGroup(
                shapes = MenuDefaults.groupShape(index = 0, count = 1),
                modifier = Modifier.widthIn(min = 228.dp),
            ) {
                options.forEachIndexed { index, option ->
                    val isSelected = option.value == selectedValue
                    SelectableDropdownMenuItem(
                        selected = isSelected,
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            menuExpanded = false
                            onSelectValue(option.value)
                        },
                        text = {
                            Text(
                                text = stringResource(option.labelRes),
                                style = if (isSelected) {
                                    MaterialTheme.typography.titleSmallEmphasized
                                } else {
                                    MaterialTheme.typography.titleSmall
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        supportingText = {
                            Text(
                                text = stringResource(option.descriptionRes),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        shapes = MenuDefaults.itemShape(index = index, count = options.size),
                        colors = MenuDefaults.selectableItemColors(),
                        leadingIcon = {
                            Icon(
                                painter = painterResource(option.iconRes),
                                contentDescription = null,
                                modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                            )
                        },
                        selectedLeadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                            )
                        },
                    )
                }
            }
        }
    }
}
