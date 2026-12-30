package com.example.chrema.feature.liabilities.form

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.data.local.entity.LiabilityCategory
import com.example.chrema.data.local.entity.LiabilityType
import com.example.chrema.feature.liabilities.components.iconRes
import com.example.chrema.feature.liabilities.components.labelRes
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.time.LocalDate
import java.util.Locale

@Composable
internal fun LiabilityCategorySelectorSection(
    selectedCategory: LiabilityCategory,
    onCategorySelected: (LiabilityCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.formLabelGap),
    ) {
        Text(
            text = stringResource(R.string.liability_form_category_label),
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
        )

        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
            verticalArrangement = Arrangement.spacedBy(spacing.inlineGap),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            LiabilityCategory.entries.forEach { category ->
                key(category) {
                    val isSelected = selectedCategory == category
                    val label = stringResource(category.labelRes())
                    FilterChip(
                        selected = isSelected,
                        onClick = { onCategorySelected(category) },
                        shapes = FilterChipDefaults.shapes(),
                        colors = FilterChipDefaults.tonalFilterChipColors(),
                        leadingIcon = {
                            Icon(
                                painter = painterResource(
                                    if (isSelected) R.drawable.ic_check else category.iconRes(),
                                ),
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        },
                        label = {
                            Text(
                                text = label,
                                style = if (isSelected) {
                                    MaterialTheme.typography.labelLargeEmphasized
                                } else {
                                    MaterialTheme.typography.labelLarge
                                },
                                maxLines = 1,
                            )
                        },
                        modifier = Modifier.semantics { role = Role.RadioButton },
                    )
                }
            }
        }
    }
}

@Composable
internal fun LiabilityTypeSelectorSection(
    selectedType: LiabilityType,
    onTypeSelected: (LiabilityType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val options = LiabilityType.entries
    val labels = options.map { stringResource(it.labelRes()) }
    val leadingShapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
    val middleShapes = ButtonGroupDefaults.connectedMiddleButtonShapes()
    val trailingShapes = ButtonGroupDefaults.connectedTrailingButtonShapes()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.formLabelGap),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
            Text(
                text = stringResource(R.string.liability_form_type_label),
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.liability_form_type_supporting),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        ButtonGroup(
            overflowIndicator = { menuState ->
                ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
            },
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
        ) {
            options.forEachIndexed { index, type ->
                val isSelected = selectedType == type
                val label = labels[index]
                val shapes = when (index) {
                    0 -> leadingShapes
                    options.lastIndex -> trailingShapes
                    else -> middleShapes
                }
                customItem(
                    buttonGroupContent = {
                        val interactionSource = remember { MutableInteractionSource() }
                        FilledTonalToggleButton(
                            checked = isSelected,
                            onCheckedChange = { onTypeSelected(type) },
                            buttonSize = ToggleButtonSize.Small,
                            shapes = shapes,
                            contentPadding = PaddingValues(
                                horizontal = spacing.xs,
                                vertical = spacing.none,
                            ),
                            interactionSource = interactionSource,
                            modifier = Modifier
                                .weight(1f)
                                .animateWidth(
                                    interactionSource = interactionSource,
                                    compressionLimit = spacing.xs,
                                )
                                .semantics { role = Role.RadioButton },
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMediumEmphasized,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            text = { Text(text = label) },
                            onClick = {
                                onTypeSelected(type)
                                state.dismiss()
                            },
                        )
                    },
                )
            }
        }
    }
}

@Composable
internal fun LiabilityScheduleAndNetWorthSection(
    dueDayOfMonth: Int?,
    startedDate: LocalDate,
    targetPayoffDate: LocalDate?,
    includeInNetWorth: Boolean,
    locale: Locale,
    onOpenDueDaySheet: () -> Unit,
    onOpenStartDatePicker: () -> Unit,
    onOpenTargetDatePicker: () -> Unit,
    onIncludeInNetWorthChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val formattedStartDate = remember(startedDate, locale) {
        formatDateSkeleton(startedDate, "yMMMd", locale)
    }
    val formattedTargetDate = remember(targetPayoffDate, locale) {
        targetPayoffDate?.let { formatDateSkeleton(it, "yMMMd", locale) }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        SegmentedListItem(
            onClick = onOpenDueDaySheet,
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = 4),
            verticalAlignment = Alignment.CenterVertically,
            colors = ListItemDefaults.segmentedColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
            contentPadding = spacing.listItemContentPadding,
            leadingContent = {
                Icon(
                    painter = painterResource(R.drawable.ic_schedule),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            },
            trailingContent = {
                Text(
                    text = dueDayOfMonth?.let { day ->
                        stringResource(R.string.liability_form_due_day_value, day)
                    } ?: stringResource(R.string.liability_form_due_day_not_set),
                    style = MaterialTheme.typography.titleSmallEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (dueDayOfMonth != null) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            },
        ) {
            Text(
                text = stringResource(R.string.liability_form_due_day_label),
                style = MaterialTheme.typography.titleSmallEmphasized,
            )
        }

        SegmentedListItem(
            onClick = onOpenStartDatePicker,
            shapes = ListItemDefaults.segmentedShapes(index = 1, count = 4),
            verticalAlignment = Alignment.CenterVertically,
            colors = ListItemDefaults.segmentedColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
            contentPadding = spacing.listItemContentPadding,
            leadingContent = {
                Icon(
                    painter = painterResource(R.drawable.ic_calendar_today),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            },
            trailingContent = {
                Text(
                    text = formattedStartDate,
                    style = MaterialTheme.typography.titleSmallEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
            },
        ) {
            Text(
                text = stringResource(R.string.liability_form_start_date_label),
                style = MaterialTheme.typography.titleSmallEmphasized,
            )
        }

        SegmentedListItem(
            onClick = onOpenTargetDatePicker,
            shapes = ListItemDefaults.segmentedShapes(index = 2, count = 4),
            verticalAlignment = Alignment.CenterVertically,
            colors = ListItemDefaults.segmentedColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
            contentPadding = spacing.listItemContentPadding,
            leadingContent = {
                Icon(
                    painter = painterResource(R.drawable.ic_date_range),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            },
            trailingContent = {
                Text(
                    text = formattedTargetDate
                        ?: stringResource(R.string.liability_form_target_payoff_not_set),
                    style = MaterialTheme.typography.titleSmallEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (formattedTargetDate != null) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            },
        ) {
            Text(
                text = stringResource(R.string.liability_form_target_payoff_label),
                style = MaterialTheme.typography.titleSmallEmphasized,
            )
        }

        SegmentedListItem(
            onClick = { onIncludeInNetWorthChanged(!includeInNetWorth) },
            shapes = ListItemDefaults.segmentedShapes(index = 3, count = 4),
            verticalAlignment = Alignment.CenterVertically,
            colors = ListItemDefaults.segmentedColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
            contentPadding = spacing.listItemContentPadding,
            supportingContent = {
                Text(
                    text = stringResource(R.string.liability_form_net_worth_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            trailingContent = {
                Switch(
                    checked = includeInNetWorth,
                    onCheckedChange = onIncludeInNetWorthChanged,
                )
            },
        ) {
            Text(
                text = stringResource(R.string.liability_form_net_worth_title),
                style = MaterialTheme.typography.titleSmallEmphasized,
            )
        }
    }
}
