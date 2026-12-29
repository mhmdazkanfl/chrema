package com.example.chrema.feature.assets.detail

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.chrema.SHARING_STOP_TIMEOUT_MILLIS
import com.example.chrema.chremaViewModelFactory
import com.example.chrema.core.format.LocaleCurrencyFormatSpec
import com.example.chrema.core.format.parseCurrencyInput
import com.example.chrema.core.format.toCurrencyInputString
import com.example.chrema.data.repository.Asset
import com.example.chrema.data.repository.AssetsRepository
import com.example.chrema.feature.assets.analytics.PreparedValuationSeries
import com.example.chrema.feature.assets.analytics.buildAssetSummary
import com.example.chrema.feature.assets.analytics.calculatePercentChange
import com.example.chrema.feature.assets.analytics.prepareValuationSeries
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

private data class AssetDetailDialogState(
    val isValuationSheetOpen: Boolean = false,
    val valuationDate: LocalDate = LocalDate.now(),
    val valuationAmountError: Boolean = false,
    val isSavingValuation: Boolean = false,
    val isDeleteDialogOpen: Boolean = false,
    val isDeleting: Boolean = false,
    val isDeleted: Boolean = false,
)

class AssetDetailViewModel(
    private val assetId: Long,
    private val assetsRepository: AssetsRepository,
) : ViewModel() {

    val valuationAmountState: TextFieldState = TextFieldState()
    val valuationNoteState: TextFieldState = TextFieldState()

    private val dialogState = MutableStateFlow(AssetDetailDialogState())

    private val computedFlow = combine(
        assetsRepository.observeAsset(assetId),
        assetsRepository.observeAssets(),
    ) { asset, allAssets ->
        if (asset == null) {
            null
        } else {
            val totalPortfolio = allAssets.fold(BigDecimal.ZERO) { acc, item ->
                acc.add(item.currentValue.coerceAtLeast(BigDecimal.ZERO))
            }
            val zoneId = ZoneId.systemDefault()
            val today = LocalDate.now(zoneId)
            val summary = buildAssetSummary(
                asset = asset,
                totalPortfolioValue = totalPortfolio,
                today = today,
                zoneId = zoneId,
            )
            val series = prepareValuationSeries(asset = asset, zoneId = zoneId)
            val historyItems = buildValuationHistoryItems(asset)
            Triple(summary, series, historyItems)
        }
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<AssetDetailUiState> = combine(
        computedFlow,
        dialogState,
    ) { computed, dialog ->
        AssetDetailUiState(
            isLoading = false,
            summary = computed?.first,
            valuationSeries = computed?.second ?: PreparedValuationSeries(),
            historyItems = computed?.third ?: emptyList(),
            isValuationSheetOpen = dialog.isValuationSheetOpen,
            valuationDate = dialog.valuationDate,
            valuationAmountError = dialog.valuationAmountError,
            isSavingValuation = dialog.isSavingValuation,
            isDeleteDialogOpen = dialog.isDeleteDialogOpen,
            isDeleting = dialog.isDeleting,
            isDeleted = dialog.isDeleted,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SHARING_STOP_TIMEOUT_MILLIS),
        initialValue = AssetDetailUiState(isLoading = true),
    )

    fun onOpenValuationSheet() {
        val currentValue = uiState.value.summary?.asset?.currentValue ?: BigDecimal.ZERO
        val spec = LocaleCurrencyFormatSpec.forLocale(Locale.getDefault())
        valuationAmountState.setTextAndPlaceCursorAtEnd(currentValue.toCurrencyInputString(spec))
        valuationNoteState.setTextAndPlaceCursorAtEnd("")
        dialogState.update {
            it.copy(
                isValuationSheetOpen = true,
                valuationDate = LocalDate.now(),
                valuationAmountError = false,
            )
        }
    }

    fun onDismissValuationSheet() {
        if (dialogState.value.isSavingValuation) return
        dialogState.update {
            it.copy(
                isValuationSheetOpen = false,
                valuationAmountError = false,
            )
        }
    }

    fun onValuationDateSelected(date: LocalDate) {
        dialogState.update { it.copy(valuationDate = date) }
    }

    fun onApplyQuickValuationMultiplier(multiplier: BigDecimal) {
        val base = parseCurrencyInput(valuationAmountState.text.toString())
            ?: uiState.value.summary?.asset?.currentValue
            ?: return
        val adjusted = base.multiply(multiplier)
            .setScale(2, RoundingMode.HALF_UP)
            .coerceAtLeast(BigDecimal.ZERO)
        val spec = LocaleCurrencyFormatSpec.forLocale(Locale.getDefault())
        valuationAmountState.setTextAndPlaceCursorAtEnd(adjusted.toCurrencyInputString(spec))
        dialogState.update { it.copy(valuationAmountError = false) }
    }

    fun onConfirmValuationUpdate() {
        if (dialogState.value.isSavingValuation) return
        val parsed = parseCurrencyInput(valuationAmountState.text.toString())
        if ((parsed == null) || (parsed < BigDecimal.ZERO)) {
            dialogState.update { it.copy(valuationAmountError = true) }
            return
        }

        val zoneId = ZoneId.systemDefault()
        val chosenDate = dialogState.value.valuationDate
        val today = LocalDate.now(zoneId)
        val recordedAt = if (chosenDate == today) {
            System.currentTimeMillis()
        } else {
            chosenDate.atTime(LocalTime.NOON).atZone(zoneId).toInstant().toEpochMilli()
        }
        val note = valuationNoteState.text.toString().trim()

        dialogState.update { it.copy(isSavingValuation = true, valuationAmountError = false) }
        viewModelScope.launch {
            assetsRepository.recordValuation(
                assetId = assetId,
                value = parsed,
                recordedAt = recordedAt,
                note = note,
            )
            dialogState.update {
                it.copy(
                    isSavingValuation = false,
                    isValuationSheetOpen = false,
                )
            }
        }
    }

    fun onDeleteValuationEntry(valuationId: Long) {
        viewModelScope.launch {
            assetsRepository.deleteValuation(assetId = assetId, valuationId = valuationId)
        }
    }

    fun onToggleIncludeInNetWorth(include: Boolean) {
        viewModelScope.launch {
            assetsRepository.setIncludeInNetWorth(assetId = assetId, includeInNetWorth = include)
        }
    }

    fun onOpenDeleteDialog() {
        dialogState.update { it.copy(isDeleteDialogOpen = true) }
    }

    fun onDismissDeleteDialog() {
        if (dialogState.value.isDeleting) return
        dialogState.update { it.copy(isDeleteDialogOpen = false) }
    }

    fun onConfirmDelete() {
        if (dialogState.value.isDeleting) return
        dialogState.update { it.copy(isDeleting = true) }
        viewModelScope.launch {
            assetsRepository.deleteAsset(assetId)
            dialogState.update {
                it.copy(
                    isDeleting = false,
                    isDeleteDialogOpen = false,
                    isDeleted = true,
                )
            }
        }
    }

    companion object {
        fun factory(assetId: Long): ViewModelProvider.Factory = chremaViewModelFactory { container ->
            AssetDetailViewModel(
                assetId = assetId,
                assetsRepository = container.assetsRepository,
            )
        }
    }
}

private fun buildValuationHistoryItems(asset: Asset): List<AssetValuationHistoryItem> {
    val chronological = asset.valuations
    if (chronological.isEmpty()) return emptyList()

    val withDeltas = chronological.mapIndexed { index, valuation ->
        val previous = chronological.getOrNull(index - 1)
        val delta = previous?.let { valuation.value.subtract(it.value) }
        val deltaPercent = previous?.let {
            calculatePercentChange(start = it.value, end = valuation.value)
        }
        AssetValuationHistoryItem(
            valuation = valuation,
            deltaFromPrevious = delta,
            deltaPercent = deltaPercent,
            isInitial = index == 0,
        )
    }
    return withDeltas.asReversed()
}
