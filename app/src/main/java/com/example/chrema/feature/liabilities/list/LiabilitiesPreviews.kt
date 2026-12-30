package com.example.chrema.feature.liabilities.list

import android.content.res.Configuration
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.chrema.data.local.entity.LiabilityCategory
import com.example.chrema.data.local.entity.LiabilityType
import com.example.chrema.data.repository.Liability
import com.example.chrema.feature.liabilities.analytics.LiabilitySortDirection
import com.example.chrema.feature.liabilities.analytics.LiabilitySortField
import com.example.chrema.feature.liabilities.analytics.calculateLiabilityPortfolioAnalytics
import com.example.chrema.feature.liabilities.analytics.sortLiabilitySummaries
import com.example.chrema.ui.theme.ChremaTheme
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId

private fun sampleLiabilitiesUiState(): LiabilitiesUiState {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.of(2026, 12, 30)
    val startMillis = today.minusYears(3).atStartOfDay(zone).toInstant().toEpochMilli()
    val updatedMillis = today.atStartOfDay(zone).toInstant().toEpochMilli()

    val liabilities = listOf(
        Liability(
            id = 1L,
            name = "Home Mortgage",
            category = LiabilityCategory.MORTGAGE,
            type = LiabilityType.INSTALLMENT,
            lender = "First Republic",
            currentBalance = BigDecimal("218500"),
            originalAmount = BigDecimal("280000"),
            creditLimit = null,
            interestRateApr = BigDecimal("5.75"),
            minimumPayment = BigDecimal("1650"),
            dueDayOfMonth = 1,
            startedAt = startMillis,
            targetPayoffAt = null,
            includeInNetWorth = true,
            note = "30-year fixed",
            updatedAt = updatedMillis,
            createdAt = startMillis,
        ),
        Liability(
            id = 2L,
            name = "Hybrid SUV Loan",
            category = LiabilityCategory.AUTO_LOAN,
            type = LiabilityType.INSTALLMENT,
            lender = "Credit Union",
            currentBalance = BigDecimal("12400"),
            originalAmount = BigDecimal("28000"),
            creditLimit = null,
            interestRateApr = BigDecimal("4.90"),
            minimumPayment = BigDecimal("520"),
            dueDayOfMonth = 15,
            startedAt = startMillis,
            targetPayoffAt = null,
            includeInNetWorth = true,
            note = "",
            updatedAt = updatedMillis,
            createdAt = startMillis,
        ),
        Liability(
            id = 3L,
            name = "Sapphire Rewards",
            category = LiabilityCategory.CREDIT_CARD,
            type = LiabilityType.REVOLVING,
            lender = "Chase",
            currentBalance = BigDecimal("2850"),
            originalAmount = null,
            creditLimit = BigDecimal("12000"),
            interestRateApr = BigDecimal("21.49"),
            minimumPayment = BigDecimal("95"),
            dueDayOfMonth = 3,
            startedAt = startMillis,
            targetPayoffAt = null,
            includeInNetWorth = true,
            note = "",
            updatedAt = updatedMillis,
            createdAt = startMillis,
        ),
        Liability(
            id = 4L,
            name = "Laptop 0% Plan",
            category = LiabilityCategory.BNPL,
            type = LiabilityType.INSTALLMENT,
            lender = "Store Finance",
            currentBalance = BigDecimal.ZERO,
            originalAmount = BigDecimal("1800"),
            creditLimit = null,
            interestRateApr = BigDecimal.ZERO,
            minimumPayment = null,
            dueDayOfMonth = null,
            startedAt = startMillis,
            targetPayoffAt = null,
            includeInNetWorth = true,
            note = "Paid early",
            updatedAt = updatedMillis,
            createdAt = startMillis,
        ),
    )

    val analytics = calculateLiabilityPortfolioAnalytics(liabilities = liabilities, today = today)
    return LiabilitiesUiState(
        isLoading = false,
        isValuesVisible = true,
        portfolio = analytics.portfolio,
        visibleLiabilities = sortLiabilitySummaries(
            items = analytics.summaries,
            field = LiabilitySortField.BALANCE,
            direction = LiabilitySortDirection.DESCENDING,
        ),
        availableCategories = liabilities.map { it.category }.distinct().sortedBy { it.ordinal },
    )
}

@Preview(name = "Liabilities - Populated Light", showBackground = true, heightDp = 1280)
@Preview(
    name = "Liabilities - Populated Dark",
    showBackground = true,
    heightDp = 1280,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun LiabilitiesScreenPopulatedPreview() {
    ChremaTheme {
        Surface {
            LiabilitiesScreen(
                uiState = sampleLiabilitiesUiState(),
                onAddLiability = {},
                onLiabilityClick = {},
                onToggleValuesVisibility = {},
                onSelectCategory = {},
                onSelectStatus = {},
                onClearFilters = {},
                onSelectStrategy = {},
                onSelectSortField = {},
                onToggleSortDirection = {},
            )
        }
    }
}

@Preview(name = "Liabilities - Empty Light", showBackground = true, heightDp = 760)
@Preview(
    name = "Liabilities - Empty Dark",
    showBackground = true,
    heightDp = 760,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun LiabilitiesScreenEmptyPreview() {
    ChremaTheme {
        Surface {
            LiabilitiesScreen(
                uiState = LiabilitiesUiState(isLoading = false),
                onAddLiability = {},
                onLiabilityClick = {},
                onToggleValuesVisibility = {},
                onSelectCategory = {},
                onSelectStatus = {},
                onClearFilters = {},
                onSelectStrategy = {},
                onSelectSortField = {},
                onToggleSortDirection = {},
            )
        }
    }
}
