package com.example.chrema.feature.budgets

import android.content.res.Configuration
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.chrema.R
import com.example.chrema.core.format.LocaleCurrencyFormatSpec
import com.example.chrema.core.format.LocaleCurrencyOutputTransformation
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.sanitizeCurrencyInput
import com.example.chrema.data.local.entity.BudgetAccentTone
import com.example.chrema.data.local.entity.BudgetPeriod
import com.example.chrema.data.repository.Budget
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.feature.transactions.TransactionRowItem
import com.example.chrema.navigation.BudgetDetailNavKey
import com.example.chrema.ui.ChremaEmptyState
import com.example.chrema.ui.ChremaEmptyStateDefaults
import com.example.chrema.ui.ChremaEmptyStateSize
import com.example.chrema.ui.ChremaTopAppBar
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

private val DetailHeroShape = RoundedCornerShape(28.dp)
private val DetailTileLeftShape = RoundedCornerShape(
    topStart = 18.dp,
    bottomStart = 18.dp,
    topEnd = 6.dp,
    bottomEnd = 6.dp,
)
private val DetailTileRightShape = RoundedCornerShape(
    topStart = 6.dp,
    bottomStart = 6.dp,
    topEnd = 18.dp,
    bottomEnd = 18.dp,
)

fun EntryProviderScope<NavKey>.budgetDetailEntry(
    onNavigateBack: () -> Unit,
    onEditBudget: (Long) -> Unit,
    onAddExpenseForCategory: (Long?) -> Unit,
    onTransactionClick: (Long) -> Unit,
) {
    entry<BudgetDetailNavKey> { (budgetId, yearMonthIso) ->
        val detailViewModel: BudgetDetailViewModel = viewModel(
            factory = BudgetDetailViewModel.factory(
                budgetId = budgetId,
                yearMonthIso = yearMonthIso,
            ),
        )
        val uiState by detailViewModel.uiState.collectAsStateWithLifecycle()

        LaunchedEffect(uiState.isDeleted) {
            if (uiState.isDeleted) {
                onNavigateBack()
            }
        }

        BudgetDetailScreen(
            uiState = uiState,
            adjustAmountState = detailViewModel.adjustAmountState,
            onNavigateBack = onNavigateBack,
            onEditBudget = { onEditBudget(budgetId) },
            onLogExpense = {
                val categoryId = uiState.item?.budget?.categories?.singleOrNull()?.id
                    ?: uiState.item?.budget?.categories?.firstOrNull()?.id
                onAddExpenseForCategory(categoryId)
            },
            onTransactionClick = onTransactionClick,
            onPreviousMonth = detailViewModel::onPreviousMonth,
            onNextMonth = detailViewModel::onNextMonth,
            onOpenAdjustSheet = detailViewModel::onOpenAdjustSheet,
            onDismissAdjustSheet = detailViewModel::onDismissAdjustSheet,
            onApplyQuickDelta = detailViewModel::onApplyQuickDelta,
            onApplyMatchSpent = detailViewModel::onApplyMatchSpent,
            onConfirmAdjustLimit = detailViewModel::onConfirmAdjustLimit,
            onOpenDeleteDialog = detailViewModel::onOpenDeleteDialog,
            onDismissDeleteDialog = detailViewModel::onDismissDeleteDialog,
            onConfirmDelete = detailViewModel::onConfirmDelete,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BudgetDetailScreen(
    uiState: BudgetDetailUiState,
    adjustAmountState: TextFieldState,
    onNavigateBack: () -> Unit,
    onEditBudget: () -> Unit,
    onLogExpense: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenAdjustSheet: () -> Unit,
    onDismissAdjustSheet: () -> Unit,
    onApplyQuickDelta: (BigDecimal) -> Unit,
    onApplyMatchSpent: () -> Unit,
    onConfirmAdjustLimit: () -> Unit,
    onOpenDeleteDialog: () -> Unit,
    onDismissDeleteDialog: () -> Unit,
    onConfirmDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val scrollState = rememberScrollState()
    val isScrolled by remember { derivedStateOf { scrollState.value > 0 } }

    val configuration = LocalConfiguration.current
    val locale = remember(configuration) {
        val configLocale = configuration.locales[0]
        if ((configLocale != null) && configLocale.country.isNotEmpty()) {
            configLocale
        } else {
            Locale.getDefault()
        }
    }

    val item = uiState.item

    Column(modifier = modifier.fillMaxSize()) {
        ChremaTopAppBar(
            title = item?.budget?.name ?: stringResource(R.string.budget_detail_title),
            subtitle = item?.let { (budget, window) ->
                formatCycleWindowCompact(
                    period = budget.period,
                    window = window,
                    locale = locale,
                    resetDay = budget.resetDay,
                    resetMonth = budget.resetMonth,
                )
            },
            isScrolled = isScrolled,
            onNavigateBack = onNavigateBack,
            actions = {
                if (item != null) {
                    IconButton(
                        onClick = onEditBudget,
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_edit),
                            contentDescription = stringResource(R.string.budget_detail_edit),
                        )
                    }
                    IconButton(
                        onClick = onOpenDeleteDialog,
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.padding(end = spacing.xs),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete),
                            contentDescription = stringResource(R.string.budget_detail_delete),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
        )

        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    LoadingIndicator()
                }
            }

            item == null -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(spacing.screenHorizontal),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.budget_detail_not_found),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            else -> {
                val logExpenseLabel = stringResource(R.string.budget_detail_log_expense)
                val adjustLimitLabel = stringResource(R.string.budget_detail_adjust_limit)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(
                            start = spacing.screenHorizontal,
                            end = spacing.screenHorizontal,
                            top = spacing.sm,
                            bottom = spacing.screenBottom,
                        ),
                    verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
                ) {
                    DetailMonthSwitcher(
                        selectedMonth = uiState.selectedMonth,
                        locale = locale,
                        onPreviousMonth = onPreviousMonth,
                        onNextMonth = onNextMonth,
                    )

                    BudgetDetailHeroCard(
                        item = item,
                        locale = locale,
                    )

                    ButtonGroup(
                        overflowIndicator = { menuState ->
                            ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
                        },
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        customItem(
                            buttonGroupContent = {
                                val interactionSource = remember { MutableInteractionSource() }
                                Button(
                                    onClick = onLogExpense,
                                    shapes = ButtonDefaults.shapes(),
                                    interactionSource = interactionSource,
                                    modifier = Modifier
                                        .weight(1f)
                                        .animateWidth(interactionSource = interactionSource),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_add),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(spacing.xs))
                                    Text(
                                        text = logExpenseLabel,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            },
                            menuContent = { state ->
                                DropdownMenuItem(
                                    text = { Text(text = logExpenseLabel) },
                                    onClick = {
                                        onLogExpense()
                                        state.dismiss()
                                    },
                                )
                            },
                        )

                        customItem(
                            buttonGroupContent = {
                                val interactionSource = remember { MutableInteractionSource() }
                                FilledTonalButton(
                                    onClick = onOpenAdjustSheet,
                                    shapes = ButtonDefaults.shapes(),
                                    interactionSource = interactionSource,
                                    modifier = Modifier
                                        .weight(1f)
                                        .animateWidth(interactionSource = interactionSource),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_tune),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(spacing.xs))
                                    Text(
                                        text = adjustLimitLabel,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            },
                            menuContent = { state ->
                                DropdownMenuItem(
                                    text = { Text(text = adjustLimitLabel) },
                                    onClick = {
                                        onOpenAdjustSheet()
                                        state.dismiss()
                                    },
                                )
                            },
                        )
                    }

                    BudgetPaceChartCard(
                        points = uiState.pacePoints,
                        window = item.window,
                        effectiveLimit = item.effectiveLimit,
                        projectedSpend = item.projectedSpend,
                        status = item.status,
                        locale = locale,
                    )

                    if (uiState.cycleHistory.isNotEmpty()) {
                        BudgetCycleHistoryCard(
                            period = item.budget.period,
                            history = uiState.cycleHistory,
                            locale = locale,
                        )
                    }

                    BudgetRulesSection(
                        item = item,
                        locale = locale,
                    )

                    BudgetTransactionsSection(
                        item = item,
                        locale = locale,
                        onTransactionClick = onTransactionClick,
                    )
                }
            }
        }
    }

    if (uiState.isAdjustSheetOpen && (item != null)) {
        QuickAdjustLimitBottomSheet(
            budgetName = item.budget.name,
            spent = item.spent,
            amountState = adjustAmountState,
            hasError = uiState.adjustAmountError,
            isSaving = uiState.isSavingAdjustment,
            locale = locale,
            onApplyQuickDelta = onApplyQuickDelta,
            onApplyMatchSpent = onApplyMatchSpent,
            onConfirm = onConfirmAdjustLimit,
            onDismissRequest = onDismissAdjustSheet,
        )
    }

    if (uiState.isDeleteDialogOpen) {
        AlertDialog(
            onDismissRequest = onDismissDeleteDialog,
            title = {
                Text(text = stringResource(R.string.budget_delete_dialog_title))
            },
            text = {
                Text(text = stringResource(R.string.budget_delete_dialog_message))
            },
            confirmButton = {
                TextButton(
                    enabled = !uiState.isDeleting,
                    onClick = onConfirmDelete,
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(text = stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !uiState.isDeleting,
                    onClick = onDismissDeleteDialog,
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun DetailMonthSwitcher(
    selectedMonth: YearMonth,
    locale: Locale,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val monthLabel = formatMonthHeader(yearMonth = selectedMonth, locale = locale)
    val prevLabel = stringResource(R.string.budgets_previous_month)
    val nextLabel = stringResource(R.string.budgets_next_month)

    ButtonGroup(
        overflowIndicator = { menuState ->
            ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
        },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        customItem(
            buttonGroupContent = {
                val interactionSource = remember { MutableInteractionSource() }
                FilledTonalButton(
                    onClick = onPreviousMonth,
                    shapes = ButtonDefaults.shapes(
                        shape = ButtonGroupDefaults.connectedLeadingButtonShape,
                        pressedShape = ButtonGroupDefaults.connectedLeadingButtonPressShape,
                    ),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    contentPadding = PaddingValues(horizontal = spacing.md, vertical = spacing.sm),
                    interactionSource = interactionSource,
                    modifier = Modifier.animateWidth(
                        interactionSource = interactionSource,
                        compressionLimit = spacing.xs,
                    ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_left),
                        contentDescription = prevLabel,
                        modifier = Modifier.size(20.dp),
                    )
                }
            },
            menuContent = { state ->
                DropdownMenuItem(
                    text = { Text(text = prevLabel) },
                    onClick = {
                        onPreviousMonth()
                        state.dismiss()
                    },
                )
            },
        )

        customItem(
            buttonGroupContent = {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .weight(1f)
                        .height(ButtonDefaults.MinHeight),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = monthLabel,
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            },
            menuContent = {},
        )

        customItem(
            buttonGroupContent = {
                val interactionSource = remember { MutableInteractionSource() }
                FilledTonalButton(
                    onClick = onNextMonth,
                    shapes = ButtonDefaults.shapes(
                        shape = ButtonGroupDefaults.connectedTrailingButtonShape,
                        pressedShape = ButtonGroupDefaults.connectedTrailingButtonPressShape,
                    ),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    contentPadding = PaddingValues(horizontal = spacing.md, vertical = spacing.sm),
                    interactionSource = interactionSource,
                    modifier = Modifier.animateWidth(
                        interactionSource = interactionSource,
                        compressionLimit = spacing.xs,
                    ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_right),
                        contentDescription = nextLabel,
                        modifier = Modifier.size(20.dp),
                    )
                }
            },
            menuContent = { state ->
                DropdownMenuItem(
                    text = { Text(text = nextLabel) },
                    onClick = {
                        onNextMonth()
                        state.dismiss()
                    },
                )
            },
        )
    }
}

@Composable
private fun BudgetDetailHeroCard(
    item: BudgetProgressItem,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val statusPalette = budgetStatusPalette(item.status)
    val animatedProgress by animateFloatAsState(
        targetValue = item.progressFraction,
        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "detailRingProgress",
    )

    val density = LocalDensity.current
    val ringStroke = remember(density) {
        Stroke(width = with(density) { 4.5.dp.toPx() }, cap = StrokeCap.Round)
    }

    val headlineAmount = remember(item.remaining, item.overrunAmount, item.isOverBudget, locale) {
        formatCurrency(
            amount = if (item.isOverBudget) item.overrunAmount else item.remaining.coerceAtLeast(BigDecimal.ZERO),
            locale = locale,
        )
    }
    val formattedSpent = remember(item.spent, locale) {
        formatCurrency(amount = item.spent, locale = locale)
    }
    val formattedEffectiveLimit = remember(item.effectiveLimit, locale) {
        formatCurrency(amount = item.effectiveLimit, locale = locale)
    }
    val formattedBaseLimit = remember(item.baseLimit, locale) {
        formatCurrency(amount = item.baseLimit, locale = locale)
    }
    val formattedRollover = remember(item.rolloverAmount, locale) {
        formatCurrency(amount = item.rolloverAmount, locale = locale)
    }
    val formattedDailySafe = remember(item.dailySafeSpend, locale) {
        formatCurrency(amount = item.dailySafeSpend, locale = locale)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = DetailHeroShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.heroCardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    BudgetStatusBadge(
                        status = item.status,
                        palette = statusPalette,
                    )

                    Text(
                        text = stringResource(
                            if (item.isOverBudget) {
                                R.string.budgets_hero_over_budget
                            } else {
                                R.string.budgets_hero_left_to_spend
                            },
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Text(
                        text = headlineAmount,
                        style = MaterialTheme.typography.displaySmallEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (item.isOverBudget) {
                            ChremaThemeDefaults.extendedColors.expense
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = 20.sp,
                            maxFontSize = 36.sp,
                        ),
                    )

                    Text(
                        text = stringResource(
                            R.string.budgets_hero_spent_of,
                            formattedSpent,
                            formattedEffectiveLimit,
                        ),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Box(
                    modifier = Modifier.size(92.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularWavyProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier.fillMaxSize(),
                        color = statusPalette.indicator,
                        trackColor = statusPalette.track,
                        stroke = ringStroke,
                        trackStroke = ringStroke,
                        gapSize = 5.dp,
                        amplitude = { p -> if ((p <= 0.04f) || (p >= 0.98f)) 0f else 1f },
                        wavelength = WavyProgressIndicatorDefaults.CircularWavelength,
                        waveSpeed = 10.dp,
                    )
                    Text(
                        text = stringResource(R.string.budgets_hero_used_percent, item.usagePercent),
                        style = MaterialTheme.typography.titleMediumEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            if (item.rolloverAmount > BigDecimal.ZERO) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.md, vertical = spacing.sm),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_autorenew),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "${stringResource(R.string.budget_detail_base_limit_label)} $formattedBaseLimit + $formattedRollover",
                                style = MaterialTheme.typography.labelMediumEmphasized.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                        Text(
                            text = formattedEffectiveLimit,
                            style = MaterialTheme.typography.labelLargeEmphasized.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }

            BudgetPaceProgressBar(
                progress = item.progressFraction,
                timeProgress = item.window.timeProgressRatio,
                showPaceMarker = item.window.isCurrentCycle,
                indicatorColor = statusPalette.indicator,
                trackColor = statusPalette.track,
                thickness = 8.dp,
                animateWave = true,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(spacing.connectedCardGap),
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    shape = DetailTileLeftShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Column(
                        modifier = Modifier.padding(spacing.md),
                        verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                    ) {
                        Text(
                            text = stringResource(R.string.budgets_hero_metric_daily_safe),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = if (item.window.isPastCycle) "—" else formattedDailySafe,
                            style = MaterialTheme.typography.titleMediumEmphasized.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                        )
                        Text(
                            text = when {
                                item.window.isCurrentCycle -> pluralStringResource(
                                    R.plurals.budgets_days_left,
                                    item.window.remainingDays,
                                    item.window.remainingDays,
                                )

                                item.window.isPastCycle -> stringResource(R.string.budgets_hero_cycle_ended)
                                else -> stringResource(R.string.budgets_hero_cycle_upcoming)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                val projectedVariance = item.projectedVariance
                val projectedIsOver = (projectedVariance != null) && (projectedVariance < BigDecimal.ZERO)

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    shape = DetailTileRightShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Column(
                        modifier = Modifier.padding(spacing.md),
                        verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                    ) {
                        Text(
                            text = stringResource(R.string.budgets_hero_metric_projected),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = item.projectedSpend?.let {
                                formatCurrency(amount = it, locale = locale)
                            } ?: "—",
                            style = MaterialTheme.typography.titleMediumEmphasized.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = if (projectedIsOver) {
                                ChremaThemeDefaults.extendedColors.expense
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                        )
                        Text(
                            text = when {
                                projectedVariance == null -> stringResource(R.string.budgets_hero_projected_pending)
                                projectedIsOver -> stringResource(
                                    R.string.budgets_hero_projected_over,
                                    formatCurrency(amount = projectedVariance.abs(), locale = locale),
                                )

                                else -> stringResource(
                                    R.string.budgets_hero_projected_under,
                                    formatCurrency(amount = projectedVariance, locale = locale),
                                )
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetRulesSection(
    item: BudgetProgressItem,
    locale: Locale,
) {
    val spacing = ChremaThemeDefaults.spacing
    val budget = item.budget
    val scopeValue = if (budget.isAllExpenses) {
        stringResource(R.string.budgets_card_all_expenses)
    } else {
        budget.categories.joinToString(separator = ", ", transform = TransactionCategory::name)
    }

    val resetSummary = formatBudgetResetSummary(
        period = budget.period,
        resetDay = budget.resetDay,
        resetMonth = budget.resetMonth,
        locale = locale,
    )
    val cycleWindowText = formatCycleWindowCompact(
        period = budget.period,
        window = item.window,
        locale = locale,
        resetDay = budget.resetDay,
        resetMonth = budget.resetMonth,
    )

    val rows = buildList {
        add(
            Triple(
                R.drawable.ic_schedule,
                stringResource(R.string.budget_detail_rule_cycle),
                "${stringResource(budget.period.labelRes())} · $resetSummary ($cycleWindowText)",
            ),
        )
        add(
            Triple(
                R.drawable.ic_category,
                stringResource(R.string.budget_detail_rule_scope),
                scopeValue,
            ),
        )
        add(
            Triple(
                R.drawable.ic_autorenew,
                stringResource(R.string.budget_detail_rule_rollover),
                stringResource(
                    if (budget.rolloverEnabled) {
                        R.string.budget_detail_rule_rollover_on
                    } else {
                        R.string.budget_detail_rule_rollover_off
                    },
                ),
            ),
        )
        add(
            Triple(
                R.drawable.ic_notifications,
                stringResource(R.string.budget_detail_rule_alert),
                stringResource(R.string.budget_detail_rule_alert_value, budget.alertThresholdPercent),
            ),
        )
        if (budget.note.isNotBlank()) {
            add(
                Triple(
                    R.drawable.ic_notes,
                    stringResource(R.string.budget_detail_rule_note),
                    budget.note,
                ),
            )
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.segmentedItemGap),
    ) {
        Text(
            text = stringResource(R.string.budget_detail_rules_title),
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(
                start = spacing.sectionHeaderInset,
                bottom = spacing.xs,
            ),
        )

        rows.forEachIndexed { index, (iconRes, label, value) ->
            SegmentedListItem(
                shapes = ListItemDefaults.segmentedShapes(index = index, count = rows.size),
                colors = ListItemDefaults.segmentedColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
                contentPadding = spacing.listItemContentPadding,
                leadingContent = {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                },
                overlineContent = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFeatureSettings = "tnum",
                    ),
                )
            }
        }
    }
}

@Composable
private fun BudgetTransactionsSection(
    item: BudgetProgressItem,
    locale: Locale,
    onTransactionClick: (Long) -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val transactions = item.matchingTransactions

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.segmentedItemGap),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = spacing.sectionHeaderInset,
                    bottom = spacing.xs,
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.budget_detail_transactions_title),
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = pluralStringResource(
                    R.plurals.budgets_card_tx_count,
                    transactions.size,
                    transactions.size,
                ),
                style = MaterialTheme.typography.labelMediumEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (transactions.isEmpty()) {
            ChremaEmptyState(
                iconRes = R.drawable.ic_transactions_outlined,
                title = stringResource(R.string.budget_detail_transactions_empty_title),
                description = stringResource(R.string.budget_detail_transactions_empty_subtitle),
                size = ChremaEmptyStateSize.Compact,
                colors = ChremaEmptyStateDefaults.secondaryColors(),
                badgePolygons = ChremaEmptyStateDefaults.SecondaryPolygons,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            transactions.forEachIndexed { index, transaction ->
                TransactionRowItem(
                    transaction = transaction,
                    shapes = ListItemDefaults.segmentedShapes(
                        index = index,
                        count = transactions.size,
                    ),
                    locale = locale,
                    showDateInSubtitle = true,
                    onClick = { onTransactionClick(transaction.id) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickAdjustLimitBottomSheet(
    budgetName: String,
    spent: BigDecimal,
    amountState: TextFieldState,
    hasError: Boolean,
    isSaving: Boolean,
    locale: Locale,
    onApplyQuickDelta: (BigDecimal) -> Unit,
    onApplyMatchSpent: () -> Unit,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val currencySpec = remember(locale) { LocaleCurrencyFormatSpec.forLocale(locale) }
    val inputTransformation = remember(currencySpec) {
        BudgetPositiveCurrencyInputTransformation(currencySpec)
    }
    val outputTransformation = remember(currencySpec) {
        LocaleCurrencyOutputTransformation(
            spec = currencySpec,
            includeAffixes = false,
        )
    }
    val minus10Label = stringResource(R.string.budget_detail_adjust_minus_10)
    val plus10Label = stringResource(R.string.budget_detail_adjust_plus_10)
    val matchSpentLabel = stringResource(R.string.budget_detail_adjust_match_spent)
    val cancelLabel = stringResource(R.string.action_cancel)
    val saveLabel = stringResource(R.string.budget_detail_adjust_save)
    val showMatchSpent = spent > BigDecimal.ZERO

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = spacing.sheetHorizontal,
                    end = spacing.sheetHorizontal,
                    bottom = spacing.sheetBottom,
                ),
            verticalArrangement = Arrangement.spacedBy(spacing.sheetSectionGap),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                Text(
                    text = stringResource(R.string.budget_detail_adjust_sheet_title),
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.budget_detail_adjust_sheet_subtitle, budgetName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            OutlinedTextField(
                state = amountState,
                modifier = Modifier.fillMaxWidth(),
                labelPosition = TextFieldLabelPosition.Inside(),
                label = { Text(text = stringResource(R.string.budget_form_amount_label)) },
                prefix = if (currencySpec.currencySymbol.isNotEmpty()) {
                    {
                        Text(
                            text = currencySpec.currencySymbol,
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            modifier = Modifier.padding(end = spacing.compactGap),
                        )
                    }
                } else {
                    null
                },
                isError = hasError,
                supportingText = if (hasError) {
                    { Text(text = stringResource(R.string.budget_form_amount_error_invalid)) }
                } else {
                    null
                },
                textStyle = MaterialTheme.typography.headlineSmallEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                lineLimits = TextFieldLineLimits.SingleLine,
                inputTransformation = inputTransformation,
                outputTransformation = outputTransformation,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done,
                ),
                shape = OutlinedTextFieldDefaults.roundedShape,
                colors = OutlinedTextFieldDefaults.tonalColors(),
            )

            ButtonGroup(
                overflowIndicator = { menuState ->
                    ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
                },
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                modifier = Modifier.fillMaxWidth(),
            ) {
                customItem(
                    buttonGroupContent = {
                        val interactionSource = remember { MutableInteractionSource() }
                        FilledTonalButton(
                            onClick = { onApplyQuickDelta(BigDecimal("0.90")) },
                            shapes = ButtonDefaults.shapes(
                                shape = ButtonGroupDefaults.connectedLeadingButtonShape,
                                pressedShape = ButtonGroupDefaults.connectedLeadingButtonPressShape,
                            ),
                            contentPadding = spacing.compactButtonContentPadding,
                            interactionSource = interactionSource,
                            modifier = Modifier
                                .weight(1f)
                                .animateWidth(interactionSource = interactionSource),
                        ) {
                            Text(text = minus10Label)
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            text = { Text(text = minus10Label) },
                            onClick = {
                                onApplyQuickDelta(BigDecimal("0.90"))
                                state.dismiss()
                            },
                        )
                    },
                )

                customItem(
                    buttonGroupContent = {
                        val interactionSource = remember { MutableInteractionSource() }
                        FilledTonalButton(
                            onClick = { onApplyQuickDelta(BigDecimal("1.10")) },
                            shapes = ButtonDefaults.shapes(
                                shape = if (showMatchSpent) {
                                    RoundedCornerShape(8.dp)
                                } else {
                                    ButtonGroupDefaults.connectedTrailingButtonShape
                                },
                                pressedShape = if (showMatchSpent) {
                                    ButtonGroupDefaults.connectedMiddleButtonPressShape
                                } else {
                                    ButtonGroupDefaults.connectedTrailingButtonPressShape
                                },
                            ),
                            contentPadding = spacing.compactButtonContentPadding,
                            interactionSource = interactionSource,
                            modifier = Modifier
                                .weight(1f)
                                .animateWidth(interactionSource = interactionSource),
                        ) {
                            Text(text = plus10Label)
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            text = { Text(text = plus10Label) },
                            onClick = {
                                onApplyQuickDelta(BigDecimal("1.10"))
                                state.dismiss()
                            },
                        )
                    },
                )

                if (showMatchSpent) {
                    customItem(
                        buttonGroupContent = {
                            val interactionSource = remember { MutableInteractionSource() }
                            FilledTonalButton(
                                onClick = onApplyMatchSpent,
                                shapes = ButtonDefaults.shapes(
                                    shape = ButtonGroupDefaults.connectedTrailingButtonShape,
                                    pressedShape = ButtonGroupDefaults.connectedTrailingButtonPressShape,
                                ),
                                contentPadding = spacing.compactButtonContentPadding,
                                interactionSource = interactionSource,
                                modifier = Modifier
                                    .weight(1.3f)
                                    .animateWidth(interactionSource = interactionSource),
                            ) {
                                Text(
                                    text = matchSpentLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        },
                        menuContent = { state ->
                            DropdownMenuItem(
                                text = { Text(text = matchSpentLabel) },
                                onClick = {
                                    onApplyMatchSpent()
                                    state.dismiss()
                                },
                            )
                        },
                    )
                }
            }

            ButtonGroup(
                overflowIndicator = { menuState ->
                    ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
                },
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                modifier = Modifier.fillMaxWidth(),
            ) {
                customItem(
                    buttonGroupContent = {
                        val interactionSource = remember { MutableInteractionSource() }
                        TextButton(
                            enabled = !isSaving,
                            onClick = onDismissRequest,
                            shapes = ButtonDefaults.shapes(),
                            interactionSource = interactionSource,
                            modifier = Modifier
                                .weight(1f)
                                .animateWidth(interactionSource = interactionSource),
                        ) {
                            Text(text = cancelLabel)
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            text = { Text(text = cancelLabel) },
                            onClick = {
                                onDismissRequest()
                                state.dismiss()
                            },
                        )
                    },
                )
                customItem(
                    buttonGroupContent = {
                        val interactionSource = remember { MutableInteractionSource() }
                        Button(
                            enabled = !isSaving,
                            onClick = onConfirm,
                            shapes = ButtonDefaults.shapes(),
                            interactionSource = interactionSource,
                            modifier = Modifier
                                .weight(2f)
                                .animateWidth(interactionSource = interactionSource),
                        ) {
                            Text(text = saveLabel)
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            text = { Text(text = saveLabel) },
                            onClick = {
                                onConfirm()
                                state.dismiss()
                            },
                        )
                    },
                )
            }
        }
    }
}

internal class BudgetPositiveCurrencyInputTransformation(
    private val spec: LocaleCurrencyFormatSpec,
) : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        val proposed = asCharSequence().toString()
        val sanitized = sanitizeCurrencyInput(raw = proposed, spec = spec).removePrefix("-")
        if (sanitized == proposed) return

        if (sanitized == originalText.toString()) {
            revertAllChanges()
        } else {
            replace(start = 0, end = length, text = sanitized)
        }
    }

    override fun equals(other: Any?): Boolean =
        (this === other) || (
            (other is BudgetPositiveCurrencyInputTransformation) && (spec == other.spec)
        )

    override fun hashCode(): Int = spec.hashCode()
}

@Preview(name = "Detail - Light", showBackground = true)
@Preview(
    name = "Detail - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun BudgetDetailScreenPreview() {
    val start = LocalDate.of(2026, 12, 1)
    val window = BudgetCycleWindow(
        startDate = start,
        endDate = LocalDate.of(2026, 12, 31),
        totalDays = 31,
        elapsedDays = 18,
        remainingDays = 14,
        isCurrentCycle = true,
        isPastCycle = false,
        isFutureCycle = false,
    )
    val budget = Budget(
        id = 1,
        name = "Groceries",
        amount = BigDecimal("450"),
        period = BudgetPeriod.MONTHLY,
        rolloverEnabled = true,
        alertThresholdPercent = 80,
        accentTone = BudgetAccentTone.EMERALD,
        note = "Weekly fresh produce & household staples",
        startDate = LocalDate.of(2026, 9, 1),
        createdAt = 0L,
        categories = listOf(TransactionCategory(1, "Groceries", TransactionType.EXPENSE)),
    )
    val item = BudgetProgressItem(
        budget = budget,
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
        matchingTransactions = emptyList(),
    )

    ChremaTheme {
        Surface {
            BudgetDetailScreen(
                uiState = BudgetDetailUiState(
                    isLoading = false,
                    selectedMonth = YearMonth.of(2026, 12),
                    item = item,
                ),
                adjustAmountState = rememberTextFieldState("450"),
                onNavigateBack = {},
                onEditBudget = {},
                onLogExpense = {},
                onTransactionClick = {},
                onPreviousMonth = {},
                onNextMonth = {},
                onOpenAdjustSheet = {},
                onDismissAdjustSheet = {},
                onApplyQuickDelta = {},
                onApplyMatchSpent = {},
                onConfirmAdjustLimit = {},
                onOpenDeleteDialog = {},
                onDismissDeleteDialog = {},
                onConfirmDelete = {},
            )
        }
    }
}
