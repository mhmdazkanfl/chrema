package com.example.chrema.feature.recurring.list

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.text.input.TextFieldState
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
import com.example.chrema.core.format.rememberAppLocale
import com.example.chrema.data.local.entity.RecurringStatus
import com.example.chrema.data.repository.RecurringRule
import com.example.chrema.feature.recurring.analytics.RecurringKindFilter
import com.example.chrema.feature.recurring.analytics.RecurringRuleSummary
import com.example.chrema.feature.recurring.analytics.RecurringSortDirection
import com.example.chrema.feature.recurring.analytics.RecurringSortField
import com.example.chrema.feature.recurring.analytics.RecurringStatusFilter
import com.example.chrema.feature.recurring.analytics.RecurringViewMode
import com.example.chrema.feature.recurring.components.RecordOccurrenceBottomSheet
import com.example.chrema.feature.recurring.components.RecurringAutoPayBanner
import com.example.chrema.feature.recurring.components.RecurringCalendarSection
import com.example.chrema.feature.recurring.components.RecurringDueSpotlightCard
import com.example.chrema.feature.recurring.components.RecurringOverviewHeroCard
import com.example.chrema.feature.recurring.components.RecurringSortOptions
import com.example.chrema.feature.recurring.components.iconRes
import com.example.chrema.feature.recurring.components.recurringCadenceLabel
import com.example.chrema.feature.recurring.components.recurringDueText
import com.example.chrema.feature.recurring.components.recurringDueUrgencyColor
import com.example.chrema.feature.recurring.components.recurringKindPalette
import com.example.chrema.feature.recurring.components.singleLabelRes
import com.example.chrema.feature.recurring.components.titleRes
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
import java.time.LocalDate
import java.util.Locale

private val RECURRING_ROW_BADGE_SIZE = 42.dp

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RecurringBillsScreen(
    uiState: RecurringBillsUiState,
    quickAmountState: TextFieldState,
    quickNoteState: TextFieldState,
    onAddRecurring: () -> Unit,
    onRecurringClick: (Long) -> Unit,
    onToggleValuesVisibility: () -> Unit,
    onDismissAutoPayBanner: () -> Unit,
    onSelectViewMode: (RecurringViewMode) -> Unit,
    onSelectKind: (RecurringKindFilter) -> Unit,
    onSelectStatus: (RecurringStatusFilter) -> Unit,
    onClearFilters: () -> Unit,
    onSelectSortField: (RecurringSortField) -> Unit,
    onToggleSortDirection: () -> Unit,
    onStepCalendarMonth: (Int) -> Unit,
    onSelectCalendarDate: (LocalDate) -> Unit,
    onOpenQuickRecord: (RecurringRule) -> Unit,
    onOpenQuickRecordById: (Long) -> Unit,
    onDismissQuickRecord: () -> Unit,
    onQuickRecordDateSelected: (LocalDate) -> Unit,
    onQuickRecordAccountSelected: (Long?) -> Unit,
    onQuickRecordDestinationAccountSelected: (Long?) -> Unit,
    onConfirmQuickRecord: () -> Unit,
    onSkipQuickRecordCycle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val listState = rememberLazyListState()
    val isScrolled by listState.rememberIsScrolledState()
    val locale = rememberAppLocale()
    val today = remember { LocalDate.now() }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ChremaTopAppBar(
                title = stringResource(R.string.recurring_title),
                isScrolled = isScrolled,
                actions = {
                    if (uiState.hasAnyRules) {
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
                                        R.string.recurring_toggle_values_hide
                                    } else {
                                        R.string.recurring_toggle_values_show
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

                !uiState.hasAnyRules -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(spacing.screenHorizontalPadding),
                        contentAlignment = Alignment.Center,
                    ) {
                        ChremaEmptyState(
                            iconRes = R.drawable.ic_recurring_bills_outlined,
                            title = stringResource(R.string.recurring_empty_title),
                            description = stringResource(R.string.recurring_empty_description),
                            primaryAction = ChremaEmptyStateAction(
                                label = stringResource(R.string.recurring_add_button),
                                onClick = onAddRecurring,
                                iconRes = R.drawable.ic_add,
                            ),
                            size = ChremaEmptyStateSize.Standard,
                            colors = ChremaEmptyStateDefaults.colors(),
                            badgePolygons = ChremaEmptyStateDefaults.PrimaryPolygons,
                            primaryActionStyle = ChremaEmptyStateActionStyle.Filled,
                        )
                    }
                }

                else -> {
                    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntSize>()
                    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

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
                        if (uiState.autoPostedBannerCount > 0) {
                            item(key = "recurring_autopay_banner", contentType = "autopay_banner") {
                                AnimatedVisibility(
                                    visible = uiState.autoPostedBannerCount > 0,
                                    enter = fadeIn(fadeSpec) + expandVertically(spatialSpec),
                                    exit = fadeOut(fadeSpec) + shrinkVertically(spatialSpec),
                                ) {
                                    RecurringAutoPayBanner(
                                        postedCount = uiState.autoPostedBannerCount,
                                        onDismiss = onDismissAutoPayBanner,
                                        modifier = Modifier
                                            .padding(spacing.screenHorizontalPadding)
                                            .padding(bottom = spacing.md),
                                    )
                                }
                            }
                        }

                        item(key = "recurring_hero", contentType = "hero_card") {
                            RecurringOverviewHeroCard(
                                metrics = uiState.metrics,
                                selectedKind = uiState.selectedKind,
                                isValuesVisible = uiState.isValuesVisible,
                                locale = locale,
                                onSelectKind = onSelectKind,
                                modifier = Modifier
                                    .padding(spacing.screenHorizontalPadding)
                                    .padding(bottom = spacing.sectionGap),
                            )
                        }

                        if (uiState.spotlightItems.isNotEmpty() &&
                            (uiState.viewMode == RecurringViewMode.UPCOMING) &&
                            (uiState.selectedStatus == RecurringStatusFilter.ACTIVE) &&
                            (uiState.selectedKind == RecurringKindFilter.ALL)
                        ) {
                            item(key = "recurring_spotlight", contentType = "spotlight_card") {
                                RecurringDueSpotlightCard(
                                    spotlightItems = uiState.spotlightItems,
                                    overdueCount = uiState.metrics.overdueCount,
                                    overdueTotal = uiState.metrics.overdueTotal,
                                    dueSoonCount = uiState.metrics.dueSoonCount,
                                    dueSoonTotal = uiState.metrics.dueSoonTotal,
                                    isValuesVisible = uiState.isValuesVisible,
                                    locale = locale,
                                    onItemClick = onRecurringClick,
                                    onQuickRecordClick = { summary -> onOpenQuickRecord(summary.rule) },
                                    modifier = Modifier
                                        .padding(spacing.screenHorizontalPadding)
                                        .padding(bottom = spacing.sectionGap),
                                )
                            }
                        }

                        // View Mode Switcher (Upcoming / Calendar) + Kind Chips
                        item(key = "recurring_controls", contentType = "controls") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = spacing.md),
                                verticalArrangement = Arrangement.spacedBy(spacing.md),
                            ) {
                                RecurringViewModeBar(
                                    selectedMode = uiState.viewMode,
                                    onSelectMode = onSelectViewMode,
                                    modifier = Modifier.padding(spacing.screenHorizontalPadding),
                                )

                                RecurringKindFilterRow(
                                    selectedKind = uiState.selectedKind,
                                    onSelectKind = onSelectKind,
                                )

                                if (uiState.viewMode == RecurringViewMode.UPCOMING) {
                                    RecurringStatusAndSortRow(
                                        selectedStatus = uiState.selectedStatus,
                                        sortField = uiState.sortField,
                                        sortDirection = uiState.sortDirection,
                                        pausedCount = uiState.metrics.pausedCount,
                                        completedCount = uiState.metrics.completedCount,
                                        onSelectStatus = onSelectStatus,
                                        onSelectSortField = onSelectSortField,
                                        onToggleSortDirection = onToggleSortDirection,
                                        modifier = Modifier.padding(spacing.screenHorizontalPadding),
                                    )
                                }
                            }
                        }

                        if (uiState.viewMode == RecurringViewMode.CALENDAR) {
                            item(key = "recurring_calendar", contentType = "calendar") {
                                RecurringCalendarSection(
                                    calendarData = uiState.calendarData,
                                    selectedDate = uiState.selectedCalendarDate,
                                    today = today,
                                    isValuesVisible = uiState.isValuesVisible,
                                    locale = locale,
                                    onStepMonth = onStepCalendarMonth,
                                    onSelectDate = onSelectCalendarDate,
                                    onItemClick = onRecurringClick,
                                    onQuickRecordRule = onOpenQuickRecordById,
                                    modifier = Modifier.padding(spacing.screenHorizontalPadding),
                                )
                            }
                        } else if (uiState.flatSortedItems.isEmpty()) {
                            item(key = "recurring_filtered_empty", contentType = "empty_state") {
                                ChremaEmptyState(
                                    iconRes = R.drawable.ic_recurring_bills_outlined,
                                    title = stringResource(R.string.recurring_filtered_empty_title),
                                    description = stringResource(
                                        R.string.recurring_filtered_empty_description,
                                    ),
                                    primaryAction = if (uiState.hasActiveFilters) {
                                        ChremaEmptyStateAction(
                                            label = stringResource(R.string.recurring_clear_filters),
                                            onClick = onClearFilters,
                                        )
                                    } else {
                                        null
                                    },
                                    size = ChremaEmptyStateSize.Compact,
                                    colors = ChremaEmptyStateDefaults.secondaryColors(),
                                    badgePolygons = ChremaEmptyStateDefaults.SecondaryPolygons,
                                    primaryActionStyle = ChremaEmptyStateActionStyle.Tonal,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(spacing.screenHorizontalPadding),
                                )
                            }
                        } else if (uiState.isDefaultSort) {
                            uiState.timelineSections.forEach { section ->
                                item(
                                    key = "section_header_${section.kind.name}",
                                    contentType = "section_header",
                                ) {
                                    Text(
                                        text = stringResource(section.kind.titleRes()),
                                        style = MaterialTheme.typography.titleSmallEmphasized,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(
                                                start = spacing.screenHorizontal + spacing.xs,
                                                end = spacing.screenHorizontal,
                                                top = spacing.sm,
                                                bottom = spacing.sectionHeaderGap,
                                            ),
                                    )
                                }

                                itemsIndexed(
                                    items = section.items,
                                    key = { _, summary -> "recurring_${summary.rule.id}" },
                                    contentType = { _, _ -> "recurring_row" },
                                ) { index, summary ->
                                    RecurringRuleRow(
                                        summary = summary,
                                        shapes = ListItemDefaults.segmentedShapes(
                                            index = index,
                                            count = section.items.size,
                                        ),
                                        isValuesVisible = uiState.isValuesVisible,
                                        locale = locale,
                                        onClick = { onRecurringClick(summary.rule.id) },
                                        modifier = Modifier
                                            .animateItem()
                                            .padding(
                                                start = spacing.screenHorizontal,
                                                end = spacing.screenHorizontal,
                                                bottom = if (index == section.items.lastIndex) {
                                                    spacing.md
                                                } else {
                                                    ListItemDefaults.SegmentedGap
                                                },
                                            ),
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(
                                items = uiState.flatSortedItems,
                                key = { _, summary -> "recurring_flat_${summary.rule.id}" },
                                contentType = { _, _ -> "recurring_row" },
                            ) { index, summary ->
                                RecurringRuleRow(
                                    summary = summary,
                                    shapes = ListItemDefaults.segmentedShapes(
                                        index = index,
                                        count = uiState.flatSortedItems.size,
                                    ),
                                    isValuesVisible = uiState.isValuesVisible,
                                    locale = locale,
                                    onClick = { onRecurringClick(summary.rule.id) },
                                    modifier = Modifier
                                        .animateItem()
                                        .padding(
                                            start = spacing.screenHorizontal,
                                            end = spacing.screenHorizontal,
                                            bottom = if (index == uiState.flatSortedItems.lastIndex) {
                                                spacing.md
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
            onClick = onAddRecurring,
            expanded = !isScrolled,
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = null,
                )
            },
            text = { Text(text = stringResource(R.string.recurring_add_button)) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(spacing.fabMargin)
                .animateFloatingActionButton(
                    visible = !uiState.isLoading && uiState.hasAnyRules,
                    alignment = Alignment.BottomEnd,
                ),
        )
    }

    uiState.quickRecordSheet?.let { sheet ->
        RecordOccurrenceBottomSheet(
            rule = sheet.rule,
            amountState = quickAmountState,
            noteState = quickNoteState,
            processedDate = sheet.processedDate,
            availableAccounts = uiState.availableAccounts,
            selectedAccountId = sheet.selectedAccountId,
            selectedDestinationAccountId = sheet.selectedDestinationAccountId,
            hasAmountError = sheet.hasAmountError,
            hasSameTransferAccountError = sheet.hasSameTransferAccountError,
            isSaving = sheet.isSaving,
            locale = locale,
            onDateSelected = onQuickRecordDateSelected,
            onAccountSelected = onQuickRecordAccountSelected,
            onDestinationAccountSelected = onQuickRecordDestinationAccountSelected,
            onConfirm = onConfirmQuickRecord,
            onSkipCycle = onSkipQuickRecordCycle,
            onDismissRequest = onDismissQuickRecord,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RecurringViewModeBar(
    selectedMode: RecurringViewMode,
    onSelectMode: (RecurringViewMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val upcomingLabel = stringResource(R.string.recurring_view_upcoming)
    val calendarLabel = stringResource(R.string.recurring_view_calendar)
    val options = listOf(
        RecurringViewMode.UPCOMING to upcomingLabel,
        RecurringViewMode.CALENDAR to calendarLabel,
    )

    val leadingShapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
    val trailingShapes = ButtonGroupDefaults.connectedTrailingButtonShapes()
    val colors = FilledTonalToggleButtonDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )

    ButtonGroup(
        overflowIndicator = { state -> ButtonGroupDefaults.OverflowIndicator(menuState = state) },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
    ) {
        options.forEachIndexed { index, pair ->
            val mode = pair.first
            val label = pair.second
            val checked = selectedMode == mode
            val shapes = if (index == 0) leadingShapes else trailingShapes
            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    FilledTonalToggleButton(
                        checked = checked,
                        onCheckedChange = { onSelectMode(mode) },
                        buttonSize = ToggleButtonSize.Small,
                        shapes = shapes,
                        colors = colors,
                        interactionSource = interactionSource,
                        modifier = Modifier
                            .weight(1f)
                            .animateWidth(interactionSource = interactionSource)
                            .semantics { role = Role.Tab },
                    ) {
                        Icon(
                            painter = painterResource(
                                if (mode == RecurringViewMode.UPCOMING) {
                                    R.drawable.ic_schedule
                                } else {
                                    R.drawable.ic_calendar_today
                                },
                            ),
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = ChremaThemeDefaults.spacing.xs)
                                .size(18.dp),
                        )
                        Text(
                            text = label,
                            style = if (checked) {
                                MaterialTheme.typography.labelLargeEmphasized
                            } else {
                                MaterialTheme.typography.labelLarge
                            },
                            maxLines = 1,
                        )
                    }
                },
                menuContent = { state ->
                    DropdownMenuItem(
                        text = { Text(text = label) },
                        onClick = {
                            onSelectMode(mode)
                            state.dismiss()
                        },
                    )
                },
            )
        }
    }
}

@Composable
private fun RecurringKindFilterRow(
    selectedKind: RecurringKindFilter,
    onSelectKind: (RecurringKindFilter) -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val options = listOf(
        RecurringKindFilter.ALL to R.string.recurring_kind_all,
        RecurringKindFilter.BILL to R.string.recurring_kind_bill,
        RecurringKindFilter.SUBSCRIPTION to R.string.recurring_kind_subscription,
        RecurringKindFilter.INCOME to R.string.recurring_kind_income,
        RecurringKindFilter.TRANSFER to R.string.recurring_kind_transfer,
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(spacing.screenHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { (kind, labelRes) ->
            val selected = selectedKind == kind
            FilterChip(
                selected = selected,
                onClick = { onSelectKind(kind) },
                shapes = FilterChipDefaults.shapes(),
                colors = FilterChipDefaults.tonalFilterChipColors(),
                leadingIcon = if (selected) {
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
                        text = stringResource(labelRes),
                        style = if (selected) {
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
private fun RecurringStatusAndSortRow(
    selectedStatus: RecurringStatusFilter,
    sortField: RecurringSortField,
    sortDirection: RecurringSortDirection,
    pausedCount: Int,
    completedCount: Int,
    onSelectStatus: (RecurringStatusFilter) -> Unit,
    onSelectSortField: (RecurringSortField) -> Unit,
    onToggleSortDirection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val showStatusFilter = (pausedCount > 0) || (completedCount > 0) ||
        (selectedStatus != RecurringStatusFilter.ACTIVE)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showStatusFilter) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
                    .padding(end = spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val statusItems = buildList {
                    add(RecurringStatusFilter.ACTIVE to R.string.recurring_status_active)
                    if ((pausedCount > 0) || (selectedStatus == RecurringStatusFilter.PAUSED)) {
                        add(RecurringStatusFilter.PAUSED to R.string.recurring_status_paused)
                    }
                    if ((completedCount > 0) || (selectedStatus == RecurringStatusFilter.COMPLETED)) {
                        add(RecurringStatusFilter.COMPLETED to R.string.recurring_status_completed)
                    }
                    add(RecurringStatusFilter.ALL to R.string.recurring_status_all)
                }
                statusItems.forEach { (status, labelRes) ->
                    val selected = selectedStatus == status
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectStatus(status) },
                        shapes = FilterChipDefaults.shapes(),
                        colors = FilterChipDefaults.tonalFilterChipColors(),
                        label = {
                            Text(
                                text = stringResource(labelRes),
                                style = if (selected) {
                                    MaterialTheme.typography.labelMediumEmphasized
                                } else {
                                    MaterialTheme.typography.labelMedium
                                },
                                maxLines = 1,
                            )
                        },
                    )
                }
            }
        } else {
            Box(modifier = Modifier.weight(1f))
        }

        val defaultDir = if (sortField == RecurringSortField.MONTHLY_AMOUNT) {
            RecurringSortDirection.DESCENDING
        } else {
            RecurringSortDirection.ASCENDING
        }
        ChremaSortSplitButton(
            selectedValue = sortField,
            defaultValue = RecurringSortField.NEXT_DUE,
            options = RecurringSortOptions,
            isAscending = sortDirection == RecurringSortDirection.ASCENDING,
            isDirectionReversed = sortDirection != defaultDir,
            fieldContentDescription = stringResource(R.string.recurring_sort_field_cd),
            orderContentDescription = stringResource(R.string.recurring_sort_direction_cd),
            onSelectValue = onSelectSortField,
            onToggleDirection = onToggleSortDirection,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RecurringRuleRow(
    summary: RecurringRuleSummary,
    shapes: ListItemShapes,
    isValuesVisible: Boolean,
    locale: Locale,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val rule = summary.rule
    val isInactive = rule.status != RecurringStatus.ACTIVE
    val palette = recurringKindPalette(rule.kind, isInactive = isInactive)
    val hiddenText = stringResource(R.string.home_balance_hidden)

    val formattedAmount = remember(rule.amount, locale) {
        formatCurrency(rule.amount, locale)
    }
    val cadence = recurringCadenceLabel(rule.frequencyUnit, rule.intervalCount)
    val dueLabel = recurringDueText(summary = summary, locale = locale)
    val dueColor = recurringDueUrgencyColor(summary.dueUrgency)
    val kindLabel = stringResource(rule.kind.singleLabelRes())

    val supportingPrimary = buildString {
        append(cadence)
        rule.account?.let { account ->
            append(" · ")
            append(account.name)
        } ?: run {
            append(" · ")
            append(kindLabel)
        }
        if (rule.autoPay && !isInactive) {
            append(" · ")
            append(stringResource(R.string.recurring_badge_autopay))
        }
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
                modifier = Modifier.size(RECURRING_ROW_BADGE_SIZE),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(
                            if (rule.status == RecurringStatus.COMPLETED) {
                                R.drawable.ic_check
                            } else {
                                rule.kind.iconRes()
                            },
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
                Text(
                    text = dueLabel,
                    style = MaterialTheme.typography.labelSmallEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = dueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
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
                if (rule.isVariableAmount) {
                    Text(
                        text = stringResource(R.string.recurring_badge_variable),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        },
    ) {
        Text(
            text = rule.title,
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
