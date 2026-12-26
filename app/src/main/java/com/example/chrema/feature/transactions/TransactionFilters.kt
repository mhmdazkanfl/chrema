package com.example.chrema.feature.transactions

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilledTonalToggleButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.ui.PeriodDateFilter
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.time.YearMonth
import java.util.Locale

enum class TransactionSortDirection {
    DESCENDING,
    ASCENDING;

    fun toggled(): TransactionSortDirection = when (this) {
        DESCENDING -> ASCENDING
        ASCENDING -> DESCENDING
    }
}

enum class TransactionSortField(
    @param:StringRes val labelRes: Int,
    @param:StringRes val descriptionRes: Int,
    @param:DrawableRes val iconRes: Int,
    val defaultDirection: TransactionSortDirection,
) {
    DATE(
        labelRes = R.string.transactions_sort_by_date,
        descriptionRes = R.string.transactions_sort_by_date_desc,
        iconRes = R.drawable.ic_schedule,
        defaultDirection = TransactionSortDirection.DESCENDING,
    ),
    AMOUNT(
        labelRes = R.string.transactions_sort_by_amount,
        descriptionRes = R.string.transactions_sort_by_amount_desc,
        iconRes = R.drawable.ic_payments,
        defaultDirection = TransactionSortDirection.DESCENDING,
    ),
}

@Immutable
data class TransactionFilterState(
    val searchQuery: String = "",
    val selectedType: TransactionType? = null,
    val selectedAccountIds: Set<Long> = emptySet(),
    val selectedCategoryIds: Set<Long> = emptySet(),
    val dateFilter: PeriodDateFilter = PeriodDateFilter.Month(YearMonth.now()),
    val sortField: TransactionSortField = TransactionSortField.DATE,
    val sortDirection: TransactionSortDirection = TransactionSortDirection.DESCENDING,
) {
    val activeSheetFilterCount: Int
        get() = (if (selectedType != null) 1 else 0) +
            selectedAccountIds.size +
            selectedCategoryIds.size

    val isDefaultSort: Boolean
        get() = (sortField == TransactionSortField.DATE) &&
            (sortDirection == TransactionSortDirection.DESCENDING)

    val hasActiveSecondaryFilters: Boolean
        get() = searchQuery.isNotBlank() ||
            (selectedType != null) ||
            selectedAccountIds.isNotEmpty() ||
            selectedCategoryIds.isNotEmpty() ||
            !isDefaultSort
}

fun TransactionRecord.matchesSecondaryFilters(
    selectedType: TransactionType?,
    selectedAccountIds: Set<Long>,
    selectedCategoryIds: Set<Long>,
): Boolean {
    val matchesType = (selectedType == null) || (type == selectedType)
    val matchesAccount = selectedAccountIds.isEmpty() ||
        (account.id in selectedAccountIds) ||
        (destinationAccount?.id in selectedAccountIds)
    val matchesCategory = selectedCategoryIds.isEmpty() ||
        ((category != null) && (category.id in selectedCategoryIds))
    return matchesType && matchesAccount && matchesCategory
}

fun pruneCategoriesForType(
    selectedCategoryIds: Set<Long>,
    selectedType: TransactionType?,
    categories: List<TransactionCategory>,
): Set<Long> = when (selectedType) {
    null -> selectedCategoryIds
    TransactionType.TRANSFER -> emptySet()
    TransactionType.EXPENSE,
    TransactionType.INCOME,
    -> {
        val allowedIds = categories.asSequence()
            .filter { (_, _, type) -> type == selectedType }
            .map { (id) -> id }
            .toSet()
        selectedCategoryIds.filterTo(linkedSetOf()) { it in allowedIds }
    }
}

@Composable
fun TransactionTypeFilterBar(
    selectedType: TransactionType?,
    onSelectType: (TransactionType?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options: List<TransactionType?> = remember {
        listOf(
            null,
            TransactionType.EXPENSE,
            TransactionType.INCOME,
            TransactionType.TRANSFER,
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        options.forEachIndexed { index, type ->
            val isSelected = selectedType == type
            val shapes = when (index) {
                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }
            val checkedContainerColor = type?.let { transactionTypeContainerColor(it) }
                ?: MaterialTheme.colorScheme.primaryContainer
            val checkedContentColor = type?.let { transactionTypeOnContainerColor(it) }
                ?: MaterialTheme.colorScheme.onPrimaryContainer
            val labelText = type?.let { stringResource(it.labelRes()) }
                ?: stringResource(R.string.transactions_filter_all)
            val segmentWeight = when (type) {
                null -> 0.72f
                TransactionType.INCOME -> 1.04f
                TransactionType.EXPENSE -> 1.12f
                TransactionType.TRANSFER -> 1.12f
            }

            FilledTonalToggleButton(
                checked = isSelected,
                onCheckedChange = { checked ->
                    if (checked) {
                        onSelectType(type)
                    } else if (type != null) {
                        onSelectType(null)
                    }
                },
                buttonSize = ToggleButtonSize.ExtraSmall,
                shapes = shapes,
                colors = FilledTonalToggleButtonDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    checkedContainerColor = checkedContainerColor,
                    checkedContentColor = checkedContentColor,
                ),
                contentPadding = PaddingValues(
                    horizontal = ChremaThemeDefaults.spacing.compactGap,
                    vertical = ChremaThemeDefaults.spacing.none,
                ),
                modifier = Modifier.weight(segmentWeight),
            ) {
                Text(
                    text = labelText,
                    style = if (isSelected) {
                        MaterialTheme.typography.labelLargeEmphasized
                    } else {
                        MaterialTheme.typography.labelLarge
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionFilterSheet(
    filterState: TransactionFilterState,
    accounts: List<Account>,
    categories: List<TransactionCategory>,
    periodTransactions: List<TransactionRecord>,
    locale: Locale,
    onApplyFilters: (
        selectedType: TransactionType?,
        selectedAccountIds: Set<Long>,
        selectedCategoryIds: Set<Long>,
    ) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxHeight(),
    ) {
        TransactionFilterSheetContent(
            filterState = filterState,
            accounts = accounts,
            categories = categories,
            periodTransactions = periodTransactions,
            locale = locale,
            onApplyFilters = { type, accountIds, categoryIds ->
                onApplyFilters(type, accountIds, categoryIds)
                onDismissRequest()
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
internal fun TransactionFilterSheetContent(
    filterState: TransactionFilterState,
    accounts: List<Account>,
    categories: List<TransactionCategory>,
    periodTransactions: List<TransactionRecord>,
    locale: Locale,
    onApplyFilters: (
        selectedType: TransactionType?,
        selectedAccountIds: Set<Long>,
        selectedCategoryIds: Set<Long>,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    var draftType by remember(filterState) { mutableStateOf(filterState.selectedType) }
    var draftAccountIds by remember(filterState) { mutableStateOf(filterState.selectedAccountIds) }
    var draftCategoryIds by remember(filterState) { mutableStateOf(filterState.selectedCategoryIds) }

    val expenseCategories = remember(categories) {
        categories.filter { (_, _, type) -> type == TransactionType.EXPENSE }
    }
    val incomeCategories = remember(categories) {
        categories.filter { (_, _, type) -> type == TransactionType.INCOME }
    }

    val matchingCount = remember(periodTransactions, draftType, draftAccountIds, draftCategoryIds) {
        periodTransactions.count { tx ->
            tx.matchesSecondaryFilters(
                selectedType = draftType,
                selectedAccountIds = draftAccountIds,
                selectedCategoryIds = draftCategoryIds,
            )
        }
    }

    val hasDraftFilters = (draftType != null) ||
        draftAccountIds.isNotEmpty() ||
        draftCategoryIds.isNotEmpty()

    val scrollState = rememberScrollState()
    val topFadeAlpha by animateFloatAsState(
        targetValue = if (scrollState.canScrollBackward) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "filterSheetTopScrollFade",
    )
    val bottomFadeAlpha by animateFloatAsState(
        targetValue = if (scrollState.canScrollForward) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "filterSheetBottomScrollFade",
    )
    val spacing = ChremaThemeDefaults.spacing
    val sheetContainerColor = MaterialTheme.colorScheme.surfaceContainerLow

    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        // Sticky header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.sheetHorizontal)
                .padding(bottom = spacing.md)
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.transactions_filter_sheet_title),
                style = MaterialTheme.typography.titleLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )

            AnimatedVisibility(
                visible = hasDraftFilters,
                enter = fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
                exit = fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
            ) {
                TextButton(
                    onClick = {
                        draftType = null
                        draftAccountIds = emptySet()
                        draftCategoryIds = emptySet()
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(text = stringResource(R.string.transactions_filter_reset_action))
                }
            }
        }

        // Fixed-height scrollable body with edge fade indicators when more content can scroll
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = spacing.sheetHorizontal)
                    .padding(top = spacing.xs, bottom = spacing.sheetBottom),
                verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
            ) {
                // 1. Transaction type
                Column(verticalArrangement = Arrangement.spacedBy(spacing.cardHeaderGap)) {
                    FilterSectionHeader(
                        title = stringResource(R.string.transactions_filter_section_type),
                    )
                    TransactionTypeFilterBar(
                        selectedType = draftType,
                        onSelectType = { nextType ->
                            draftType = nextType
                            draftCategoryIds = pruneCategoriesForType(
                                selectedCategoryIds = draftCategoryIds,
                                selectedType = nextType,
                                categories = categories,
                            )
                        },
                    )
                }

                // 2. Accounts (multi-select)
                if (accounts.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.cardHeaderGap)) {
                        FilterSectionHeader(
                            title = stringResource(R.string.transactions_filter_section_accounts),
                            selectedCount = draftAccountIds.size,
                        )

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                        ) {
                            accounts.forEachIndexed { index, (id, _, name, _, balance) ->
                                val isSelected = id in draftAccountIds
                                val formattedBalance = remember(balance, locale) {
                                    formatCurrency(amount = balance, locale = locale)
                                }
                                AccountMultiSelectRow(
                                    name = name,
                                    formattedBalance = formattedBalance,
                                    isSelected = isSelected,
                                    shapes = ListItemDefaults.segmentedShapes(
                                        index = index,
                                        count = accounts.size,
                                    ),
                                    onToggle = {
                                        draftAccountIds = if (isSelected) {
                                            draftAccountIds - id
                                        } else {
                                            draftAccountIds + id
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                // 3. Categories (hidden for Transfers; contextual for Expense / Income)
                AnimatedVisibility(
                    visible = draftType != TransactionType.TRANSFER,
                    enter = expandVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) +
                        fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                    exit = shrinkVertically(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) +
                        fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.cardHeaderGap)) {
                        FilterSectionHeader(
                            title = stringResource(R.string.transactions_filter_section_categories),
                            selectedCount = draftCategoryIds.size,
                        )

                        val showExpenseGroup = ((draftType == null) || (draftType == TransactionType.EXPENSE)) &&
                            expenseCategories.isNotEmpty()
                        val showIncomeGroup = ((draftType == null) || (draftType == TransactionType.INCOME)) &&
                            incomeCategories.isNotEmpty()

                        if (!showExpenseGroup && !showIncomeGroup) {
                            Text(
                                text = stringResource(R.string.transactions_category_sheet_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            val extendedColors = ChremaThemeDefaults.extendedColors
                            val toggleCategory: (Long) -> Unit = { id ->
                                draftCategoryIds = if (id in draftCategoryIds) {
                                    draftCategoryIds - id
                                } else {
                                    draftCategoryIds + id
                                }
                            }

                            if (showExpenseGroup) {
                                CategoryChipGroup(
                                    title = if ((draftType == null) && showIncomeGroup) {
                                        stringResource(R.string.transactions_filter_expense)
                                    } else {
                                        null
                                    },
                                    categories = expenseCategories,
                                    selectedIds = draftCategoryIds,
                                    selectedContainerColor = extendedColors.expenseContainer,
                                    selectedContentColor = extendedColors.onExpenseContainer,
                                    onToggle = toggleCategory,
                                )
                            }

                            if (showIncomeGroup) {
                                CategoryChipGroup(
                                    title = if ((draftType == null) && showExpenseGroup) {
                                        stringResource(R.string.transactions_filter_income)
                                    } else {
                                        null
                                    },
                                    categories = incomeCategories,
                                    selectedIds = draftCategoryIds,
                                    selectedContainerColor = extendedColors.incomeContainer,
                                    selectedContentColor = extendedColors.onIncomeContainer,
                                    onToggle = toggleCategory,
                                )
                            }
                        }
                    }
                }
            }

            // Subtle top scroll fade when scrolled down
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(16.dp)
                    .graphicsLayer { alpha = topFadeAlpha }
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(sheetContainerColor, Color.Transparent),
                        ),
                    ),
            )

            // Bottom scroll fade above the apply button when more content is below
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(40.dp)
                    .graphicsLayer { alpha = bottomFadeAlpha }
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, sheetContainerColor),
                        ),
                    ),
            )
        }

        // Sticky footer with live result count CTA
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.sheetHorizontal)
                .padding(top = spacing.formFooterVertical, bottom = spacing.xxl),
        ) {
            val ctaText = if (matchingCount == 0) {
                stringResource(R.string.transactions_filter_show_no_results)
            } else {
                pluralStringResource(
                    R.plurals.transactions_filter_show_results,
                    matchingCount,
                    matchingCount,
                )
            }

            Button(
                onClick = { onApplyFilters(draftType, draftAccountIds, draftCategoryIds) },
                shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
            ) {
                Text(
                    text = ctaText,
                    style = MaterialTheme.typography.titleSmallEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                )
            }
        }
    }
}

@Composable
private fun FilterSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    selectedCount: Int = 0,
) {
    val spacing = ChremaThemeDefaults.spacing
    Row(
        modifier = modifier.heightIn(min = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (selectedCount > 0) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = stringResource(R.string.transactions_filter_selected_count, selectedCount),
                    style = MaterialTheme.typography.labelSmallEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(spacing.badgeContentPadding),
                )
            }
        }
    }
}

@Composable
private fun AccountMultiSelectRow(
    name: String,
    formattedBalance: String,
    isSelected: Boolean,
    shapes: ListItemShapes,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SegmentedListItem(
        checked = isSelected,
        onCheckedChange = { onToggle() },
        shapes = shapes,
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedLeadingContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedTrailingContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedSupportingContentColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(
                alpha = 0.8f,
            ),
        ),
        contentPadding = ChremaThemeDefaults.spacing.listItemContentPadding,
        leadingContent = {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(
                            if (isSelected) {
                                R.drawable.ic_accounts_filled
                            } else {
                                R.drawable.ic_accounts_outlined
                            },
                        ),
                        contentDescription = null,
                        tint = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        },
        supportingContent = {
            Text(
                text = formattedBalance,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            SelectionCheckIndicator(isSelected = isSelected)
        },
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.titleSmallEmphasized,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SelectionCheckIndicator(
    isSelected: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.size(22.dp),
        shape = CircleShape,
        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
        border = if (isSelected) {
            null
        } else {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
        },
    ) {
        if (isSelected) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun CategoryChipGroup(
    title: String?,
    categories: List<TransactionCategory>,
    selectedIds: Set<Long>,
    selectedContainerColor: Color,
    selectedContentColor: Color,
    onToggle: (Long) -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.sectionHeaderGap)) {
        title?.let { heading ->
            Text(
                text = heading,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
            verticalArrangement = Arrangement.spacedBy(spacing.compactGap),
        ) {
            categories.forEach { (id, name) ->
                val isSelected = id in selectedIds
                FilterChip(
                    selected = isSelected,
                    onClick = { onToggle(id) },
                    shapes = FilterChipDefaults.shapes(),
                    border = null,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedContainerColor = selectedContainerColor,
                        selectedLabelColor = selectedContentColor,
                        selectedLeadingIconColor = selectedContentColor,
                    ),
                    leadingIcon = if (isSelected) {
                        {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    } else {
                        null
                    },
                    label = {
                        Text(
                            text = name,
                            style = if (isSelected) {
                                MaterialTheme.typography.labelLargeEmphasized
                            } else {
                                MaterialTheme.typography.labelLarge
                            },
                        )
                    },
                )
            }
        }
    }
}

@Preview(name = "Filter Sheet - Light", showBackground = true, heightDp = 640)
@Preview(
    name = "Filter Sheet - Dark",
    showBackground = true,
    heightDp = 640,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun TransactionFilterSheetPreview() {
    ChremaTheme {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxSize(),
        ) {
            TransactionFilterSheetContent(
                filterState = TransactionFilterState(
                    selectedType = TransactionType.EXPENSE,
                    selectedAccountIds = setOf(1L),
                    selectedCategoryIds = setOf(1L, 3L),
                ),
                accounts = listOf(
                    Account(1, null, "Main Checking", "", BigDecimal("5250.50")),
                    Account(2, null, "Savings", "", BigDecimal("9200.00")),
                    Account(3, null, "Credit Card", "", BigDecimal("-420.00")),
                    Account(4, null, "Cash Wallet", "", BigDecimal("180.00")),
                ),
                categories = listOf(
                    TransactionCategory(1, "Food & Dining", TransactionType.EXPENSE),
                    TransactionCategory(2, "Groceries", TransactionType.EXPENSE),
                    TransactionCategory(3, "Transport", TransactionType.EXPENSE),
                    TransactionCategory(4, "Subscriptions", TransactionType.EXPENSE),
                    TransactionCategory(5, "Utilities", TransactionType.EXPENSE),
                    TransactionCategory(6, "Health", TransactionType.EXPENSE),
                    TransactionCategory(7, "Entertainment", TransactionType.EXPENSE),
                    TransactionCategory(8, "Salary", TransactionType.INCOME),
                ),
                periodTransactions = emptyList(),
                locale = Locale.US,
                onApplyFilters = { _, _, _ -> },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = ChremaThemeDefaults.spacing.screenTop),
            )
        }
    }
}
