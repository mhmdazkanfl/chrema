package com.example.chrema.feature.debts.list

import android.content.res.Configuration
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.chrema.data.local.entity.DebtCategory
import com.example.chrema.data.local.entity.DebtDirection
import com.example.chrema.data.local.entity.DebtStatus
import com.example.chrema.data.repository.DebtRecord
import com.example.chrema.feature.debts.analytics.DebtStatusFilter
import com.example.chrema.feature.debts.analytics.calculateDebtsPortfolioAnalytics
import com.example.chrema.ui.theme.ChremaTheme
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneOffset

private val PREVIEW_TODAY: LocalDate = LocalDate.of(2026, 12, 30)

private fun LocalDate.toPreviewEpochMillis(): Long =
    atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun sampleDebts(): List<DebtRecord> = listOf(
    DebtRecord(
        id = 1L,
        direction = DebtDirection.RECEIVABLE,
        counterpartyName = "Alex Rivera",
        title = "Tokyo Flight Split",
        category = DebtCategory.SHARED_EXPENSE,
        originalAmount = BigDecimal("640.00"),
        remainingAmount = BigDecimal("320.00"),
        status = DebtStatus.OPEN,
        occurredAt = PREVIEW_TODAY.minusDays(20).toPreviewEpochMillis(),
        dueAt = PREVIEW_TODAY.minusDays(3).toPreviewEpochMillis(),
        includeInNetWorth = true,
        note = "Second half after bonus",
        settledAt = null,
        updatedAt = PREVIEW_TODAY.minusDays(5).toPreviewEpochMillis(),
        createdAt = PREVIEW_TODAY.minusDays(20).toPreviewEpochMillis(),
    ),
    DebtRecord(
        id = 2L,
        direction = DebtDirection.PAYABLE,
        counterpartyName = "Maya Chen",
        title = "Ski Cabin Booking",
        category = DebtCategory.SHARED_EXPENSE,
        originalAmount = BigDecimal("215.00"),
        remainingAmount = BigDecimal("215.00"),
        status = DebtStatus.OPEN,
        occurredAt = PREVIEW_TODAY.minusDays(4).toPreviewEpochMillis(),
        dueAt = PREVIEW_TODAY.plusDays(2).toPreviewEpochMillis(),
        includeInNetWorth = true,
        note = "",
        settledAt = null,
        updatedAt = PREVIEW_TODAY.minusDays(4).toPreviewEpochMillis(),
        createdAt = PREVIEW_TODAY.minusDays(4).toPreviewEpochMillis(),
    ),
    DebtRecord(
        id = 3L,
        direction = DebtDirection.RECEIVABLE,
        counterpartyName = "Studio North",
        title = "Software License Reimbursement",
        category = DebtCategory.WORK_REIMBURSEMENT,
        originalAmount = BigDecimal("180.00"),
        remainingAmount = BigDecimal("180.00"),
        status = DebtStatus.OPEN,
        occurredAt = PREVIEW_TODAY.minusDays(10).toPreviewEpochMillis(),
        dueAt = PREVIEW_TODAY.plusDays(12).toPreviewEpochMillis(),
        includeInNetWorth = true,
        note = "Invoice #204",
        settledAt = null,
        updatedAt = PREVIEW_TODAY.minusDays(10).toPreviewEpochMillis(),
        createdAt = PREVIEW_TODAY.minusDays(10).toPreviewEpochMillis(),
    ),
    DebtRecord(
        id = 4L,
        direction = DebtDirection.PAYABLE,
        counterpartyName = "Studio North",
        title = "Shared Coworking Desk",
        category = DebtCategory.BUSINESS,
        originalAmount = BigDecimal("180.00"),
        remainingAmount = BigDecimal("180.00"),
        status = DebtStatus.OPEN,
        occurredAt = PREVIEW_TODAY.minusDays(8).toPreviewEpochMillis(),
        dueAt = null,
        includeInNetWorth = true,
        note = "",
        settledAt = null,
        updatedAt = PREVIEW_TODAY.minusDays(8).toPreviewEpochMillis(),
        createdAt = PREVIEW_TODAY.minusDays(8).toPreviewEpochMillis(),
    ),
    DebtRecord(
        id = 5L,
        direction = DebtDirection.RECEIVABLE,
        counterpartyName = "Alex Rivera",
        title = "Dinner at Osteria",
        category = DebtCategory.SHARED_EXPENSE,
        originalAmount = BigDecimal("85.00"),
        remainingAmount = BigDecimal.ZERO,
        status = DebtStatus.SETTLED,
        occurredAt = PREVIEW_TODAY.minusDays(32).toPreviewEpochMillis(),
        dueAt = null,
        includeInNetWorth = true,
        note = "",
        settledAt = PREVIEW_TODAY.minusDays(28).toPreviewEpochMillis(),
        updatedAt = PREVIEW_TODAY.minusDays(28).toPreviewEpochMillis(),
        createdAt = PREVIEW_TODAY.minusDays(32).toPreviewEpochMillis(),
    ),
)

@Preview(name = "Debts Populated Light", showBackground = true, heightDp = 1200)
@Preview(
    name = "Debts Populated Dark",
    showBackground = true,
    heightDp = 1200,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun DebtsScreenPopulatedPreview() {
    val analytics = calculateDebtsPortfolioAnalytics(
        debts = sampleDebts(),
        today = PREVIEW_TODAY,
        zoneId = ZoneOffset.UTC,
    )
    ChremaTheme {
        Surface {
            DebtsScreen(
                uiState = DebtsUiState(
                    isLoading = false,
                    portfolio = analytics.portfolio,
                    visibleDebts = analytics.summaries.filter { it.isOpen },
                    selectedStatus = DebtStatusFilter.OPEN,
                    selectedPersonKey = "studio north",
                ),
                onAddDebt = {},
                onDebtClick = {},
                onToggleValuesVisibility = {},
                onSelectDirection = {},
                onSelectStatus = {},
                onSelectPerson = {},
                onClearFilters = {},
                onSelectSortField = {},
                onToggleSortDirection = {},
            )
        }
    }
}

@Preview(name = "Debts Empty Light", showSystemUi = true)
@Composable
private fun DebtsScreenEmptyPreview() {
    ChremaTheme {
        Surface {
            DebtsScreen(
                uiState = DebtsUiState(isLoading = false),
                onAddDebt = {},
                onDebtClick = {},
                onToggleValuesVisibility = {},
                onSelectDirection = {},
                onSelectStatus = {},
                onSelectPerson = {},
                onClearFilters = {},
                onSelectSortField = {},
                onToggleSortDirection = {},
            )
        }
    }
}
