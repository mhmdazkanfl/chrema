package com.example.chrema.feature.budgets.list

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallExtendedFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.rememberAppLocale
import com.example.chrema.feature.budgets.analytics.BudgetHealthFilter
import com.example.chrema.feature.budgets.analytics.BudgetSortDirection
import com.example.chrema.feature.budgets.analytics.BudgetSortField
import com.example.chrema.feature.budgets.components.BudgetSortOptions
import com.example.chrema.feature.budgets.components.directionDescriptionRes
import com.example.chrema.feature.budgets.components.formatMonthHeader
import com.example.chrema.feature.budgets.components.labelRes
import com.example.chrema.ui.ChremaEmptyState
import com.example.chrema.ui.ChremaEmptyStateAction
import com.example.chrema.ui.ChremaEmptyStateDefaults
import com.example.chrema.ui.ChremaEmptyStateSize
import com.example.chrema.ui.ChremaTopAppBar
import com.example.chrema.ui.components.ChremaMonthStepperHeader
import com.example.chrema.ui.components.ChremaSortSplitButton
import com.example.chrema.ui.components.rememberIsScrolledState
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BudgetsScreen(
    uiState: BudgetsUiState,
    onAddBudget: () -> Unit,
    onCreateBudgetForCategory: (Long, BigDecimal) -> Unit,
    onBudgetClick: (Long) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToCurrentMonth: () -> Unit,
    onSelectFilter: (BudgetHealthFilter) -> Unit,
    onSelectSortField: (BudgetSortField) -> Unit,
    onToggleSortDirection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val listState = rememberLazyListState()
    val emptyScrollState = rememberScrollState()
    val listScrolled by listState.rememberIsScrolledState()
    val emptyScrolled by emptyScrollState.rememberIsScrolledState()
    val isEmptyState = !uiState.isLoading && !uiState.hasBudgets
    val isScrolled = if (isEmptyState) emptyScrolled else listScrolled
    val locale = rememberAppLocale()

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ChremaTopAppBar(
                title = stringResource(R.string.budgets_title),
                isScrolled = isScrolled,
                actions = {
                    AnimatedVisibility(
                        visible = uiState.hasBudgets && !uiState.isViewingCurrentMonth,
                        enter = fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()) +
                            scaleIn(initialScale = 0.92f, animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()),
                        exit = fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()) +
                            scaleOut(targetScale = 0.92f, animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()),
                    ) {
                        FilledTonalButton(
                            onClick = onJumpToCurrentMonth,
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = spacing.compactButtonHorizontal, vertical = spacing.none),
                            modifier = Modifier
                                .padding(end = spacing.topBarActionEnd)
                                .height(36.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_calendar_today),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(spacing.compactGap))
                            Text(
                                text = stringResource(R.string.budgets_jump_to_current_month),
                                style = MaterialTheme.typography.labelLargeEmphasized,
                                maxLines = 1,
                            )
                        }
                    }
                },
            )

            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        LoadingIndicator()
                    }
                }

                isEmptyState -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(emptyScrollState)
                            .padding(
                                start = spacing.screenHorizontal,
                                end = spacing.screenHorizontal,
                                top = spacing.screenTop,
                                bottom = spacing.screenBottom,
                            ),
                        verticalArrangement = if (uiState.unbudgetedInsights.isEmpty()) {
                            Arrangement.Center
                        } else {
                            Arrangement.spacedBy(spacing.sectionGap)
                        },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        ChremaEmptyState(
                            iconRes = R.drawable.ic_budgets_outlined,
                            title = stringResource(R.string.budgets_empty_title),
                            description = stringResource(R.string.budgets_empty_subtitle),
                            primaryAction = ChremaEmptyStateAction(
                                label = stringResource(R.string.budgets_new_button),
                                onClick = onAddBudget,
                                iconRes = R.drawable.ic_add,
                            ),
                            colors = ChremaEmptyStateDefaults.colors(),
                            badgePolygons = ChremaEmptyStateDefaults.PrimaryPolygons,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (uiState.unbudgetedInsights.isNotEmpty()) {
                            UnbudgetedSpendingSection(
                                insights = uiState.unbudgetedInsights,
                                locale = locale,
                                onCreateBudget = onCreateBudgetForCategory,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(top = spacing.sm, bottom = spacing.fabScrollBottom),
                    ) {
                        item(key = "month_switcher", contentType = "month_stepper") {
                            ChremaMonthStepperHeader(
                                selectedMonth = uiState.selectedMonth,
                                monthLabelProvider = { month -> formatMonthHeader(month, locale) },
                                relativeLabelProvider = { month ->
                                    val delta = ChronoUnit.MONTHS.between(uiState.currentMonth, month)
                                    when {
                                        delta == 0L -> stringResource(R.string.budgets_month_current)
                                        delta == -1L -> stringResource(R.string.budgets_month_previous)
                                        delta == 1L -> stringResource(R.string.budgets_month_next)
                                        delta < -1L -> pluralStringResource(R.plurals.budgets_months_ago, (-delta).toInt(), (-delta).toInt())
                                        else -> pluralStringResource(R.plurals.budgets_months_ahead, delta.toInt(), delta.toInt())
                                    }
                                },
                                isCurrentMonth = { month -> month == uiState.currentMonth },
                                previousLabel = stringResource(R.string.budgets_previous_month),
                                nextLabel = stringResource(R.string.budgets_next_month),
                                onPreviousMonth = onPreviousMonth,
                                onNextMonth = onNextMonth,
                                modifier = Modifier.padding(
                                    start = spacing.screenHorizontal,
                                    end = spacing.screenHorizontal,
                                    bottom = spacing.sectionGap,
                                ),
                            )
                        }

                        uiState.overview?.let { overview ->
                            item(key = "budget_hero_overview", contentType = "hero_overview") {
                                BudgetHeroOverviewCard(
                                    overview = overview,
                                    locale = locale,
                                    modifier = Modifier.padding(
                                        start = spacing.screenHorizontal,
                                        end = spacing.screenHorizontal,
                                        bottom = spacing.sectionGap,
                                    ),
                                )
                            }
                        }

                        item(key = "health_filter", contentType = "filter_row") {
                            BudgetHealthFilterRow(
                                overview = uiState.overview,
                                selectedFilter = uiState.selectedFilter,
                                onSelectFilter = onSelectFilter,
                                modifier = Modifier.padding(bottom = spacing.sectionGap),
                            )
                        }

                        if (uiState.visibleBudgets.isEmpty()) {
                            item(key = "filter_empty", contentType = "empty_state") {
                                ChremaEmptyState(
                                    iconRes = R.drawable.ic_search,
                                    title = stringResource(R.string.budgets_filter_empty_title),
                                    description = stringResource(R.string.budgets_filter_empty_subtitle),
                                    primaryAction = ChremaEmptyStateAction(
                                        label = stringResource(R.string.budgets_filter_reset),
                                        onClick = { onSelectFilter(BudgetHealthFilter.ALL) },
                                    ),
                                    size = ChremaEmptyStateSize.Compact,
                                    colors = ChremaEmptyStateDefaults.tertiaryColors(),
                                    badgePolygons = ChremaEmptyStateDefaults.TertiaryPolygons,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            start = spacing.screenHorizontal,
                                            end = spacing.screenHorizontal,
                                            bottom = spacing.sectionGap,
                                        ),
                                )
                            }
                        } else {
                            item(key = "budgets_section_header", contentType = "section_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            start = spacing.screenHorizontal,
                                            end = spacing.screenHorizontal,
                                            bottom = spacing.sectionHeaderGap,
                                        ),
                                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(R.string.budgets_section_your_budgets),
                                        style = MaterialTheme.typography.titleMediumEmphasized,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(start = spacing.sectionHeaderInset),
                                    )
                                    ChremaSortSplitButton(
                                        selectedValue = uiState.sortField,
                                        defaultValue = BudgetSortField.PRIORITY,
                                        options = BudgetSortOptions,
                                        isAscending = uiState.sortDirection == BudgetSortDirection.ASCENDING,
                                        isDirectionReversed = uiState.sortDirection != uiState.sortField.defaultDirection,
                                        fieldContentDescription = stringResource(
                                            R.string.budgets_sort_field_description,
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

                            itemsIndexed(
                                items = uiState.visibleBudgets,
                                key = { _, item -> "budget_${item.budget.id}" },
                                contentType = { _, _ -> "budget_card" },
                            ) { index, item ->
                                val isLast = index == uiState.visibleBudgets.lastIndex
                                BudgetProgressCard(
                                    item = item,
                                    locale = locale,
                                    shape = ListItemDefaults.segmentedShapes(
                                        index = index,
                                        count = uiState.visibleBudgets.size,
                                    ).shape,
                                    onClick = { onBudgetClick(item.budget.id) },
                                    modifier = Modifier
                                        .animateItem()
                                        .padding(
                                            start = spacing.screenHorizontal,
                                            end = spacing.screenHorizontal,
                                            bottom = if (isLast && uiState.unbudgetedInsights.isNotEmpty()) {
                                                spacing.sectionGap
                                            } else if (isLast) {
                                                spacing.none
                                            } else {
                                                spacing.connectedCardGap
                                            },
                                        ),
                                )
                            }
                        }

                        if (uiState.unbudgetedInsights.isNotEmpty()) {
                            item(key = "unbudgeted_spending", contentType = "unbudgeted_section") {
                                UnbudgetedSpendingSection(
                                    insights = uiState.unbudgetedInsights,
                                    locale = locale,
                                    onCreateBudget = onCreateBudgetForCategory,
                                    modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                                )
                            }
                        }
                    }
                }
            }
        }

        SmallExtendedFloatingActionButton(
            onClick = onAddBudget,
            expanded = !isScrolled,
            icon = {
                Icon(painter = painterResource(R.drawable.ic_add), contentDescription = null)
            },
            text = { Text(text = stringResource(R.string.budgets_new_button)) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(spacing.fabMargin)
                .animateFloatingActionButton(
                    visible = !uiState.isLoading && uiState.hasBudgets,
                    alignment = Alignment.BottomEnd,
                ),
        )
    }
}
