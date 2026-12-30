package com.example.chrema.feature.debts.list

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilledTonalToggleButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SmallExtendedFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.formatSignedCurrency
import com.example.chrema.core.format.formatWholePercent
import com.example.chrema.core.format.rememberAppLocale
import com.example.chrema.data.local.entity.DebtStatus
import com.example.chrema.feature.debts.analytics.DebtDirectionFilter
import com.example.chrema.feature.debts.analytics.DebtSortDirection
import com.example.chrema.feature.debts.analytics.DebtSortField
import com.example.chrema.feature.debts.analytics.DebtStatusFilter
import com.example.chrema.feature.debts.analytics.DebtSummary
import com.example.chrema.feature.debts.components.DebtDueHighlightsCard
import com.example.chrema.feature.debts.components.DebtPeopleSummaryCard
import com.example.chrema.feature.debts.components.DebtSortOptions
import com.example.chrema.feature.debts.components.DebtsPortfolioHeroCard
import com.example.chrema.feature.debts.components.debtDirectionPalette
import com.example.chrema.feature.debts.components.debtDueBadgeText
import com.example.chrema.feature.debts.components.debtDueUrgencyColor
import com.example.chrema.feature.debts.components.directionDescriptionRes
import com.example.chrema.feature.debts.components.iconRes
import com.example.chrema.feature.debts.components.labelRes
import com.example.chrema.ui.ChremaEmptyState
import com.example.chrema.ui.ChremaEmptyStateAction
import com.example.chrema.ui.ChremaEmptyStateActionStyle
import com.example.chrema.ui.ChremaEmptyStateDefaults
import com.example.chrema.ui.ChremaEmptyStateSize
import com.example.chrema.ui.ChremaTopAppBar
import com.example.chrema.ui.components.ChremaSortSplitButton
import com.example.chrema.ui.components.rememberIsScrolledState
import com.example.chrema.ui.theme.ChremaThemeDefaults
import com.example.chrema.ui.theme.ChremaTileShapes
import java.math.BigDecimal
import java.util.Locale

private val DEBT_ROW_BADGE_SIZE = 42.dp

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DebtsScreen(
    uiState: DebtsUiState,
    onAddDebt: () -> Unit,
    onDebtClick: (Long) -> Unit,
    onToggleValuesVisibility: () -> Unit,
    onSelectDirection: (DebtDirectionFilter) -> Unit,
    onSelectStatus: (DebtStatusFilter) -> Unit,
    onSelectPerson: (String?) -> Unit,
    onClearFilters: () -> Unit,
    onSelectSortField: (DebtSortField) -> Unit,
    onToggleSortDirection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val listState = rememberLazyListState()
    val emptyScrollState = rememberScrollState()
    val listScrolled by listState.rememberIsScrolledState()
    val emptyScrolled by emptyScrollState.rememberIsScrolledState()
    val isEmptyState = !uiState.isLoading && !uiState.hasDebts
    val isScrolled = if (isEmptyState) emptyScrolled else listScrolled
    val locale = rememberAppLocale()

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ChremaTopAppBar(
                title = stringResource(R.string.debts_title),
                isScrolled = isScrolled,
                actions = {
                    if (uiState.hasDebts) {
                        FilledTonalIconButton(
                            onClick = onToggleValuesVisibility,
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier.padding(end = spacing.topBarActionEnd),
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (uiState.isValuesVisible) {
                                        R.drawable.ic_visibility
                                    } else {
                                        R.drawable.ic_visibility_off
                                    },
                                ),
                                contentDescription = stringResource(
                                    if (uiState.isValuesVisible) {
                                        R.string.home_hide_balance
                                    } else {
                                        R.string.home_show_balance
                                    },
                                ),
                            )
                        }
                    }
                },
            )

            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        LoadingIndicator()
                    }
                }

                !uiState.hasDebts -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(emptyScrollState)
                            .padding(spacing.screenHorizontalPadding),
                        contentAlignment = Alignment.Center,
                    ) {
                        ChremaEmptyState(
                            iconRes = R.drawable.ic_debts_receivables_outlined,
                            title = stringResource(R.string.debts_empty_title),
                            description = stringResource(R.string.debts_empty_subtitle),
                            primaryAction = ChremaEmptyStateAction(
                                label = stringResource(R.string.debts_empty_cta),
                                onClick = onAddDebt,
                                iconRes = R.drawable.ic_add,
                            ),
                            size = ChremaEmptyStateSize.Standard,
                            colors = ChremaEmptyStateDefaults.colors(),
                            badgePolygons = ChremaEmptyStateDefaults.PrimaryPolygons,
                        )
                    }
                }

                else -> {
                    val portfolio = uiState.portfolio
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(
                            top = spacing.screenTop,
                            bottom = spacing.fabScrollBottom,
                        ),
                    ) {
                        item(key = "debts_hero", contentType = "debts_hero") {
                            DebtsPortfolioHeroCard(
                                portfolio = portfolio,
                                selectedDirection = uiState.selectedDirection,
                                isValuesVisible = uiState.isValuesVisible,
                                locale = locale,
                                onSelectDirection = onSelectDirection,
                                modifier = Modifier
                                    .padding(spacing.screenHorizontalPadding)
                                    .padding(bottom = spacing.sectionGap),
                            )
                        }

                        if ((portfolio.overdueCount > 0) || (portfolio.dueSoonCount > 0)) {
                            item(key = "debts_due_highlights", contentType = "debts_attention") {
                                DebtDueHighlightsCard(
                                    portfolio = portfolio,
                                    isValuesVisible = uiState.isValuesVisible,
                                    locale = locale,
                                    onDebtClick = onDebtClick,
                                    modifier = Modifier
                                        .padding(spacing.screenHorizontalPadding)
                                        .padding(bottom = spacing.sectionGap),
                                )
                            }
                        }

                        if (portfolio.peopleSummaries.isNotEmpty()) {
                            item(key = "debts_people_summary", contentType = "debts_people") {
                                DebtPeopleSummaryCard(
                                    people = portfolio.peopleSummaries,
                                    selectedPersonKey = uiState.selectedPersonKey,
                                    isValuesVisible = uiState.isValuesVisible,
                                    locale = locale,
                                    onSelectPerson = onSelectPerson,
                                    modifier = Modifier
                                        .padding(spacing.screenHorizontalPadding)
                                        .padding(bottom = spacing.sectionGap),
                                )
                            }
                        }

                        item(key = "debts_direction_bar", contentType = "debts_direction_bar") {
                            DebtDirectionSegmentedBar(
                                selectedDirection = uiState.selectedDirection,
                                onSelectDirection = onSelectDirection,
                                modifier = Modifier
                                    .padding(spacing.screenHorizontalPadding)
                                    .padding(bottom = spacing.md),
                            )
                        }

                        item(key = "debts_status_filters", contentType = "debts_filters") {
                            DebtStatusFilterRow(
                                selectedStatus = uiState.selectedStatus,
                                hasOverdue = portfolio.overdueCount > 0,
                                hasClosed = portfolio.closedCount > 0,
                                onSelectStatus = onSelectStatus,
                                modifier = Modifier.padding(bottom = spacing.md),
                            )
                        }

                        item(key = "debts_list_header", contentType = "section_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = spacing.screenHorizontal,
                                        end = spacing.screenHorizontal,
                                        bottom = spacing.sectionHeaderGap,
                                    ),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.debts_list_section_title),
                                    style = MaterialTheme.typography.titleMediumEmphasized,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )

                                ChremaSortSplitButton(
                                    selectedValue = uiState.sortField,
                                    defaultValue = DebtSortField.DUE_DATE,
                                    options = DebtSortOptions,
                                    isAscending = uiState.sortDirection == DebtSortDirection.ASCENDING,
                                    isDirectionReversed = uiState.sortDirection != uiState.sortField.defaultDirection,
                                    fieldContentDescription = stringResource(
                                        R.string.debts_sort_field_description,
                                        stringResource(uiState.sortField.labelRes()),
                                    ),
                                    orderContentDescription = stringResource(
                                        uiState.sortField.directionDescriptionRes(uiState.sortDirection),
                                    ),
                                    onSelectValue = onSelectSortField,
                                    onToggleDirection = onToggleSortDirection,
                                )
                            }
                        }

                        if (uiState.visibleDebts.isEmpty()) {
                            item(key = "debts_filtered_empty", contentType = "empty_state") {
                                ChremaEmptyState(
                                    iconRes = R.drawable.ic_debts_receivables_outlined,
                                    title = stringResource(R.string.debts_list_filtered_empty_title),
                                    description = stringResource(R.string.debts_list_filtered_empty_subtitle),
                                    primaryAction = ChremaEmptyStateAction(
                                        label = stringResource(R.string.debts_clear_filters),
                                        onClick = onClearFilters,
                                    ),
                                    size = ChremaEmptyStateSize.Compact,
                                    colors = ChremaEmptyStateDefaults.secondaryColors(),
                                    badgePolygons = ChremaEmptyStateDefaults.SecondaryPolygons,
                                    primaryActionStyle = ChremaEmptyStateActionStyle.Tonal,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(spacing.screenHorizontalPadding),
                                )
                            }
                        } else {
                            itemsIndexed(
                                items = uiState.visibleDebts,
                                key = { _, summary -> "debt_${summary.debt.id}" },
                                contentType = { _, _ -> "debt_row" },
                            ) { index, summary ->
                                DebtListRow(
                                    summary = summary,
                                    shapes = ListItemDefaults.segmentedShapes(
                                        index = index,
                                        count = uiState.visibleDebts.size,
                                    ),
                                    isValuesVisible = uiState.isValuesVisible,
                                    locale = locale,
                                    onClick = { onDebtClick(summary.debt.id) },
                                    modifier = Modifier
                                        .animateItem()
                                        .padding(
                                            start = spacing.screenHorizontal,
                                            end = spacing.screenHorizontal,
                                            bottom = if (index == uiState.visibleDebts.lastIndex) {
                                                spacing.none
                                            } else {
                                                ListItemDefaults.SegmentedGap
                                            },
                                        ),
                                )
                            }
                        }
                    }
                }
            }
        }

        SmallExtendedFloatingActionButton(
            onClick = onAddDebt,
            expanded = !isScrolled,
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = null,
                )
            },
            text = { Text(text = stringResource(R.string.debts_add_button)) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(spacing.fabMargin)
                .animateFloatingActionButton(
                    visible = !uiState.isLoading && uiState.hasDebts,
                    alignment = Alignment.BottomEnd,
                ),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DebtDirectionSegmentedBar(
    selectedDirection: DebtDirectionFilter,
    onSelectDirection: (DebtDirectionFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val extended = ChremaThemeDefaults.extendedColors
    val colorScheme = MaterialTheme.colorScheme
    val options = remember { DebtDirectionFilter.entries }
    val labels = options.map { filter ->
        stringResource(
            when (filter) {
                DebtDirectionFilter.ALL -> R.string.debts_direction_all
                DebtDirectionFilter.RECEIVABLE -> R.string.debts_direction_receivable
                DebtDirectionFilter.PAYABLE -> R.string.debts_direction_payable
            },
        )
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
        options.forEachIndexed { index, option ->
            val label = labels[index]
            val shapes = when (index) {
                0 -> leadingShapes
                options.lastIndex -> trailingShapes
                else -> middleShapes
            }
            val isSelected = selectedDirection == option
            val checkedContainer = when (option) {
                DebtDirectionFilter.ALL -> colorScheme.primaryContainer
                DebtDirectionFilter.RECEIVABLE -> extended.incomeContainer
                DebtDirectionFilter.PAYABLE -> extended.expenseContainer
            }
            val checkedContent = when (option) {
                DebtDirectionFilter.ALL -> colorScheme.onPrimaryContainer
                DebtDirectionFilter.RECEIVABLE -> extended.onIncomeContainer
                DebtDirectionFilter.PAYABLE -> extended.onExpenseContainer
            }
            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    FilledTonalToggleButton(
                        checked = isSelected,
                        onCheckedChange = { checked ->
                            if (checked) {
                                onSelectDirection(option)
                            } else if (option != DebtDirectionFilter.ALL) {
                                onSelectDirection(DebtDirectionFilter.ALL)
                            }
                        },
                        buttonSize = ToggleButtonSize.ExtraSmall,
                        shapes = shapes,
                        colors = FilledTonalToggleButtonDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            checkedContainerColor = checkedContainer,
                            checkedContentColor = checkedContent,
                        ),
                        contentPadding = PaddingValues(
                            horizontal = spacing.compactGap,
                            vertical = spacing.none,
                        ),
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
                            style = if (isSelected) {
                                MaterialTheme.typography.labelLargeEmphasized
                            } else {
                                MaterialTheme.typography.labelLarge
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                menuContent = { state ->
                    DropdownMenuItem(
                        text = { Text(text = label) },
                        onClick = {
                            onSelectDirection(option)
                            state.dismiss()
                        },
                    )
                },
            )
        }
    }
}

@Composable
private fun DebtStatusFilterRow(
    selectedStatus: DebtStatusFilter,
    hasOverdue: Boolean,
    hasClosed: Boolean,
    onSelectStatus: (DebtStatusFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val statusOptions = remember(hasOverdue, hasClosed) {
        buildList {
            add(DebtStatusFilter.OPEN)
            if (hasOverdue) add(DebtStatusFilter.OVERDUE)
            if (hasClosed) {
                add(DebtStatusFilter.SETTLED)
                add(DebtStatusFilter.ALL)
            }
        }
    }

    if (statusOptions.size <= 1) return

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(spacing.screenHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        statusOptions.forEach { status ->
            val isSelected = selectedStatus == status
            val label = stringResource(
                when (status) {
                    DebtStatusFilter.OPEN -> R.string.debts_status_open
                    DebtStatusFilter.OVERDUE -> R.string.debts_status_overdue
                    DebtStatusFilter.SETTLED -> R.string.debts_status_settled
                    DebtStatusFilter.ALL -> R.string.debts_status_all
                },
            )
            FilterChip(
                selected = isSelected,
                onClick = { onSelectStatus(status) },
                shapes = FilterChipDefaults.shapes(),
                colors = FilterChipDefaults.tonalFilterChipColors(),
                leadingIcon = if (isSelected) {
                    {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            modifier = Modifier.size(FilterChipDefaults.IconSize),
                        )
                    }
                } else {
                    null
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
            )
        }
    }
}

@Composable
private fun DebtListRow(
    summary: DebtSummary,
    shapes: ListItemShapes,
    isValuesVisible: Boolean,
    locale: Locale,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val debt = summary.debt
    val spacing = ChremaThemeDefaults.spacing
    val palette = debtDirectionPalette(
        direction = debt.direction,
        isClosed = !summary.isOpen,
    )
    val hiddenText = stringResource(R.string.home_balance_hidden)
    val formattedAmount = remember(summary.signedRemaining, debt.originalAmount, summary.isOpen, locale) {
        if (summary.isOpen) {
            formatSignedCurrency(summary.signedRemaining, locale)
        } else {
            formatCurrency(debt.originalAmount, locale)
        }
    }
    val formattedProgress = remember(summary.settlementProgress, locale) {
        if ((summary.settlementProgress > 0f) && (summary.settlementProgress < 1f)) {
            formatWholePercent(summary.settlementProgress, locale)
        } else {
            null
        }
    }
    val dueBadge = debtDueBadgeText(summary)
    val dueColor = debtDueUrgencyColor(summary.dueUrgency)
    val categoryLabel = stringResource(debt.category.labelRes())

    val supportingPrimary = buildString {
        append(debt.counterpartyName)
        append(" · ")
        append(categoryLabel)
        if (!debt.includeInNetWorth && summary.isOpen) {
            append(" · ")
            append(stringResource(R.string.debts_badge_excluded))
        }
    }

    val trailingSubtitle = when {
        !summary.isOpen -> when (debt.status) {
            DebtStatus.FORGIVEN -> stringResource(R.string.debts_badge_forgiven)
            else -> stringResource(R.string.debts_badge_settled)
        }
        formattedProgress != null -> stringResource(R.string.debts_progress_short, formattedProgress)
        else -> null
    }

    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        contentPadding = spacing.listItemContentPadding,
        leadingContent = {
            Surface(
                shape = ChremaTileShapes.BadgeLarge,
                color = palette.container,
                modifier = Modifier.size(DEBT_ROW_BADGE_SIZE),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(
                            if (!summary.isOpen) R.drawable.ic_check else debt.direction.iconRes(),
                        ),
                        contentDescription = null,
                        tint = palette.onContainer,
                    )
                }
            }
        },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
                Text(
                    text = supportingPrimary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if ((dueBadge != null) && summary.isOpen) {
                    Text(
                        text = dueBadge,
                        style = MaterialTheme.typography.labelSmallEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = dueColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        trailingContent = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(spacing.xxs),
            ) {
                Text(
                    text = if (isValuesVisible) formattedAmount else hiddenText,
                    style = MaterialTheme.typography.titleSmallEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (isValuesVisible) palette.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                )
                if (trailingSubtitle != null) {
                    Text(
                        text = trailingSubtitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (!summary.isOpen && (debt.remainingAmount.compareTo(BigDecimal.ZERO) == 0)) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        maxLines = 1,
                    )
                }
            }
        },
    ) {
        Text(
            text = debt.title,
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
