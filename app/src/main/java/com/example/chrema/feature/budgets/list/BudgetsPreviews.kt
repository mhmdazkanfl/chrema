package com.example.chrema.feature.budgets.list

import android.content.res.Configuration
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.chrema.data.local.entity.BudgetPeriod
import com.example.chrema.data.repository.Budget
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.feature.budgets.analytics.BudgetCycleWindow
import com.example.chrema.feature.budgets.analytics.BudgetHealthStatus
import com.example.chrema.feature.budgets.analytics.BudgetProgressSummary
import com.example.chrema.feature.budgets.analytics.BudgetsOverviewSummary
import com.example.chrema.feature.budgets.analytics.UnbudgetedCategoryInsight
import com.example.chrema.ui.theme.ChremaTheme
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

@Preview(name = "Populated - Light", showBackground = true)
@Preview(
    name = "Populated - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun BudgetsScreenPopulatedPreview() {
    val today = LocalDate.of(2026, 12, 18)
    val month = YearMonth.of(2026, 12)
    val window = BudgetCycleWindow(
        startDate = month.atDay(1),
        endDate = month.atEndOfMonth(),
        totalDays = 31,
        elapsedDays = 18,
        remainingDays = 14,
        isCurrentCycle = true,
        isPastCycle = false,
        isFutureCycle = false,
    )
    val groceries = Budget(
        id = 1,
        name = "Groceries",
        amount = BigDecimal("450"),
        period = BudgetPeriod.MONTHLY,
        rolloverEnabled = true,
        alertThresholdPercent = 80,
        note = "",
        startDate = LocalDate.of(2026, 10, 1),
        createdAt = 0L,
        categories = listOf(TransactionCategory(1, "Groceries", TransactionType.EXPENSE)),
    )
    val dining = Budget(
        id = 2,
        name = "Food & Dining",
        amount = BigDecimal("250"),
        period = BudgetPeriod.MONTHLY,
        rolloverEnabled = false,
        alertThresholdPercent = 80,
        note = "",
        startDate = LocalDate.of(2026, 10, 1),
        createdAt = 0L,
        categories = listOf(TransactionCategory(2, "Food & Dining", TransactionType.EXPENSE)),
    )
    val items = listOf(
        BudgetProgressSummary(
            budget = dining,
            window = window,
            baseLimit = BigDecimal("250"),
            rolloverAmount = BigDecimal.ZERO,
            effectiveLimit = BigDecimal("250"),
            spent = BigDecimal("282.50"),
            remaining = BigDecimal("-32.50"),
            usageRatio = 1.13f,
            progressFraction = 1f,
            usagePercent = 113,
            dailySafeSpend = BigDecimal.ZERO,
            projectedSpend = BigDecimal("486.53"),
            projectedVariance = BigDecimal("-236.53"),
            status = BudgetHealthStatus.OVER_BUDGET,
            transactionCount = 8,
        ),
        BudgetProgressSummary(
            budget = groceries,
            window = window,
            baseLimit = BigDecimal("450"),
            rolloverAmount = BigDecimal("45"),
            effectiveLimit = BigDecimal("495"),
            spent = BigDecimal("265.00"),
            remaining = BigDecimal("230.00"),
            usageRatio = 0.535f,
            progressFraction = 0.535f,
            usagePercent = 54,
            dailySafeSpend = BigDecimal("16.42"),
            projectedSpend = BigDecimal("456.39"),
            projectedVariance = BigDecimal("38.61"),
            status = BudgetHealthStatus.ON_TRACK,
            transactionCount = 6,
        ),
    )

    ChremaTheme {
        Surface {
            BudgetsScreen(
                uiState = BudgetsUiState(
                    isLoading = false,
                    selectedMonth = month,
                    currentMonth = YearMonth.from(today),
                    overview = BudgetsOverviewSummary(
                        totalEffectiveLimit = BigDecimal("745"),
                        totalSpent = BigDecimal("547.50"),
                        totalRemaining = BigDecimal("197.50"),
                        usageRatio = 0.735f,
                        progressFraction = 0.735f,
                        usagePercent = 73,
                        timeProgressRatio = 0.58f,
                        dailySafeSpend = BigDecimal("14.10"),
                        projectedSpend = BigDecimal("942.92"),
                        projectedVariance = BigDecimal("-197.92"),
                        remainingDaysInMonth = 14,
                        isCurrentMonth = true,
                        isPastMonth = false,
                        isFutureMonth = false,
                        usesOverallCap = false,
                        activeBudgetCount = 2,
                        overBudgetCount = 1,
                        attentionCount = 0,
                        onTrackCount = 1,
                        overallStatus = BudgetHealthStatus.PACING_FAST,
                    ),
                    hasBudgets = true,
                    visibleBudgets = items,
                    unbudgetedInsights = listOf(
                        UnbudgetedCategoryInsight(
                            category = TransactionCategory(3, "Shopping", TransactionType.EXPENSE),
                            spent = BigDecimal("138.40"),
                            transactionCount = 3,
                            suggestedLimit = BigDecimal("160"),
                        ),
                    ),
                ),
                onAddBudget = {},
                onCreateBudgetForCategory = { _, _ -> },
                onBudgetClick = {},
                onPreviousMonth = {},
                onNextMonth = {},
                onJumpToCurrentMonth = {},
                onSelectFilter = {},
                onSelectSortField = {},
                onToggleSortDirection = {},
            )
        }
    }
}

@Preview(name = "Empty - Light", showBackground = true)
@Preview(
    name = "Empty - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun BudgetsScreenEmptyPreview() {
    ChremaTheme {
        Surface {
            BudgetsScreen(
                uiState = BudgetsUiState(isLoading = false),
                onAddBudget = {},
                onCreateBudgetForCategory = { _, _ -> },
                onBudgetClick = {},
                onPreviousMonth = {},
                onNextMonth = {},
                onJumpToCurrentMonth = {},
                onSelectFilter = {},
                onSelectSortField = {},
                onToggleSortDirection = {},
            )
        }
    }
}
