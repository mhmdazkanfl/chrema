package com.example.chrema.feature.budgets.form

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.ui.components.ChremaChipSelectorSection
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun SuggestedAmountsRow(
    recentSpendEstimate: BigDecimal?,
    suggestedAmounts: List<BigDecimal>,
    locale: Locale,
    onApplySuggestedAmount: (BigDecimal) -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val recentText = remember(recentSpendEstimate, locale) {
        recentSpendEstimate?.let { formatCurrency(it, locale) }
    }
    val formattedAmounts = remember(suggestedAmounts, locale) {
        suggestedAmounts.map { amount -> formatCurrency(amount, locale) }
    }
    val tnumMenuStyle = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum")

    Text(
        text = recentText?.let { stringResource(R.string.budget_form_suggested_recent, it) }
            ?: stringResource(R.string.budget_form_suggested_amounts),
        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )

    ButtonGroup(
        overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState = menuState) },
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        modifier = Modifier.fillMaxWidth(),
    ) {
        suggestedAmounts.forEachIndexed { index, suggested ->
            val formatted = formattedAmounts[index]
            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    FilledTonalButton(
                        onClick = { onApplySuggestedAmount(suggested) },
                        shapes = ButtonDefaults.shapesFor(ButtonDefaults.ExtraSmallContainerHeight),
                        contentPadding = PaddingValues(horizontal = spacing.md, vertical = spacing.xs),
                        interactionSource = interactionSource,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = ButtonDefaults.ExtraSmallContainerHeight)
                            .animateWidth(interactionSource = interactionSource, compressionLimit = spacing.sm),
                    ) {
                        Text(
                            text = formatted,
                            style = MaterialTheme.typography.labelMediumEmphasized.copy(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                menuContent = { state ->
                    DropdownMenuItem(
                        text = { Text(text = formatted, style = tnumMenuStyle) },
                        onClick = {
                            onApplySuggestedAmount(suggested)
                            state.dismiss()
                        },
                    )
                },
            )
        }
    }
}

@Composable
internal fun BudgetScopeSection(
    isAllExpenses: Boolean,
    availableCategories: List<TransactionCategory>,
    selectedCategoryIds: Set<Long>,
    scopeError: BudgetScopeError?,
    onScopeModeSelected: (Boolean) -> Unit,
    onToggleCategory: (TransactionCategory) -> Unit,
    onOpenCreateCategoryDialog: () -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Text(
            text = stringResource(R.string.budget_form_scope_label),
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Column(verticalArrangement = Arrangement.spacedBy(spacing.segmentedItemGap)) {
            ScopeOptionRow(
                title = stringResource(R.string.budget_form_scope_categories),
                subtitle = stringResource(R.string.budget_form_scope_categories_subtitle),
                selected = !isAllExpenses,
                index = 0,
                onClick = { onScopeModeSelected(false) },
            )
            ScopeOptionRow(
                title = stringResource(R.string.budget_form_scope_all_expenses),
                subtitle = stringResource(R.string.budget_form_scope_all_expenses_subtitle),
                selected = isAllExpenses,
                index = 1,
                onClick = { onScopeModeSelected(true) },
            )
        }

        if (!isAllExpenses) {
            ChremaChipSelectorSection(
                items = availableCategories,
                itemKey = TransactionCategory::id,
                itemLabel = TransactionCategory::name,
                isSelected = { category -> category.id in selectedCategoryIds },
                onToggleItem = onToggleCategory,
                createLabel = stringResource(R.string.budget_form_categories_new),
                onCreateClick = onOpenCreateCategoryDialog,
                modifier = Modifier.padding(top = spacing.xs),
            )
            if (scopeError != null) {
                Text(
                    text = stringResource(R.string.budget_form_categories_error_required),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = spacing.xs),
                )
            }
        }
    }
}

@Composable
private fun ScopeOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    index: Int,
    onClick: () -> Unit,
) {
    SegmentedListItem(
        selected = selected,
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = 2),
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedSupportingContentColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
        ),
        contentPadding = ChremaThemeDefaults.spacing.listItemContentPadding,
        supportingContent = { Text(text = subtitle, style = MaterialTheme.typography.bodySmall) },
        trailingContent = {
            if (selected) {
                Icon(painter = painterResource(R.drawable.ic_check), contentDescription = null, modifier = Modifier.size(20.dp))
            }
        },
    ) {
        Text(text = title, style = MaterialTheme.typography.titleSmallEmphasized)
    }
}

@Composable
internal fun BudgetSmartRulesSection(
    rolloverEnabled: Boolean,
    alertThresholdPercent: Int,
    onRolloverChanged: (Boolean) -> Unit,
    onAlertThresholdChanged: (Int) -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val thresholdSliderState = remember {
        SliderState(value = alertThresholdPercent.toFloat(), steps = 8, trackRange = 50f..95f)
    }
    LaunchedEffect(alertThresholdPercent) {
        val target = alertThresholdPercent.toFloat()
        if (thresholdSliderState.value != target) thresholdSliderState.value = target
    }

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Text(
            text = stringResource(R.string.budget_form_smart_rules_label),
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Column(verticalArrangement = Arrangement.spacedBy(spacing.segmentedItemGap)) {
            SegmentedListItem(
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = 2),
                colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                contentPadding = spacing.listItemContentPadding,
                verticalAlignment = Alignment.CenterVertically,
                leadingContent = {
                    Icon(
                        painter = painterResource(R.drawable.ic_autorenew),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                supportingContent = {
                    Text(
                        text = stringResource(R.string.budget_form_rollover_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                trailingContent = {
                    Switch(
                        checked = rolloverEnabled,
                        onCheckedChange = onRolloverChanged,
                        thumbContent = {
                            Icon(
                                painter = painterResource(if (rolloverEnabled) R.drawable.ic_check else R.drawable.ic_close),
                                contentDescription = null,
                                modifier = Modifier.size(SwitchDefaults.IconSize),
                            )
                        },
                    )
                },
            ) {
                Text(
                    text = stringResource(R.string.budget_form_rollover_title),
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            SegmentedListItem(
                shapes = ListItemDefaults.segmentedShapes(index = 1, count = 2),
                colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                contentPadding = spacing.listItemContentPadding,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_notifications),
                                contentDescription = null,
                                tint = ChremaThemeDefaults.extendedColors.warning,
                            )
                            Text(
                                text = stringResource(R.string.budget_form_threshold_title),
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = ChremaThemeDefaults.extendedColors.warningContainer,
                        ) {
                            Text(
                                text = "$alertThresholdPercent%",
                                style = MaterialTheme.typography.labelMediumEmphasized.copy(fontFeatureSettings = "tnum"),
                                color = ChremaThemeDefaults.extendedColors.onWarningContainer,
                                modifier = Modifier.padding(horizontal = spacing.badgeHorizontal, vertical = spacing.xs),
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.budget_form_threshold_subtitle, alertThresholdPercent),
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Slider(
                        state = thresholdSliderState,
                        onValueChange = { value ->
                            val snapped = ((value / 5f).roundToInt() * 5).coerceIn(50, 95)
                            thresholdSliderState.value = snapped.toFloat()
                            onAlertThresholdChanged(snapped)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
