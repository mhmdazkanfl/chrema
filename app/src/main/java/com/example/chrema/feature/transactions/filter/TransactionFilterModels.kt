package com.example.chrema.feature.transactions.filter

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.example.chrema.R
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.ui.PeriodDateFilter
import com.example.chrema.ui.components.ChremaSortOption
import java.time.YearMonth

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

val TransactionSortOptions: List<ChremaSortOption<TransactionSortField>> =
    TransactionSortField.entries.map { field ->
        ChremaSortOption(
            value = field,
            labelRes = field.labelRes,
            descriptionRes = field.descriptionRes,
            iconRes = field.iconRes,
        )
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
            .filter { category -> category.type == selectedType }
            .map { category -> category.id }
            .toSet()
        selectedCategoryIds.filterTo(linkedSetOf()) { it in allowedIds }
    }
}
