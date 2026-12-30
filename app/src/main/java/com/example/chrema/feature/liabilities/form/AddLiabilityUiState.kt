package com.example.chrema.feature.liabilities.form

import androidx.compose.runtime.Immutable
import com.example.chrema.data.local.entity.LiabilityCategory
import com.example.chrema.data.local.entity.LiabilityType
import java.time.LocalDate

enum class LiabilityNameError {
    BLANK,
}

enum class LiabilityAmountError {
    INVALID,
}

@Immutable
data class AddLiabilityUiState(
    val isEditMode: Boolean = false,
    val isLoadingLiability: Boolean = false,
    val selectedCategory: LiabilityCategory = LiabilityCategory.MORTGAGE,
    val selectedType: LiabilityType = LiabilityCategory.MORTGAGE.defaultType,
    val dueDayOfMonth: Int? = null,
    val startedDate: LocalDate = LocalDate.now(),
    val targetPayoffDate: LocalDate? = null,
    val includeInNetWorth: Boolean = true,
    val nameError: LiabilityNameError? = null,
    val balanceError: LiabilityAmountError? = null,
    val originalAmountError: LiabilityAmountError? = null,
    val creditLimitError: LiabilityAmountError? = null,
    val aprError: LiabilityAmountError? = null,
    val minPaymentError: LiabilityAmountError? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
)
