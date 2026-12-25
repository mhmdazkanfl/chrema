package com.example.chrema.feature.home

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.ui.ChremaCustomDateRangeDialog
import com.example.chrema.ui.ChremaPeriodPickerSheet
import com.example.chrema.ui.PeriodDateFilter
import com.example.chrema.ui.formatPeriodLabel
import com.example.chrema.ui.matches
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

@Immutable
data class DailyCashFlow(
    val date: LocalDate,
    val expense: BigDecimal,
    val income: BigDecimal,
)

@Immutable
data class ExpenseIncomeSummary(
    val filter: PeriodDateFilter,
    val expense: BigDecimal,
    val income: BigDecimal,
    val referenceDate: LocalDate = DEFAULT_PREVIEW_END_DATE,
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

    val safeExpense = remember(summary.expense) {
        summary.expense.coerceAtLeast(BigDecimal.ZERO)
    }
    val safeIncome = remember(summary.income) {
        summary.income.coerceAtLeast(BigDecimal.ZERO)
    }
    val totalFlow = remember(safeExpense, safeIncome) {
        safeExpense.add(safeIncome)
    }
    val hasActivity = totalFlow > BigDecimal.ZERO
    val netFlow = remember(safeIncome, safeExpense) {
        safeIncome.subtract(safeExpense)
    }

    val expenseRatio = remember(safeExpense, totalFlow) {
        if (totalFlow > BigDecimal.ZERO) {
            safeExpense
                .divide(totalFlow, 6, RoundingMode.HALF_UP)
                .toFloat()
                .coerceIn(0f, 1f)
        } else {
            0f
        }
    }
    val incomeRatio = remember(hasActivity, expenseRatio) {
        if (hasActivity) (1f - expenseRatio).coerceIn(0f, 1f) else 0f
    }

    val periodLabel = formatPeriodLabel(
        filter = summary.filter,
        today = summary.referenceDate,
        locale = locale,
    )

    val formattedExpense = remember(safeExpense, locale) {
        formatCurrency(amount = safeExpense, locale = locale)
    }
    val formattedIncome = remember(safeIncome, locale) {
        formatCurrency(amount = safeIncome, locale = locale)
    }
    val formattedNetFlow = remember(netFlow, locale) {
        formatSignedNetCurrency(amount = netFlow, locale = locale)
    }

    val percentFormatter = remember(locale) {
        NumberFormat.getPercentInstance(locale).apply {
            maximumFractionDigits = 0
        }
    }
    val expenseShareText = if (hasActivity) {
        val formattedPercent = remember(expenseRatio, percentFormatter) {
            percentFormatter.format(expenseRatio.toDouble())
        }
        stringResource(R.string.home_cash_flow_share, formattedPercent)
    } else {
        stringResource(R.string.home_cash_flow_no_activity)
    }
    val incomeShareText = if (hasActivity) {
        val formattedPercent = remember(incomeRatio, percentFormatter) {
            percentFormatter.format(incomeRatio.toDouble())
        }
        stringResource(R.string.home_cash_flow_share, formattedPercent)
    } else {
        stringResource(R.string.home_cash_flow_no_activity)
    }

    val hiddenText = stringResource(R.string.home_balance_hidden)
    val periodButtonDescription = stringResource(
        R.string.home_cash_flow_change_period,
        periodLabel,
    )
    val expenseDescription = if (isBalanceVisible) {
        stringResource(R.string.home_expense_card_description, periodLabel, formattedExpense)
    } else {
        stringResource(R.string.home_expense_card_description_hidden, periodLabel)
    }
    val incomeDescription = if (isBalanceVisible) {
        stringResource(R.string.home_income_card_description, periodLabel, formattedIncome)
    } else {
        stringResource(R.string.home_income_card_description_hidden, periodLabel)
    }
    val netDescription = if (isBalanceVisible) {
        stringResource(R.string.home_net_cash_flow_description, periodLabel, formattedNetFlow)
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
                    formattedAmount = formattedExpense,
                    hiddenText = hiddenText,
                    supportingText = expenseShareText,
                    isBalanceVisible = isBalanceVisible,
                    iconRes = R.drawable.ic_expense,
                    badgeContainerColor = ChremaThemeDefaults.extendedColors.expenseContainer,
                    badgeContentColor = ChremaThemeDefaults.extendedColors.onExpenseContainer,
                    shape = ExpenseCardShape,
                    accessibilityDescription = expenseDescription,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )

                CashFlowMetricCard(
                    label = stringResource(R.string.home_income_label),
                    formattedAmount = formattedIncome,
                    hiddenText = hiddenText,
                    supportingText = incomeShareText,
                    isBalanceVisible = isBalanceVisible,
                    iconRes = R.drawable.ic_income,
                    badgeContainerColor = ChremaThemeDefaults.extendedColors.incomeContainer,
                    badgeContentColor = ChremaThemeDefaults.extendedColors.onIncomeContainer,
                    shape = IncomeCardShape,
                    accessibilityDescription = incomeDescription,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }

            NetCashFlowFooterCard(
                formattedNetFlow = formattedNetFlow,
                hiddenText = hiddenText,
                netFlowSign = netFlow.signum(),
                hasActivity = hasActivity,
                expenseRatio = expenseRatio,
                isBalanceVisible = isBalanceVisible,
                accessibilityDescription = netDescription,
            )
        }
    }

    when (activeModal) {
        ActiveCashFlowModal.NONE -> Unit

        ActiveCashFlowModal.PERIOD_PICKER -> {
            ChremaPeriodPickerSheet(
                selectedFilter = summary.filter,
                today = summary.referenceDate,
                locale = locale,
                onSelectFilter = onSelectFilter,
                onSelectCustomRange = {
                    activeModal = ActiveCashFlowModal.CUSTOM_DATE_RANGE
                },
                onDismissRequest = { activeModal = ActiveCashFlowModal.NONE },
            )
        }

        ActiveCashFlowModal.CUSTOM_DATE_RANGE -> {
            ChremaCustomDateRangeDialog(
                initialRange = summary.filter as? PeriodDateFilter.CustomRange,
                onConfirm = { startDate, endDate ->
                    onSelectFilter(
                        PeriodDateFilter.CustomRange(
                            startDate = startDate,
                            endDate = endDate,
                        ),
                    )
                    activeModal = ActiveCashFlowModal.NONE
                },
                onDismissRequest = { activeModal = ActiveCashFlowModal.NONE },
            )
        }
    }
}

@Composable
private fun CashFlowPeriodButton(
    label: String,
    accessibilityDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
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
        Text(
            text = label,
            style = MaterialTheme.typography.labelMediumEmphasized.copy(
                fontFeatureSettings = "tnum",
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.width(spacing.xxs))
        Icon(
            painter = painterResource(R.drawable.ic_keyboard_arrow_down),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun CashFlowMetricCard(
    label: String,
    formattedAmount: String,
    hiddenText: String,
    supportingText: String,
    isBalanceVisible: Boolean,
    @DrawableRes iconRes: Int,
    badgeContainerColor: Color,
    badgeContentColor: Color,
    shape: Shape,
    accessibilityDescription: String,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val amountStyle = MaterialTheme.typography.titleLargeEmphasized.copy(
        fontFeatureSettings = "tnum",
    )
    val supportingStyle = MaterialTheme.typography.bodySmall.copy(
        fontFeatureSettings = "tnum",
    )

    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = accessibilityDescription
        },
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.cardHeaderGap),
            ) {
                Surface(
                    shape = CircleShape,
                    color = badgeContainerColor,
                    modifier = Modifier.size(32.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = null,
                            tint = badgeContentColor,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(spacing.listItemTextGap)) {
                AnimatedContent(
                    targetState = isBalanceVisible,
                    transitionSpec = {
                        fadeIn(animationSpec = fadeSpec) togetherWith
                            fadeOut(animationSpec = fadeSpec)
                    },
                    contentAlignment = Alignment.CenterStart,
                    label = "cashFlowMetricAmountVisibility",
                ) { visible ->
                    Text(
                        text = if (visible) formattedAmount else hiddenText,
                        style = amountStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = 12.sp,
                            maxFontSize = 20.sp,
                            stepSize = 0.5.sp,
                        ),
                    )
                }

                Text(
                    text = supportingText,
                    style = supportingStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun NetCashFlowFooterCard(
    formattedNetFlow: String,
    hiddenText: String,
    netFlowSign: Int,
    hasActivity: Boolean,
    expenseRatio: Float,
    isBalanceVisible: Boolean,
    accessibilityDescription: String,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val netValueColor = when {
        !isBalanceVisible -> MaterialTheme.colorScheme.onSurfaceVariant
        netFlowSign > 0 -> ChremaThemeDefaults.extendedColors.income
        netFlowSign < 0 -> ChremaThemeDefaults.extendedColors.expense
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val netValueStyle = MaterialTheme.typography.labelLargeEmphasized.copy(
        fontFeatureSettings = "tnum",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = accessibilityDescription
            },
        shape = NetFooterCardShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.home_net_cash_flow_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                AnimatedContent(
                    targetState = isBalanceVisible,
                    transitionSpec = {
                        fadeIn(animationSpec = fadeSpec) togetherWith
                            fadeOut(animationSpec = fadeSpec)
                    },
                    contentAlignment = Alignment.CenterEnd,
                    label = "netCashFlowVisibility",
                ) { visible ->
                    Text(
                        text = if (visible) formattedNetFlow else hiddenText,
                        style = netValueStyle,
                        color = netValueColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            CashFlowRatioBar(
                hasActivity = hasActivity,
                expenseRatio = expenseRatio,
                expenseColor = ChremaThemeDefaults.extendedColors.expense,
                incomeColor = ChremaThemeDefaults.extendedColors.income,
                emptyTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            )
        }
    }
}

@Composable
private fun CashFlowRatioBar(
    hasActivity: Boolean,
    expenseRatio: Float,
    expenseColor: Color,
    incomeColor: Color,
    emptyTrackColor: Color,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val segmentGap = spacing.connectedCardGap
    val animatedExpenseRatio by animateFloatAsState(
        targetValue = if (hasActivity) expenseRatio else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "cashFlowExpenseRatio",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(RATIO_BAR_HEIGHT),
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)

        if (!hasActivity) {
            drawRoundRect(
                color = emptyTrackColor,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = radius,
            )
            return@Canvas
        }

        val hasExpense = expenseRatio > 0f
        val hasIncome = expenseRatio < 1f

        when {
            hasExpense && hasIncome -> {
                val gapPx = segmentGap.toPx()
                val usableWidth = (size.width - gapPx).coerceAtLeast(0f)
                val minSegmentWidth = size.height.coerceAtMost(usableWidth / 2f)
                val expenseWidth = (usableWidth * animatedExpenseRatio)
                    .coerceIn(minSegmentWidth, (usableWidth - minSegmentWidth).coerceAtLeast(minSegmentWidth))
                val incomeStart = expenseWidth + gapPx
                val incomeWidth = (size.width - incomeStart).coerceAtLeast(0f)

                drawRoundRect(
                    color = expenseColor,
                    topLeft = Offset.Zero,
                    size = Size(width = expenseWidth, height = size.height),
                    cornerRadius = radius,
                )
                drawRoundRect(
                    color = incomeColor,
                    topLeft = Offset(x = incomeStart, y = 0f),
                    size = Size(width = incomeWidth, height = size.height),
                    cornerRadius = radius,
                )
            }

            hasExpense -> {
                drawRoundRect(
                    color = expenseColor,
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = radius,
                )
            }

            else -> {
                drawRoundRect(
                    color = incomeColor,
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = radius,
                )
            }
        }
    }
}

private fun formatSignedNetCurrency(
    amount: BigDecimal,
    locale: Locale,
): String {
    val formattedAbs = formatCurrency(amount = amount.abs(), locale = locale)
    return when {
        amount > BigDecimal.ZERO -> "+$formattedAbs"
        amount < BigDecimal.ZERO -> "-$formattedAbs"
        else -> formattedAbs
    }
}

private val OUTER_CARD_CORNER = 24.dp
private val INNER_CARD_CORNER = 8.dp
private val RATIO_BAR_HEIGHT = 8.dp

private val ExpenseCardShape = RoundedCornerShape(
    topStart = OUTER_CARD_CORNER,
    topEnd = INNER_CARD_CORNER,
    bottomStart = INNER_CARD_CORNER,
    bottomEnd = INNER_CARD_CORNER,
)
private val IncomeCardShape = RoundedCornerShape(
    topStart = INNER_CARD_CORNER,
    topEnd = OUTER_CARD_CORNER,
    bottomStart = INNER_CARD_CORNER,
    bottomEnd = INNER_CARD_CORNER,
)
private val NetFooterCardShape = RoundedCornerShape(
    topStart = INNER_CARD_CORNER,
    topEnd = INNER_CARD_CORNER,
    bottomStart = OUTER_CARD_CORNER,
    bottomEnd = OUTER_CARD_CORNER,
)

private const val SAMPLE_CASH_FLOW_DAYS = 900

fun summarizeCashFlow(
    entries: List<DailyCashFlow>,
    filter: PeriodDateFilter,
    referenceDate: LocalDate,
): ExpenseIncomeSummary {
    val matching = entries.filter { (date) ->
        filter.matches(date = date, today = referenceDate)
    }

    var totalExpense = BigDecimal.ZERO
    var totalIncome = BigDecimal.ZERO
    for ((_, expense, income) in matching) {
        totalExpense = totalExpense.add(expense.coerceAtLeast(BigDecimal.ZERO))
        totalIncome = totalIncome.add(income.coerceAtLeast(BigDecimal.ZERO))
    }

    return ExpenseIncomeSummary(
        filter = filter,
        expense = totalExpense,
        income = totalIncome,
        referenceDate = referenceDate,
    )
}

fun sampleDailyCashFlowHistory(
    endDate: LocalDate = LocalDate.now(),
): List<DailyCashFlow> = List(SAMPLE_CASH_FLOW_DAYS) { index ->
    val daysBeforeEnd = (SAMPLE_CASH_FLOW_DAYS - 1 - index).toLong()
    val date = endDate.minusDays(daysBeforeEnd)
    val dayOfMonth = date.dayOfMonth
    val dayOfWeek = date.dayOfWeek.value

    val baseExpense = 4_500L + ((dayOfWeek * 1_200L) % 6_000L) + ((dayOfMonth * 350L) % 4_000L)
    val recurringBill = when (dayOfMonth) {
        1 -> 45_000L
        15 -> 22_000L
        else -> 0L
    }
    val income = when {
        dayOfMonth == 25 -> 260_000L
        dayOfMonth == 10 -> 60_000L
        (dayOfWeek == 5) && ((dayOfMonth % 2) == 0) -> 18_000L
        else -> 0L
    }

    DailyCashFlow(
        date = date,
        expense = BigDecimal.valueOf(baseExpense + recurringBill),
        income = BigDecimal.valueOf(income),
    )
}

fun sampleExpenseIncomeSummary(
    filter: PeriodDateFilter = PeriodDateFilter.Month(YearMonth.now()),
    referenceDate: LocalDate = LocalDate.now(),
): ExpenseIncomeSummary = summarizeCashFlow(
    entries = sampleDailyCashFlowHistory(endDate = referenceDate),
    filter = filter,
    referenceDate = referenceDate,
)

@Preview(name = "Cash Flow - Positive Light", showBackground = true)
@Preview(
    name = "Cash Flow - Positive Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ExpenseIncomeSectionPreview() {
    ChremaTheme {
        Surface {
            ExpenseIncomeSection(
                summary = sampleExpenseIncomeSummary(
                    filter = PeriodDateFilter.Month(YearMonth.from(DEFAULT_PREVIEW_END_DATE)),
                    referenceDate = DEFAULT_PREVIEW_END_DATE,
                ),
                onSelectFilter = {},
                isBalanceVisible = true,
                locale = Locale.US,
            )
        }
    }
}

@Preview(name = "Cash Flow - Custom Range", showBackground = true)
@Composable
private fun ExpenseIncomeSectionCustomRangePreview() {
    ChremaTheme {
        Surface {
            ExpenseIncomeSection(
                summary = ExpenseIncomeSummary(
                    filter = PeriodDateFilter.CustomRange(
                        startDate = DEFAULT_PREVIEW_END_DATE.minusDays(10),
                        endDate = DEFAULT_PREVIEW_END_DATE,
                    ),
                    expense = BigDecimal("412500"),
                    income = BigDecimal("320000"),
                    referenceDate = DEFAULT_PREVIEW_END_DATE,
                ),
                onSelectFilter = {},
                isBalanceVisible = true,
                locale = Locale.US,
            )
        }
    }
}

@Preview(name = "Cash Flow - Hidden", showBackground = true)
@Composable
private fun ExpenseIncomeSectionHiddenPreview() {
    ChremaTheme {
        Surface {
            ExpenseIncomeSection(
                summary = sampleExpenseIncomeSummary(
                    filter = PeriodDateFilter.Month(YearMonth.from(DEFAULT_PREVIEW_END_DATE)),
                    referenceDate = DEFAULT_PREVIEW_END_DATE,
                ),
                onSelectFilter = {},
                isBalanceVisible = false,
                locale = Locale.US,
            )
        }
    }
}

@Preview(name = "Cash Flow - Empty", showBackground = true)
@Composable
private fun ExpenseIncomeSectionEmptyPreview() {
    ChremaTheme {
        Surface {
            ExpenseIncomeSection(
                summary = ExpenseIncomeSummary(
                    filter = PeriodDateFilter.Today,
                    expense = BigDecimal.ZERO,
                    income = BigDecimal.ZERO,
                    referenceDate = DEFAULT_PREVIEW_END_DATE,
                ),
                onSelectFilter = {},
                isBalanceVisible = true,
                locale = Locale.US,
            )
        }
    }
}
