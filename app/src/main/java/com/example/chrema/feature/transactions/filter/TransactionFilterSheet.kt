package com.example.chrema.feature.transactions.filter

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.util.Locale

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
    // Initialize draft once when sheet opens so background Room updates never wipe user edits.
    var draftType by remember { mutableStateOf(filterState.selectedType) }
    var draftAccountIds by remember { mutableStateOf(filterState.selectedAccountIds) }
    var draftCategoryIds by remember { mutableStateOf(filterState.selectedCategoryIds) }

    val expenseCategories = remember(categories) {
        categories.filter { category -> category.type == TransactionType.EXPENSE }
    }
    val incomeCategories = remember(categories) {
        categories.filter { category -> category.type == TransactionType.INCOME }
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
    val topFadeAlpha = animateFloatAsState(
        targetValue = if (scrollState.canScrollBackward) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "filterSheetTopScrollFade",
    )
    val bottomFadeAlpha = animateFloatAsState(
        targetValue = if (scrollState.canScrollForward) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "filterSheetBottomScrollFade",
    )
    val spacing = ChremaThemeDefaults.spacing
    val sheetContainerColor = MaterialTheme.colorScheme.surfaceContainerLow

    Column(modifier = modifier.fillMaxWidth()) {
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
                Column(verticalArrangement = Arrangement.spacedBy(spacing.cardHeaderGap)) {
                    FilterSectionHeader(title = stringResource(R.string.transactions_filter_section_type))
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
                            accounts.forEachIndexed { index, account ->
                                val isSelected = account.id in draftAccountIds
                                val formattedBalance = remember(account.balance, locale) {
                                    formatCurrency(amount = account.balance, locale = locale)
                                }
                                AccountMultiSelectRow(
                                    name = account.name,
                                    formattedBalance = formattedBalance,
                                    isSelected = isSelected,
                                    shapes = ListItemDefaults.segmentedShapes(
                                        index = index,
                                        count = accounts.size,
                                    ),
                                    onToggle = {
                                        draftAccountIds = if (isSelected) {
                                            draftAccountIds - account.id
                                        } else {
                                            draftAccountIds + account.id
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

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
                                    onToggle = toggleCategory,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(16.dp)
                    .graphicsLayer { alpha = topFadeAlpha.value }
                    .drawWithCache {
                        val brush = Brush.verticalGradient(
                            colors = listOf(sheetContainerColor, Color.Transparent),
                        )
                        onDrawBehind { drawRect(brush = brush) }
                    },
            )
            Spacer(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(40.dp)
                    .graphicsLayer { alpha = bottomFadeAlpha.value }
                    .drawWithCache {
                        val brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, sheetContainerColor),
                        )
                        onDrawBehind { drawRect(brush = brush) }
                    },
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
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
                    .heightIn(min = ButtonDefaults.MediumContainerHeight),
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
