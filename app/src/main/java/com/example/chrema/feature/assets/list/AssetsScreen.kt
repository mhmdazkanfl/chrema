package com.example.chrema.feature.assets.list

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
import com.example.chrema.data.local.entity.AssetCategory
import com.example.chrema.feature.assets.analytics.AssetSortDirection
import com.example.chrema.feature.assets.analytics.AssetSortField
import com.example.chrema.feature.assets.components.AssetAllocationCard
import com.example.chrema.feature.assets.components.AssetSortOptions
import com.example.chrema.feature.assets.components.directionDescriptionRes
import com.example.chrema.feature.assets.components.labelRes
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
fun AssetsScreen(
    uiState: AssetsUiState,
    onAddAsset: () -> Unit,
    onAssetClick: (Long) -> Unit,
    onToggleValuesVisibility: () -> Unit,
    onSelectCategory: (AssetCategory?) -> Unit,
    onSelectSortField: (AssetSortField) -> Unit,
    onToggleSortDirection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val listState = rememberLazyListState()
    val emptyScrollState = rememberScrollState()
    val listScrolled by listState.rememberIsScrolledState()
    val emptyScrolled by emptyScrollState.rememberIsScrolledState()
    val isEmptyState = !uiState.isLoading && !uiState.hasAssets
    val isScrolled = if (isEmptyState) emptyScrolled else listScrolled
    val locale = rememberAppLocale()

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ChremaTopAppBar(
                title = stringResource(R.string.assets_title),
                isScrolled = isScrolled,
                actions = {
                    if (uiState.hasAssets) {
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
                                        R.string.assets_hide_values
                                    } else {
                                        R.string.assets_show_values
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
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        ChremaEmptyState(
                            iconRes = R.drawable.ic_assets_outlined,
                            title = stringResource(R.string.assets_empty_title),
                            description = stringResource(R.string.assets_empty_subtitle),
                            primaryAction = ChremaEmptyStateAction(
                                label = stringResource(R.string.assets_add_button),
                                onClick = onAddAsset,
                                iconRes = R.drawable.ic_add,
                            ),
                            colors = ChremaEmptyStateDefaults.tertiaryColors(),
                            badgePolygons = ChremaEmptyStateDefaults.TertiaryPolygons,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(
                            top = spacing.screenTop,
                            bottom = spacing.fabScrollBottom,
                        ),
                    ) {
                        item(key = "assets_hero", contentType = "portfolio_hero") {
                            AssetsPortfolioHeroCard(
                                portfolio = uiState.portfolio,
                                isValuesVisible = uiState.isValuesVisible,
                                locale = locale,
                                modifier = Modifier
                                    .padding(
                                        start = spacing.screenHorizontal,
                                        end = spacing.screenHorizontal,
                                        bottom = spacing.sectionGap,
                                    ),
                            )
                        }

                        if (uiState.portfolio.allocations.isNotEmpty()) {
                            item(key = "assets_allocation", contentType = "allocation_card") {
                                AssetAllocationCard(
                                    allocations = uiState.portfolio.allocations,
                                    selectedCategory = uiState.selectedCategory,
                                    isValuesVisible = uiState.isValuesVisible,
                                    locale = locale,
                                    onSelectCategory = onSelectCategory,
                                    modifier = Modifier
                                        .padding(
                                            start = spacing.screenHorizontal,
                                            end = spacing.screenHorizontal,
                                            bottom = spacing.sectionGap,
                                        ),
                                )
                            }
                        }

                        if (uiState.portfolio.allocations.size > 1) {
                            item(key = "assets_category_filters", contentType = "filter_chips") {
                                AssetCategoryFilterRow(
                                    portfolio = uiState.portfolio,
                                    selectedCategory = uiState.selectedCategory,
                                    onSelectCategory = onSelectCategory,
                                    modifier = Modifier.padding(bottom = spacing.sectionGap),
                                )
                            }
                        }

                        item(key = "assets_list_header", contentType = "section_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = spacing.screenHorizontal,
                                        end = spacing.screenHorizontal,
                                        bottom = spacing.sectionHeaderGap,
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            ) {
                                Text(
                                    text = "${stringResource(R.string.assets_list_section_title)} · ${uiState.visibleAssets.size}",
                                    style = MaterialTheme.typography.titleMediumEmphasized.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = spacing.sectionHeaderInset),
                                )

                                ChremaSortSplitButton(
                                    selectedValue = uiState.sortField,
                                    defaultValue = AssetSortField.VALUE,
                                    options = AssetSortOptions,
                                    isAscending = uiState.sortDirection == AssetSortDirection.ASCENDING,
                                    isDirectionReversed = uiState.sortDirection != uiState.sortField.defaultDirection,
                                    fieldContentDescription = stringResource(
                                        R.string.assets_sort_field_description,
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

                        if (uiState.visibleAssets.isEmpty()) {
                            item(key = "assets_filtered_empty", contentType = "empty_state") {
                                ChremaEmptyState(
                                    iconRes = R.drawable.ic_assets_outlined,
                                    title = stringResource(R.string.assets_list_filtered_empty_title),
                                    description = stringResource(R.string.assets_list_filtered_empty_subtitle),
                                    primaryAction = ChremaEmptyStateAction(
                                        label = stringResource(R.string.assets_allocation_clear_filter),
                                        onClick = { onSelectCategory(null) },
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
                                items = uiState.visibleAssets,
                                key = { _, summary -> "asset_${summary.asset.id}" },
                                contentType = { _, _ -> "asset_row" },
                            ) { index, summary ->
                                AssetListRow(
                                    summary = summary,
                                    shapes = ListItemDefaults.segmentedShapes(
                                        index = index,
                                        count = uiState.visibleAssets.size,
                                    ),
                                    isValuesVisible = uiState.isValuesVisible,
                                    locale = locale,
                                    onClick = { onAssetClick(summary.asset.id) },
                                    modifier = Modifier
                                        .animateItem()
                                        .padding(
                                            start = spacing.screenHorizontal,
                                            end = spacing.screenHorizontal,
                                            bottom = if (index == uiState.visibleAssets.lastIndex) {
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
            onClick = onAddAsset,
            expanded = !isScrolled,
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = null,
                )
            },
            text = { Text(text = stringResource(R.string.assets_add_button)) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(spacing.fabMargin)
                .animateFloatingActionButton(
                    visible = !uiState.isLoading && uiState.hasAssets,
                    alignment = Alignment.BottomEnd,
                ),
        )
    }
}
