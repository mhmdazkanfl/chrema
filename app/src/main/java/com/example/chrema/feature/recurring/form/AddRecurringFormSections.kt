package com.example.chrema.feature.recurring.form

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilledTonalToggleButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.data.local.entity.RecurringKind
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.feature.recurring.components.iconRes
import com.example.chrema.feature.recurring.components.recurringKindPalette
import com.example.chrema.ui.components.ChremaChipSelectorSection
import com.example.chrema.ui.components.iconRes
import com.example.chrema.ui.components.labelRes
import com.example.chrema.ui.components.transactionTypeContainerColor
import com.example.chrema.ui.components.transactionTypeOnContainerColor
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.util.Locale

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RecurringTransactionTypeBar(
    selectedKind: RecurringKind,
    onSelectTransactionType: (TransactionType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val motionScheme = MaterialTheme.motionScheme
    val haptic = LocalHapticFeedback.current
    val selectedType = selectedKind.transactionType
    val expensePalette = recurringKindPalette(
        if (selectedKind.isOutflow) selectedKind else RecurringKind.BILL,
    )
    val expenseContainer by animateColorAsState(
        targetValue = expensePalette.container,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "expenseTypeContainer",
    )
    val expenseOnContainer by animateColorAsState(
        targetValue = expensePalette.onContainer,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "expenseTypeOnContainer",
    )
    val types = TransactionType.entries
    val labels = types.map { stringResource(it.labelRes()) }
    val checkedContainers = types.map { type ->
        if (type == TransactionType.EXPENSE) {
            expenseContainer
        } else {
            transactionTypeContainerColor(type)
        }
    }
    val checkedContents = types.map { type ->
        if (type == TransactionType.EXPENSE) {
            expenseOnContainer
        } else {
            transactionTypeOnContainerColor(type)
        }
    }
    val leadingShapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
    val middleShapes = ButtonGroupDefaults.connectedMiddleButtonShapes()
    val trailingShapes = ButtonGroupDefaults.connectedTrailingButtonShapes()

    ButtonGroup(
        overflowIndicator = { menuState ->
            ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
        },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
    ) {
        types.forEachIndexed { index, type ->
            val isSelected = selectedType == type
            val label = labels[index]
            val shapes = when (index) {
                0 -> leadingShapes
                types.lastIndex -> trailingShapes
                else -> middleShapes
            }
            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    FilledTonalToggleButton(
                        checked = isSelected,
                        onCheckedChange = { checked ->
                            if (checked) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTransactionType(type)
                            }
                        },
                        buttonSize = ToggleButtonSize.Small,
                        shapes = shapes,
                        colors = FilledTonalToggleButtonDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            checkedContainerColor = checkedContainers[index],
                            checkedContentColor = checkedContents[index],
                        ),
                        contentPadding = PaddingValues(all = spacing.sm),
                        icon = {
                            Icon(
                                painter = painterResource(type.iconRes()),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        interactionSource = interactionSource,
                        modifier = Modifier
                            .weight(1f)
                            .animateWidth(
                                interactionSource = interactionSource,
                                compressionLimit = spacing.xxs,
                            )
                            .semantics { role = Role.RadioButton },
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                menuContent = { state ->
                    DropdownMenuItem(
                        text = { Text(text = label) },
                        onClick = {
                            onSelectTransactionType(type)
                            state.dismiss()
                        },
                    )
                },
            )
        }
    }
}

@Composable
internal fun RecurringCategoryFlowSection(
    kind: RecurringKind,
    categories: List<TransactionCategory>,
    selectedCategoryId: Long?,
    onSelectCategory: (Long?) -> Unit,
    onCreateNewCategory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val palette = recurringKindPalette(kind)
    val addButtonContainer by animateColorAsState(
        targetValue = palette.container,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "recurringCategoryAddBg",
    )
    val addButtonContent by animateColorAsState(
        targetValue = palette.onContainer,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "recurringCategoryAddFg",
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.xxs),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.recurring_form_category_label),
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.recurring_form_optional_supporting),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        ChremaChipSelectorSection(
            items = categories,
            itemKey = TransactionCategory::id,
            itemLabel = TransactionCategory::name,
            isSelected = { category -> category.id == selectedCategoryId },
            onToggleItem = { category ->
                onSelectCategory(if (category.id == selectedCategoryId) null else category.id)
            },
            createLabel = stringResource(R.string.add_transaction_category_create_action),
            onCreateClick = onCreateNewCategory,
            createButtonColors = ButtonDefaults.filledTonalButtonColors(
                containerColor = addButtonContainer,
                contentColor = addButtonContent,
            ),
        )
    }
}

@Composable
internal fun RecurringAutomationAndBoundsStack(
    uiState: AddRecurringUiState,
    endCountState: TextFieldState,
    locale: Locale,
    onAutoPayChanged: (Boolean) -> Unit,
    onOpenEndSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val colorScheme = MaterialTheme.colorScheme
    val palette = recurringKindPalette(uiState.kind)
    val accentColor by animateColorAsState(
        targetValue = palette.accent,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "automationStackAccent",
    )

    val autoPaySubtitle = when {
        uiState.isVariableAmount -> stringResource(R.string.recurring_form_autopay_subtitle_variable)
        !uiState.canEnableAutoPay -> stringResource(R.string.recurring_form_autopay_subtitle_need_account)
        else -> stringResource(R.string.recurring_form_autopay_subtitle_ready)
    }
    val endValue = when (uiState.endMode) {
        RecurringEndMode.NEVER -> stringResource(R.string.recurring_form_end_never)
        RecurringEndMode.ON_DATE -> uiState.endDate?.let { date ->
            formatDateSkeleton(date, "yMMMd", locale)
        } ?: stringResource(R.string.recurring_form_end_date_select)
        RecurringEndMode.AFTER_COUNT -> {
            val count = endCountState.text.toString().trim().toIntOrNull()
            if ((count != null) && (count > 0)) {
                pluralStringResource(R.plurals.recurring_detail_cycles_progress, count, 0, count)
                    .substringAfter("/ ")
            } else {
                stringResource(R.string.recurring_form_end_count)
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        // Row 1: Auto-post when due
        SegmentedListItem(
            onClick = {
                if (uiState.canEnableAutoPay) {
                    onAutoPayChanged(!(uiState.autoPay && uiState.canEnableAutoPay))
                }
            },
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = 2),
            colors = ListItemDefaults.segmentedColors(
                containerColor = colorScheme.surfaceContainerLow,
            ),
            contentPadding = spacing.listItemActionContentPadding,
            verticalAlignment = Alignment.CenterVertically,
            leadingContent = {
                Icon(
                    painter = painterResource(R.drawable.ic_autorenew),
                    contentDescription = null,
                    tint = if (uiState.canEnableAutoPay) accentColor else colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            },
            supportingContent = {
                Text(
                    text = autoPaySubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                )
            },
            trailingContent = {
                Switch(
                    checked = uiState.autoPay && uiState.canEnableAutoPay,
                    onCheckedChange = if (uiState.canEnableAutoPay) onAutoPayChanged else null,
                    enabled = uiState.canEnableAutoPay,
                )
            },
        ) {
            Text(
                text = stringResource(R.string.recurring_form_autopay_title),
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = colorScheme.onSurface,
            )
        }

        // Row 2: Ends
        SegmentedListItem(
            onClick = onOpenEndSheet,
            shapes = ListItemDefaults.segmentedShapes(index = 1, count = 2),
            colors = ListItemDefaults.segmentedColors(
                containerColor = colorScheme.surfaceContainerLow,
            ),
            contentPadding = spacing.listItemChevronContentPadding,
            verticalAlignment = Alignment.CenterVertically,
            leadingContent = {
                Icon(
                    painter = painterResource(R.drawable.ic_schedule),
                    contentDescription = null,
                    tint = if (uiState.hasEndCountError) colorScheme.error else colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            },
            supportingContent = if (uiState.hasEndCountError) {
                {
                    Text(
                        text = stringResource(R.string.recurring_form_end_count_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.error,
                    )
                }
            } else {
                null
            },
            trailingContent = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    Text(
                        text = endValue,
                        style = MaterialTheme.typography.titleSmallEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (uiState.endMode != RecurringEndMode.NEVER) {
                            colorScheme.onSurface
                        } else {
                            colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_right),
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            },
        ) {
            Text(
                text = stringResource(R.string.recurring_form_end_label),
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = colorScheme.onSurface,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RecurringExpressiveSaveBar(
    kind: RecurringKind,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val haptic = LocalHapticFeedback.current
    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .imePadding(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    onClick()
                },
                enabled = enabled,
                shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = spacing.screenHorizontal,
                        vertical = spacing.formFooterVertical,
                    )
                    .heightIn(min = ButtonDefaults.MediumContainerHeight),
            ) {
                AnimatedContent(
                    targetState = kind to label,
                    transitionSpec = { fadeIn(fadeSpec) togetherWith fadeOut(fadeSpec) },
                    label = "recurringSaveButtonContent",
                ) { target ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            painter = painterResource(target.first.iconRes()),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(spacing.sm))
                        Text(
                            text = target.second,
                            style = MaterialTheme.typography.titleSmallEmphasized,
                        )
                    }
                }
            }
        }
    }
}
