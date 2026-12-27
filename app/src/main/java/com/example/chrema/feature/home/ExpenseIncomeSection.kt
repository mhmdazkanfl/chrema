package com.example.chrema.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.formatSignedCurrency
import com.example.chrema.core.format.formatWholePercent
import com.example.chrema.ui.ChremaCustomDateRangeDialog
import com.example.chrema.ui.ChremaPeriodPickerSheet
import com.example.chrema.ui.PeriodDateFilter
import com.example.chrema.ui.formatPeriodLabel
import com.example.chrema.ui.theme.ChremaThemeDefaults
import com.example.chrema.ui.theme.ChremaTileShapes
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.util.Locale

@Immutable
data class ExpenseIncomeSummary(
    val filter: PeriodDateFilter,
    val expense: BigDecimal,
    val income: BigDecimal,
    val referenceDate: LocalDate,
)

@Immutable
private data class ComputedCashFlowDisplay(
    val expense: BigDecimal,
    val income: BigDecimal,
    val netFlow: BigDecimal,
    val hasActivity: Boolean,
    val netFlowSign: Int,
    val expenseRatio: Float,
    val incomeRatio: Float,
    val formattedExpense: String,
    val formattedIncome: String,
    val formattedNetFlow: String,
    val formattedExpenseShare: String,
    val formattedIncomeShare: String,
)

private enum class ActiveCashFlowModal {
    NONE,
    PERIOD_PICKER,
    CUSTOM_DATE_RANGE,
}

@Composable
fun ExpenseIncomeSection(
    summary: ExpenseIncomeSummary,
    onSelectFilter: (PeriodDateFilter) -> Unit,
    isBalanceVisible: Boolean,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    var activeModal by rememberSaveable { mutableStateOf(ActiveCashFlowModal.NONE) }

    val display = remember(summary.expense, summary.income, locale) {
        val safeExpense = summary.expense.coerceAtLeast(BigDecimal.ZERO)
        val safeIncome = summary.income.coerceAtLeast(BigDecimal.ZERO)
        val totalFlow = safeExpense.add(safeIncome)
        val hasActivity = totalFlow > BigDecimal.ZERO
        val netFlow = safeIncome.subtract(safeExpense)
        val expenseRatio = if (hasActivity) {
            safeExpense.divide(totalFlow, 6, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }
        val incomeRatio = if (hasActivity) (1f - expenseRatio).coerceIn(0f, 1f) else 0f

        ComputedCashFlowDisplay(
            expense = safeExpense,
            income = safeIncome,
            netFlow = netFlow,
            hasActivity = hasActivity,
            netFlowSign = netFlow.signum(),
            expenseRatio = expenseRatio,
            incomeRatio = incomeRatio,
            formattedExpense = formatCurrency(amount = safeExpense, locale = locale),
            formattedIncome = formatCurrency(amount = safeIncome, locale = locale),
            formattedNetFlow = formatSignedCurrency(amount = netFlow, locale = locale),
            formattedExpenseShare = if (hasActivity) formatWholePercent(expenseRatio, locale) else "",
            formattedIncomeShare = if (hasActivity) formatWholePercent(incomeRatio, locale) else "",
        )
    }

    val periodLabel = formatPeriodLabel(
        filter = summary.filter,
        today = summary.referenceDate,
        locale = locale,
    )
    val expenseShareText = if (display.hasActivity) {
        stringResource(R.string.home_cash_flow_share, display.formattedExpenseShare)
    } else {
        stringResource(R.string.home_cash_flow_no_activity)
    }
    val incomeShareText = if (display.hasActivity) {
        stringResource(R.string.home_cash_flow_share, display.formattedIncomeShare)
    } else {
        stringResource(R.string.home_cash_flow_no_activity)
    }

    val periodButtonDescription = stringResource(R.string.home_cash_flow_change_period, periodLabel)
    val expenseDescription = if (isBalanceVisible) {
        stringResource(R.string.home_expense_card_description, periodLabel, display.formattedExpense)
    } else {
        stringResource(R.string.home_expense_card_description_hidden, periodLabel)
    }
    val incomeDescription = if (isBalanceVisible) {
        stringResource(R.string.home_income_card_description, periodLabel, display.formattedIncome)
    } else {
        stringResource(R.string.home_income_card_description_hidden, periodLabel)
    }
    val netDescription = if (isBalanceVisible) {
        stringResource(R.string.home_net_cash_flow_description, periodLabel, display.formattedNetFlow)
    } else {
        stringResource(R.string.home_net_cash_flow_description_hidden, periodLabel)
    }

    val spacing = ChremaThemeDefaults.spacing
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenHorizontal, vertical = spacing.sectionGap),
        verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.home_cash_flow_title),
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            CashFlowPeriodButton(
                label = periodLabel,
                isPickerOpen = activeModal == ActiveCashFlowModal.PERIOD_PICKER,
                accessibilityDescription = periodButtonDescription,
                onClick = { activeModal = ActiveCashFlowModal.PERIOD_PICKER },
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.connectedCardGap),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(spacing.connectedCardGap),
            ) {
                CashFlowMetricCard(
                    label = stringResource(R.string.home_expense_label),
                    amount = display.expense,
                    formattedAmount = display.formattedExpense,
                    shareRatio = display.expenseRatio,
                    supportingText = expenseShareText,
                    isBalanceVisible = isBalanceVisible,
                    iconRes = R.drawable.ic_expense,
                    badgeContainerColor = ChremaThemeDefaults.extendedColors.expenseContainer,
                    badgeContentColor = ChremaThemeDefaults.extendedColors.onExpenseContainer,
                    shape = ChremaTileShapes.CashFlowExpense,
                    accessibilityDescription = expenseDescription,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )

                CashFlowMetricCard(
                    label = stringResource(R.string.home_income_label),
                    amount = display.income,
                    formattedAmount = display.formattedIncome,
                    shareRatio = display.incomeRatio,
                    supportingText = incomeShareText,
                    isBalanceVisible = isBalanceVisible,
                    iconRes = R.drawable.ic_income,
                    badgeContainerColor = ChremaThemeDefaults.extendedColors.incomeContainer,
                    badgeContentColor = ChremaThemeDefaults.extendedColors.onIncomeContainer,
                    shape = ChremaTileShapes.CashFlowIncome,
                    accessibilityDescription = incomeDescription,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }

            NetCashFlowFooterCard(
                netFlow = display.netFlow,
                formattedNetFlow = display.formattedNetFlow,
                netFlowSign = display.netFlowSign,
                hasActivity = display.hasActivity,
                expenseRatio = display.expenseRatio,
                isBalanceVisible = isBalanceVisible,
                accessibilityDescription = netDescription,
            )
        }
    }

    when (activeModal) {
        ActiveCashFlowModal.NONE -> Unit

        ActiveCashFlowModal.PERIOD_PICKER -> ChremaPeriodPickerSheet(
            selectedFilter = summary.filter,
            today = summary.referenceDate,
            locale = locale,
            onSelectFilter = onSelectFilter,
            onSelectCustomRange = { activeModal = ActiveCashFlowModal.CUSTOM_DATE_RANGE },
            onDismissRequest = { activeModal = ActiveCashFlowModal.NONE },
        )

        ActiveCashFlowModal.CUSTOM_DATE_RANGE -> ChremaCustomDateRangeDialog(
            initialRange = summary.filter as? PeriodDateFilter.CustomRange,
            onConfirm = { startDate, endDate ->
                onSelectFilter(PeriodDateFilter.CustomRange(startDate, endDate))
                activeModal = ActiveCashFlowModal.NONE
            },
            onDismissRequest = { activeModal = ActiveCashFlowModal.NONE },
        )
    }
}

@Composable
private fun CashFlowPeriodButton(
    label: String,
    isPickerOpen: Boolean,
    accessibilityDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val motionScheme = MaterialTheme.motionScheme
    val chevronRotation = animateFloatAsState(
        targetValue = if (isPickerOpen) 180f else 0f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "cashFlowPeriodChevronRotation",
    )

    FilledTonalButton(
        onClick = onClick,
        shapes = ButtonDefaults.shapesFor(ButtonDefaults.ExtraSmallContainerHeight),
        contentPadding = spacing.pillContentPadding,
        modifier = modifier
            .heightIn(min = ButtonDefaults.ExtraSmallContainerHeight)
            .semantics { contentDescription = accessibilityDescription },
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_calendar_today),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(spacing.compactGap))
        AnimatedContent(
            targetState = label,
            transitionSpec = {
                val spatial = motionScheme.fastSpatialSpec<IntOffset>()
                val effects = motionScheme.fastEffectsSpec<Float>()
                (slideInVertically(animationSpec = spatial) { height -> height / 2 } +
                    fadeIn(animationSpec = effects))
                    .togetherWith(
                        slideOutVertically(animationSpec = spatial) { height -> -height / 2 } +
                            fadeOut(animationSpec = effects),
                    )
                    .using(
                        SizeTransform(
                            clip = true,
                            sizeAnimationSpec = { _, _ -> motionScheme.defaultSpatialSpec() },
                        ),
                    )
            },
            label = "cashFlowPeriodLabel",
        ) { animatedLabel ->
            Text(
                text = animatedLabel,
                style = MaterialTheme.typography.labelMediumEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(spacing.xxs))
        Icon(
            painter = painterResource(R.drawable.ic_keyboard_arrow_down),
            contentDescription = null,
            modifier = Modifier
                .size(16.dp)
                .graphicsLayer { rotationZ = chevronRotation.value },
        )
    }
}
