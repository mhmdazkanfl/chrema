package com.example.chrema.feature.liabilities.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.example.chrema.R
import com.example.chrema.core.format.rememberAppLocale
import com.example.chrema.data.local.entity.LiabilityCategory
import com.example.chrema.feature.liabilities.analytics.LiabilitySortDirection
import com.example.chrema.feature.liabilities.analytics.LiabilitySortField
import com.example.chrema.feature.liabilities.analytics.LiabilityStatusFilter
import com.example.chrema.feature.liabilities.analytics.PayoffStrategyMode
import com.example.chrema.feature.liabilities.components.LiabilityAllocationCard
import com.example.chrema.feature.liabilities.components.LiabilityPayoffInsightCard
import com.example.chrema.feature.liabilities.components.LiabilitySortOptions
import com.example.chrema.feature.liabilities.components.directionDescriptionRes
import com.example.chrema.feature.liabilities.components.labelRes
import com.example.chrema.ui.ChremaEmptyState
import com.example.chrema.ui.ChremaEmptyStateAction
import com.example.chrema.ui.ChremaEmptyStateActionStyle
import com.example.chrema.ui.ChremaEmptyStateDefaults
import com.example.chrema.ui.ChremaEmptyStateSize
import com.example.chrema.ui.ChremaTopAppBar
import com.example.chrema.ui.components.ChremaSortSplitButton
import com.example.chrema.ui.components.rememberIsScrolledState
import com.example.chrema.ui.theme.ChremaThemeDefaults

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LiabilitiesScreen(
    uiState: LiabilitiesUiState,
    onAddLiability: () -> Unit,
    onLiabilityClick: (Long) -> Unit,
    onToggleValuesVisibility: () -> Unit,
    onSelectCategory: (LiabilityCategory?) -> Unit,
    onSelectStatus: (LiabilityStatusFilter) -> Unit,
    onClearFilters: () -> Unit,
    onSelectStrategy: (PayoffStrategyMode) -> Unit,
    onSelectSortField: (LiabilitySortField) -> Unit,
    onToggleSortDirection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val listState = rememberLazyListState()
    val emptyScrollState = rememberScrollState()
    val listScrolled by listState.rememberIsScrolledState()
    val emptyScrolled by emptyScrollState.rememberIsScrolledState()
    val isEmptyState = !uiState.isLoading && !uiState.hasLiabilities
    val isScrolled = if (isEmptyState) emptyScrolled else listScrolled
    val locale = rememberAppLocale()

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ChremaTopAppBar(
                title = stringResource(R.string.liabilities_title),
                isScrolled = isScrolled,
                actions = {
                    if (uiState.hasLiabilities) {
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
                                        R.string.liabilities_hide_values
                                    } else {
                                        R.string.liabilities_show_values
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

                !uiState.hasLiabilities -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(emptyScrollState)
                            .padding(
                                horizontal = spacing.screenHorizontal,
                                vertical = spacing.screenTop,
                            ),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        ChremaEmptyState(
                            iconRes = R.drawable.ic_liabilities_outlined,
                            title = stringResource(R.string.liabilities_empty_title),
                            description = stringResource(R.string.liabilities_empty_subtitle),
                            primaryAction = ChremaEmptyStateAction(
                                label = stringResource(R.string.liabilities_add_button),
                                onClick = onAddLiability,
                                iconRes = R.drawable.ic_add,
                            ),
                            size = ChremaEmptyStateSize.Standard,
                            colors = ChremaEmptyStateDefaults.secondaryColors(),
                            badgePolygons = ChremaEmptyStateDefaults.SecondaryPolygons,
                            primaryActionStyle = ChremaEmptyStateActionStyle.Filled,
                        )
                    }
                }

                else -> {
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
                        item(key = "liabilities_hero", contentType = "liabilities_hero") {
                            LiabilitiesPortfolioHeroCard(
                                portfolio = uiState.portfolio,
                                isValuesVisible = uiState.isValuesVisible,
                                locale = locale,
                                modifier = Modifier.padding(
                                    start = spacing.screenHorizontal,
                                    end = spacing.screenHorizontal,
                                    bottom = spacing.sectionGap,
                                ),
                            )
                        }

                        if ((uiState.portfolio.nextDue != null) || (uiState.portfolio.strategyInsight != null)) {
                            item(key = "liabilities_strategy", contentType = "liabilities_strategy") {
                                LiabilityPayoffInsightCard(
                                    nextDue = uiState.portfolio.nextDue,
                                    strategyInsight = uiState.portfolio.strategyInsight,
                                    selectedStrategy = uiState.selectedStrategy,
                                    isValuesVisible = uiState.isValuesVisible,
                                    locale = locale,
                                    onSelectStrategy = onSelectStrategy,
                                    onLiabilityClick = onLiabilityClick,
                                    modifier = Modifier.padding(
                                        start = spacing.screenHorizontal,
                                        end = spacing.screenHorizontal,
                                        bottom = spacing.sectionGap,
                                    ),
                                )
                            }
                        }

                        if (uiState.portfolio.allocations.size > 1) {
                            item(key = "liabilities_allocation", contentType = "liabilities_allocation") {
                                LiabilityAllocationCard(
                                    allocations = uiState.portfolio.allocations,
                                    selectedCategory = uiState.selectedCategory,
                                    isValuesVisible = uiState.isValuesVisible,
                                    locale = locale,
                                    onSelectCategory = onSelectCategory,
                                    modifier = Modifier.padding(
                                        start = spacing.screenHorizontal,
                                        end = spacing.screenHorizontal,
                                        bottom = spacing.sectionGap,
                                    ),
                                )
                            }
                        }

                        if ((uiState.availableCategories.size > 1) || (uiState.portfolio.paidOffCount > 0)) {
                            item(key = "liabilities_filters", contentType = "liabilities_filters") {
                                LiabilityFilterChipRow(
                                    categories = uiState.availableCategories,
                                    selectedCategory = uiState.selectedCategory,
                                    selectedStatus = uiState.selectedStatus,
                                    hasPaidOff = uiState.portfolio.paidOffCount > 0,
                                    onSelectCategory = onSelectCategory,
                                    onSelectStatus = onSelectStatus,
                                    modifier = Modifier.padding(bottom = spacing.md),
                                )
                            }
                        }

                        item(key = "liabilities_list_header", contentType = "section_header") {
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
                                    text = stringResource(R.string.liabilities_list_section_title),
                                    style = MaterialTheme.typography.titleMediumEmphasized,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )

                                ChremaSortSplitButton(
                                    selectedValue = uiState.sortField,
                                    defaultValue = LiabilitySortField.BALANCE,
                                    options = LiabilitySortOptions,
                                    isAscending = uiState.sortDirection == LiabilitySortDirection.ASCENDING,
                                    isDirectionReversed = uiState.sortDirection != uiState.sortField.defaultDirection,
                                    fieldContentDescription = stringResource(
                                        R.string.liabilities_sort_field_description,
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

                        if (uiState.visibleLiabilities.isEmpty()) {
                            item(key = "liabilities_filtered_empty", contentType = "empty_state") {
                                ChremaEmptyState(
                                    iconRes = R.drawable.ic_liabilities_outlined,
                                    title = stringResource(R.string.liabilities_list_filtered_empty_title),
                                    description = stringResource(R.string.liabilities_list_filtered_empty_subtitle),
                                    primaryAction = ChremaEmptyStateAction(
                                        label = stringResource(R.string.liabilities_allocation_clear_filter),
                                        onClick = onClearFilters,
                                    ),
                                    size = ChremaEmptyStateSize.Compact,
                                    colors = ChremaEmptyStateDefaults.tertiaryColors(),
                                    badgePolygons = ChremaEmptyStateDefaults.TertiaryPolygons,
                                    primaryActionStyle = ChremaEmptyStateActionStyle.Tonal,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(spacing.screenHorizontalPadding),
                                )
                            }
                        } else {
                            itemsIndexed(
                                items = uiState.visibleLiabilities,
                                key = { _, summary -> "liability_${summary.liability.id}" },
                                contentType = { _, _ -> "liability_row" },
                            ) { index, summary ->
                                LiabilityListRow(
                                    summary = summary,
                                    shapes = ListItemDefaults.segmentedShapes(
                                        index = index,
                                        count = uiState.visibleLiabilities.size,
                                    ),
                                    isValuesVisible = uiState.isValuesVisible,
                                    locale = locale,
                                    onClick = { onLiabilityClick(summary.liability.id) },
                                    modifier = Modifier
                                        .animateItem()
                                        .padding(
                                            start = spacing.screenHorizontal,
                                            end = spacing.screenHorizontal,
                                            bottom = if (index == uiState.visibleLiabilities.lastIndex) {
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
            onClick = onAddLiability,
            expanded = !isScrolled,
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = null,
                )
            },
            text = { Text(text = stringResource(R.string.liabilities_add_button)) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(spacing.fabMargin)
                .animateFloatingActionButton(
                    visible = !uiState.isLoading && uiState.hasLiabilities,
                    alignment = Alignment.BottomEnd,
                ),
        )
    }
}
