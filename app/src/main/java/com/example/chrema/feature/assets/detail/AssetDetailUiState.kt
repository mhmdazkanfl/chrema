package com.example.chrema.feature.assets.detail

import androidx.compose.runtime.Immutable
import com.example.chrema.data.repository.AssetValuation
import com.example.chrema.feature.assets.analytics.AssetSummary
import com.example.chrema.feature.assets.analytics.PreparedValuationSeries
import java.math.BigDecimal
import java.time.LocalDate

@Immutable
data class AssetValuationHistoryItem(
    val valuation: AssetValuation,
    val deltaFromPrevious: BigDecimal?,
    val deltaPercent: Double?,
    val isInitial: Boolean,
)

@Immutable
data class AssetDetailUiState(
    val isLoading: Boolean = true,
    val summary: AssetSummary? = null,
    val valuationSeries: PreparedValuationSeries = PreparedValuationSeries(),
    val historyItems: List<AssetValuationHistoryItem> = emptyList(),
    val isValuationSheetOpen: Boolean = false,
    val valuationDate: LocalDate = LocalDate.now(),
    val valuationAmountError: Boolean = false,
    val isSavingValuation: Boolean = false,
    val isDeleteDialogOpen: Boolean = false,
    val isDeleting: Boolean = false,
    val isDeleted: Boolean = false,
) {
    val canDeleteHistoryEntry: Boolean
        get() = historyItems.size > 1
}
