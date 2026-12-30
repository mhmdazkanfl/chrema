package com.example.chrema.feature.budgets.form

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.ui.theme.ChremaThemeDefaults
import com.example.chrema.ui.theme.ChremaTileShapes
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

internal const val MAX_MONTH_DAYS = 31
private const val DAY_GRID_COLUMNS = 7
private const val MONTH_GRID_COLUMNS = 4

@Composable
internal fun ResetSchedulePreviewBanner(
    badgeSize: Dp,
    badgeContent: @Composable () -> Unit,
    titleKey: Any,
    title: String,
    nextResetDate: LocalDate,
    today: LocalDate,
    locale: Locale,
    hintVisible: Boolean,
    hintText: String,
) {
    val spacing = ChremaThemeDefaults.spacing
    val motionScheme = MaterialTheme.motionScheme
    val daysUntilReset = remember(nextResetDate, today) {
        ChronoUnit.DAYS.between(today, nextResetDate).coerceAtLeast(0L)
    }
    val formattedNextReset = remember(nextResetDate, locale) {
        formatDateSkeleton(nextResetDate, "yMMMd", locale)
    }
    val countdownLabel = when (daysUntilReset) {
        0L -> stringResource(R.string.budget_form_reset_today)
        1L -> stringResource(R.string.budget_form_reset_tomorrow)
        else -> pluralStringResource(
            R.plurals.budget_form_reset_in_days,
            daysUntilReset.toInt(),
            daysUntilReset.toInt(),
        )
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                Surface(
                    shape = ChremaTileShapes.BadgeLarge,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(badgeSize),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        badgeContent()
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                ) {
                    AnimatedContent(
                        targetState = titleKey to title,
                        transitionSpec = {
                            fadeIn(motionScheme.fastEffectsSpec())
                                .togetherWith(fadeOut(motionScheme.fastEffectsSpec()))
                        },
                        label = "resetBannerTitle",
                    ) { (_, label) ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleSmallEmphasized.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Text(
                        text = stringResource(R.string.budget_form_reset_next, formattedNextReset),
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Text(
                        text = countdownLabel,
                        style = MaterialTheme.typography.labelSmallEmphasized.copy(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        modifier = Modifier.padding(spacing.badgeContentPadding),
                    )
                }
            }

            AnimatedVisibility(
                visible = hintVisible,
                enter = expandVertically(
                    animationSpec = motionScheme.defaultSpatialSpec(),
                    expandFrom = Alignment.Top,
                ) + fadeIn(motionScheme.fastEffectsSpec()),
                exit = shrinkVertically(
                    animationSpec = motionScheme.defaultEffectsSpec(),
                    shrinkTowards = Alignment.Top,
                ) + fadeOut(motionScheme.fastEffectsSpec()),
            ) {
                Row(
                    modifier = Modifier.padding(top = spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_schedule),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = hintText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
internal fun ResetPresetButtonGroup(
    labels: List<String>,
    selectedIndex: Int?,
    onSelectIndex: (Int) -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val leadingShapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
    val middleShapes = ButtonGroupDefaults.connectedMiddleButtonShapes()
    val trailingShapes = ButtonGroupDefaults.connectedTrailingButtonShapes()

    ButtonGroup(
        overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState = menuState) },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
    ) {
        labels.forEachIndexed { index, label ->
            val isSelected = selectedIndex == index
            val shapes = when (index) {
                0 -> leadingShapes
                labels.lastIndex -> trailingShapes
                else -> middleShapes
            }
            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    FilledTonalToggleButton(
                        checked = isSelected,
                        onCheckedChange = { onSelectIndex(index) },
                        buttonSize = ToggleButtonSize.Small,
                        shapes = shapes,
                        contentPadding = PaddingValues(horizontal = spacing.xs, vertical = spacing.none),
                        interactionSource = interactionSource,
                        modifier = Modifier
                            .weight(1f)
                            .animateWidth(interactionSource = interactionSource, compressionLimit = spacing.xs)
                            .semantics { role = Role.RadioButton },
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMediumEmphasized.copy(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                menuContent = { state ->
                    DropdownMenuItem(
                        text = { Text(text = label) },
                        onClick = {
                            onSelectIndex(index)
                            state.dismiss()
                        },
                    )
                },
            )
        }
    }
}

@Composable
internal fun ResetMonthGrid(
    selectedMonth: Int,
    currentMonth: Int,
    locale: Locale,
    onMonthClick: (Int) -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val months = remember(locale) {
        Month.entries.map { month ->
            Triple(
                month.value,
                month.getDisplayName(TextStyle.SHORT_STANDALONE, locale),
                month.getDisplayName(TextStyle.FULL_STANDALONE, locale),
            )
        }
    }
    val rowCount = (months.size + MONTH_GRID_COLUMNS - 1) / MONTH_GRID_COLUMNS

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.md)
                .selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            for (row in 0 until rowCount) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    for (col in 0 until MONTH_GRID_COLUMNS) {
                        val idx = (row * MONTH_GRID_COLUMNS) + col
                        if (idx < months.size) {
                            val (monthValue, shortName, fullName) = months[idx]
                            val isCurrent = currentMonth == monthValue
                            val description = if (isCurrent) {
                                stringResource(R.string.budget_form_reset_month_cell_today_description, fullName)
                            } else {
                                fullName
                            }
                            key(monthValue) {
                                ResetGridCell(
                                    label = shortName,
                                    contentDescription = description,
                                    isSelected = selectedMonth == monthValue,
                                    isHighlighted = isCurrent,
                                    useTabularNumerals = false,
                                    onClick = { onMonthClick(monthValue) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ResetDayCalendarGrid(
    selectedDay: Int,
    maxDays: Int,
    highlightedTodayDay: Int?,
    onDayClick: (Int) -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val rowCount = (MAX_MONTH_DAYS + DAY_GRID_COLUMNS - 1) / DAY_GRID_COLUMNS

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.md)
                .selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            for (row in 0 until rowCount) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    for (col in 0 until DAY_GRID_COLUMNS) {
                        val day = (row * DAY_GRID_COLUMNS) + col + 1
                        if (day <= maxDays) {
                            val isToday = highlightedTodayDay == day
                            val description = if (isToday) {
                                stringResource(R.string.budget_form_reset_day_cell_today_description, day)
                            } else {
                                stringResource(R.string.budget_form_reset_day_cell_description, day)
                            }
                            key(day) {
                                ResetGridCell(
                                    label = day.toString(),
                                    contentDescription = description,
                                    isSelected = selectedDay == day,
                                    isHighlighted = isToday,
                                    useTabularNumerals = true,
                                    onClick = { onDayClick(day) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f),
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResetGridCell(
    label: String,
    contentDescription: String,
    isSelected: Boolean,
    isHighlighted: Boolean,
    useTabularNumerals: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motionScheme = MaterialTheme.motionScheme
    val cellShape = if (isSelected) ChremaTileShapes.BadgeLarge else CircleShape
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "resetGridCellBg",
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            isSelected -> MaterialTheme.colorScheme.onPrimary
            isHighlighted -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "resetGridCellText",
    )
    val borderColor by animateColorAsState(
        targetValue = if (!isSelected && isHighlighted) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        } else {
            Color.Transparent
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "resetGridCellBorder",
    )
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.04f else 1f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "resetGridCellScale",
    )
    val baseStyle = if (isSelected || isHighlighted) {
        MaterialTheme.typography.titleSmallEmphasized
    } else {
        MaterialTheme.typography.bodyMedium
    }

    Surface(
        shape = cellShape,
        color = containerColor,
        contentColor = contentColor,
        border = if (!isSelected && isHighlighted) BorderStroke(1.25.dp, borderColor) else null,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(cellShape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics {
                selected = isSelected
                this.contentDescription = contentDescription
            },
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = if (useTabularNumerals) baseStyle.copy(fontFeatureSettings = "tnum") else baseStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun ResetSheetActionButtons(
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val cancelLabel = stringResource(R.string.action_cancel)
    val applyLabel = stringResource(R.string.action_apply)

    ButtonGroup(
        overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState = menuState) },
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        modifier = modifier.fillMaxWidth(),
    ) {
        customItem(
            buttonGroupContent = {
                val interactionSource = remember { MutableInteractionSource() }
                TextButton(
                    onClick = onCancel,
                    shapes = ButtonDefaults.shapes(),
                    interactionSource = interactionSource,
                    modifier = Modifier
                        .weight(1f)
                        .animateWidth(interactionSource = interactionSource),
                ) {
                    Text(text = cancelLabel)
                }
            },
            menuContent = { state ->
                DropdownMenuItem(
                    text = { Text(text = cancelLabel) },
                    onClick = {
                        onCancel()
                        state.dismiss()
                    },
                )
            },
        )
        customItem(
            buttonGroupContent = {
                val interactionSource = remember { MutableInteractionSource() }
                Button(
                    onClick = onConfirm,
                    shapes = ButtonDefaults.shapes(),
                    interactionSource = interactionSource,
                    modifier = Modifier
                        .weight(2f)
                        .animateWidth(interactionSource = interactionSource),
                ) {
                    Text(text = applyLabel)
                }
            },
            menuContent = { state ->
                DropdownMenuItem(
                    text = { Text(text = applyLabel) },
                    onClick = {
                        onConfirm()
                        state.dismiss()
                    },
                )
            },
        )
    }
}
