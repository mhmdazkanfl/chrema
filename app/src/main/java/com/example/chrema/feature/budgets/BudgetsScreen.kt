package com.example.chrema.feature.budgets

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilledTonalToggleButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorPosition
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.SmallExtendedFloatingActionButton
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.data.local.entity.BudgetAccentTone
import com.example.chrema.data.local.entity.BudgetPeriod
import com.example.chrema.data.repository.Budget
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.navigation.BudgetsNavKey
import com.example.chrema.ui.ChremaEmptyState
import com.example.chrema.ui.ChremaEmptyStateAction
import com.example.chrema.ui.ChremaEmptyStateDefaults
import com.example.chrema.ui.ChremaEmptyStateSize
import com.example.chrema.ui.ChremaTopAppBar
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.Locale

private val HeroCardShape = RoundedCornerShape(28.dp)
private val MetricLeftShape = RoundedCornerShape(
    topStart = 18.dp,
    bottomStart = 18.dp,
    topEnd = 6.dp,
    bottomEnd = 6.dp,
)
private val MetricMiddleShape = RoundedCornerShape(6.dp)
private val MetricRightShape = RoundedCornerShape(
    topStart = 6.dp,
    bottomStart = 6.dp,
    topEnd = 18.dp,
    bottomEnd = 18.dp,
)

fun EntryProviderScope<NavKey>.budgetsEntry(
    onAddBudget: (categoryId: Long?, amountText: String?) -> Unit,
    onBudgetClick: (budgetId: Long, yearMonthIso: String) -> Unit,
) {
    entry<BudgetsNavKey> {
        val budgetsViewModel: BudgetsViewModel = viewModel(factory = BudgetsViewModel.Factory)
        val uiState by budgetsViewModel.uiState.collectAsStateWithLifecycle()

        BudgetsScreen(
            uiState = uiState,
            onAddBudget = { onAddBudget(null, null) },
            onCreateBudgetForCategory = { categoryId, suggestedAmount ->
                onAddBudget(
                    categoryId,
                    suggestedAmount.stripTrailingZeros().toPlainString(),
                )
            },
            onBudgetClick = { budgetId ->
                onBudgetClick(budgetId, uiState.selectedMonth.toString())
            },
            onPreviousMonth = budgetsViewModel::onPreviousMonth,
            onNextMonth = budgetsViewModel::onNextMonth,
            onJumpToCurrentMonth = budgetsViewModel::onJumpToCurrentMonth,
            onSelectFilter = budgetsViewModel::onSelectFilter,
            onSelectSortField = budgetsViewModel::onSelectSortField,
            onToggleSortDirection = budgetsViewModel::onToggleSortDirection,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BudgetsScreen(
    uiState: BudgetsUiState,
    onAddBudget: () -> Unit,
    onCreateBudgetForCategory: (Long, BigDecimal) -> Unit,
    onBudgetClick: (Long) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToCurrentMonth: () -> Unit,
    onSelectFilter: (BudgetHealthFilter) -> Unit,
    onSelectSortField: (BudgetSortField) -> Unit,
    onToggleSortDirection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val listState = rememberLazyListState()
    val emptyScrollState = rememberScrollState()
    val isEmptyState = !uiState.isLoading && !uiState.hasBudgets

    val isScrolled by remember(isEmptyState) {
        derivedStateOf {
            if (isEmptyState) {
                emptyScrollState.value > 0
            } else {
                (listState.firstVisibleItemIndex > 0) || (listState.firstVisibleItemScrollOffset > 0)
            }
        }
    }

    val configuration = LocalConfiguration.current
    val locale = remember(configuration) {
        val configLocale = configuration.locales[0]
        if ((configLocale != null) && configLocale.country.isNotEmpty()) {
            configLocale
        } else {
            Locale.getDefault()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ChremaTopAppBar(
                title = stringResource(R.string.budgets_title),
                isScrolled = isScrolled,
                actions = {
                    AnimatedVisibility(
                        visible = uiState.hasBudgets && !uiState.isViewingCurrentMonth,
                        enter = fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()) +
                            scaleIn(
                                initialScale = 0.92f,
                                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                            ),
                        exit = fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()) +
                            scaleOut(
                                targetScale = 0.92f,
                                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                            ),
                    ) {
                        FilledTonalButton(
                            onClick = onJumpToCurrentMonth,
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(
                                horizontal = spacing.compactButtonHorizontal,
                                vertical = spacing.none,
                            ),
                            modifier = Modifier
                                .padding(end = spacing.topBarActionEnd)
                                .height(36.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_calendar_today),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(spacing.compactGap))
                            Text(
                                text = stringResource(R.string.budgets_jump_to_current_month),
                                style = MaterialTheme.typography.labelLargeEmphasized,
                                maxLines = 1,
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

                !uiState.hasBudgets -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(emptyScrollState)
                            .padding(
                                start = spacing.screenHorizontal,
                                end = spacing.screenHorizontal,
                                top = spacing.screenTop,
                                bottom = spacing.screenBottom,
                            ),
                        verticalArrangement = if (uiState.unbudgetedInsights.isEmpty()) {
                            Arrangement.Center
                        } else {
                            Arrangement.spacedBy(spacing.sectionGap)
                        },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        ChremaEmptyState(
                            iconRes = R.drawable.ic_budgets_outlined,
                            title = stringResource(R.string.budgets_empty_title),
                            description = stringResource(R.string.budgets_empty_subtitle),
                            primaryAction = ChremaEmptyStateAction(
                                label = stringResource(R.string.budgets_new_button),
                                onClick = onAddBudget,
                                iconRes = R.drawable.ic_add,
                            ),
                            colors = ChremaEmptyStateDefaults.colors(),
                            badgePolygons = ChremaEmptyStateDefaults.PrimaryPolygons,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        if (uiState.unbudgetedInsights.isNotEmpty()) {
                            UnbudgetedSpendingSection(
                                insights = uiState.unbudgetedInsights,
                                locale = locale,
                                onCreateBudget = onCreateBudgetForCategory,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = spacing.screenHorizontal,
                            end = spacing.screenHorizontal,
                            top = spacing.sm,
                            bottom = spacing.fabScrollBottom,
                        ),
                        verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
                    ) {
                        item(key = "month_switcher") {
                            BudgetMonthSwitcherBar(
                                selectedMonth = uiState.selectedMonth,
                                currentMonth = uiState.currentMonth,
                                locale = locale,
                                onPreviousMonth = onPreviousMonth,
                                onNextMonth = onNextMonth,
                            )
                        }

                        uiState.overview?.let { overview ->
                            item(key = "budget_hero_overview") {
                                BudgetHeroOverviewCard(
                                    overview = overview,
                                    locale = locale,
                                )
                            }
                        }

                        item(key = "health_filter") {
                            BudgetHealthFilterRow(
                                overview = uiState.overview,
                                selectedFilter = uiState.selectedFilter,
                                onSelectFilter = onSelectFilter,
                            )
                        }

                        if (uiState.visibleBudgets.isEmpty()) {
                            item(key = "filter_empty") {
                                ChremaEmptyState(
                                    iconRes = R.drawable.ic_search,
                                    title = stringResource(R.string.budgets_filter_empty_title),
                                    description = stringResource(R.string.budgets_filter_empty_subtitle),
                                    primaryAction = ChremaEmptyStateAction(
                                        label = stringResource(R.string.budgets_filter_reset),
                                        onClick = { onSelectFilter(BudgetHealthFilter.ALL) },
                                    ),
                                    size = ChremaEmptyStateSize.Compact,
                                    colors = ChremaEmptyStateDefaults.tertiaryColors(),
                                    badgePolygons = ChremaEmptyStateDefaults.TertiaryPolygons,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        } else {
                            item(key = "budgets_section_list") {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(spacing.connectedCardGap),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = spacing.xs),
                                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.budgets_section_your_budgets),
                                            style = MaterialTheme.typography.titleMediumEmphasized,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(start = spacing.sectionHeaderInset),
                                        )

                                        BudgetSortControl(
                                            sortField = uiState.sortField,
                                            sortDirection = uiState.sortDirection,
                                            onSelectSortField = onSelectSortField,
                                            onToggleSortDirection = onToggleSortDirection,
                                        )
                                    }

                                    uiState.visibleBudgets.forEachIndexed { index, item ->
                                        BudgetProgressCard(
                                            item = item,
                                            locale = locale,
                                            shape = budgetListRowShape(
                                                index = index,
                                                count = uiState.visibleBudgets.size,
                                            ),
                                            onClick = { onBudgetClick(item.budget.id) },
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.unbudgetedInsights.isNotEmpty()) {
                            item(key = "unbudgeted_spending") {
                                UnbudgetedSpendingSection(
                                    insights = uiState.unbudgetedInsights,
                                    locale = locale,
                                    onCreateBudget = onCreateBudgetForCategory,
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = uiState.hasBudgets,
            enter = fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()) +
                scaleIn(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()),
            exit = fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()) +
                scaleOut(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = spacing.fabMargin, bottom = spacing.fabMargin),
        ) {
            SmallExtendedFloatingActionButton(
                onClick = onAddBudget,
                expanded = !isScrolled,
                icon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = null,
                    )
                },
                text = {
                    Text(text = stringResource(R.string.budgets_new_button))
                },
                modifier = Modifier.animateFloatingActionButton(
                    visible = uiState.hasBudgets,
                    alignment = Alignment.BottomEnd,
                ),
            )
        }
    }
}

@Composable
private fun BudgetMonthSwitcherBar(
    selectedMonth: YearMonth,
    currentMonth: YearMonth,
    locale: Locale,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val hapticFeedback = LocalHapticFeedback.current
    val prevLabel = stringResource(R.string.budgets_previous_month)
    val nextLabel = stringResource(R.string.budgets_next_month)
    val motionScheme = MaterialTheme.motionScheme

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedContent(
            targetState = selectedMonth,
            transitionSpec = {
                val isForward = targetState.isAfter(initialState)
                val spatial = motionScheme.fastSpatialSpec<IntOffset>()
                val effects = motionScheme.fastEffectsSpec<Float>()
                val enterOffset: (Int) -> Int = { width -> if (isForward) width / 4 else -width / 4 }
                val exitOffset: (Int) -> Int = { width -> if (isForward) -width / 4 else width / 4 }
                (slideInHorizontally(animationSpec = spatial, initialOffsetX = enterOffset) +
                    fadeIn(animationSpec = effects))
                    .togetherWith(
                        slideOutHorizontally(animationSpec = spatial, targetOffsetX = exitOffset) +
                            fadeOut(animationSpec = effects),
                    )
                    .using(SizeTransform(clip = false))
            },
            label = "budgetMonthDisplay",
            modifier = Modifier
                .weight(1f)
                .padding(start = spacing.sectionHeaderInset),
        ) { month ->
            val monthLabel = formatMonthHeader(yearMonth = month, locale = locale)
            val monthDelta = ChronoUnit.MONTHS.between(currentMonth, month)
            val isCurrent = monthDelta == 0L
            val relativeLabel = when {
                isCurrent -> stringResource(R.string.budgets_month_current)
                monthDelta == -1L -> stringResource(R.string.budgets_month_previous)
                monthDelta == 1L -> stringResource(R.string.budgets_month_next)
                monthDelta < -1L -> {
                    val count = (-monthDelta).toInt()
                    pluralStringResource(R.plurals.budgets_months_ago, count, count)
                }

                else -> {
                    val count = monthDelta.toInt()
                    pluralStringResource(R.plurals.budgets_months_ahead, count, count)
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(spacing.xxs),
            ) {
                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.compactGap),
                ) {
                    if (isCurrent) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                    Text(
                        text = relativeLabel,
                        style = if (isCurrent) {
                            MaterialTheme.typography.labelMediumEmphasized
                        } else {
                            MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum",
                            )
                        },
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        ButtonGroup(
            overflowIndicator = { menuState ->
                ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
            },
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        ) {
            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    FilledTonalButton(
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPreviousMonth()
                        },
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
                    val interactionSource = remember { MutableInteractionSource() }
                    FilledTonalButton(
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNextMonth()
                        },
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
}

@Composable
private fun BudgetHeroOverviewCard(
    overview: BudgetsOverviewSummary,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val statusPalette = budgetStatusPalette(overview.overallStatus)
    val animatedRingProgress by animateFloatAsState(
        targetValue = overview.progressFraction,
        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "budgetHeroRingProgress",
    )

    val headlineAmount = remember(overview.totalRemaining, overview.overrunAmount, overview.isOverBudget, locale) {
        formatCurrency(
            amount = if (overview.isOverBudget) overview.overrunAmount else overview.totalRemaining.coerceAtLeast(BigDecimal.ZERO),
            locale = locale,
        )
    }
    val formattedSpent = remember(overview.totalSpent, locale) {
        formatCurrency(amount = overview.totalSpent, locale = locale)
    }
    val formattedLimit = remember(overview.totalEffectiveLimit, locale) {
        formatCurrency(amount = overview.totalEffectiveLimit, locale = locale)
    }
    val formattedDailySafe = remember(overview.dailySafeSpend, locale) {
        formatCurrency(amount = overview.dailySafeSpend, locale = locale)
    }
    val formattedProjected = remember(overview.projectedSpend, locale) {
        overview.projectedSpend?.let { formatCurrency(amount = it, locale = locale) }
    }

    val density = LocalDensity.current
    val ringStroke = remember(density) {
        Stroke(width = with(density) { 4.5.dp.toPx() }, cap = StrokeCap.Round)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = HeroCardShape,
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
                        status = overview.overallStatus,
                        palette = statusPalette,
                    )

                    Text(
                        text = stringResource(
                            if (overview.isOverBudget) {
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
                        color = if (overview.isOverBudget) {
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
                            formattedLimit,
                        ),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box(
                    modifier = Modifier.size(88.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularWavyProgressIndicator(
                        progress = { animatedRingProgress },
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
                        text = stringResource(R.string.budgets_hero_used_percent, overview.usagePercent),
                        style = MaterialTheme.typography.titleMediumEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                BudgetPaceProgressBar(
                    progress = overview.progressFraction,
                    timeProgress = overview.timeProgressRatio,
                    showPaceMarker = overview.isCurrentMonth,
                    indicatorColor = statusPalette.indicator,
                    trackColor = statusPalette.track,
                    thickness = 8.dp,
                    animateWave = true,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (overview.usesOverallCap) {
                            stringResource(R.string.budgets_hero_overall_cap_caption)
                        } else {
                            pluralStringResource(
                                R.plurals.budgets_hero_active_count,
                                overview.activeBudgetCount,
                                overview.activeBudgetCount,
                            )
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )

                    Text(
                        text = when {
                            overview.isCurrentMonth -> pluralStringResource(
                                R.plurals.budgets_days_left,
                                overview.remainingDaysInMonth,
                                overview.remainingDaysInMonth,
                            )

                            overview.isPastMonth -> stringResource(R.string.budgets_hero_cycle_ended)
                            else -> stringResource(R.string.budgets_hero_cycle_upcoming)
                        },
                        style = MaterialTheme.typography.labelMediumEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(spacing.connectedCardGap),
            ) {
                HeroMetricTile(
                    label = stringResource(R.string.budgets_hero_metric_spent),
                    value = formattedSpent,
                    supporting = stringResource(R.string.budgets_hero_used_percent, overview.usagePercent),
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    shape = MetricLeftShape,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )

                HeroMetricTile(
                    label = stringResource(R.string.budgets_hero_metric_daily_safe),
                    value = if (overview.isPastMonth) "—" else formattedDailySafe,
                    supporting = when {
                        overview.isPastMonth -> stringResource(R.string.budgets_hero_cycle_ended)
                        overview.isFutureMonth -> stringResource(R.string.budgets_hero_cycle_upcoming)
                        else -> pluralStringResource(
                            R.plurals.budgets_days_left,
                            overview.remainingDaysInMonth,
                            overview.remainingDaysInMonth,
                        )
                    },
                    valueColor = MaterialTheme.colorScheme.primary,
                    shape = MetricMiddleShape,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )

                val projectedVariance = overview.projectedVariance
                val projectedIsOver = (projectedVariance != null) && (projectedVariance < BigDecimal.ZERO)
                val projectedSupporting = when {
                    projectedVariance == null -> stringResource(R.string.budgets_hero_projected_pending)
                    projectedIsOver -> stringResource(
                        R.string.budgets_hero_projected_over,
                        formatCurrency(amount = projectedVariance.abs(), locale = locale),
                    )

                    else -> stringResource(
                        R.string.budgets_hero_projected_under,
                        formatCurrency(amount = projectedVariance, locale = locale),
                    )
                }

                HeroMetricTile(
                    label = stringResource(R.string.budgets_hero_metric_projected),
                    value = formattedProjected ?: "—",
                    supporting = projectedSupporting,
                    valueColor = if (projectedIsOver) {
                        ChremaThemeDefaults.extendedColors.expense
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    shape = MetricRightShape,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
        }
    }
}

@Composable
private fun HeroMetricTile(
    label: String,
    value: String,
    supporting: String,
    valueColor: Color,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    Surface(
        modifier = modifier,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.md, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.xxs),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmallEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = valueColor,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 11.sp,
                    maxFontSize = 14.sp,
                ),
            )
            Text(
                text = supporting,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 9.sp,
                    maxFontSize = 11.sp,
                ),
            )
        }
    }
}

@Composable
private fun BudgetHealthFilterRow(
    overview: BudgetsOverviewSummary?,
    selectedFilter: BudgetHealthFilter,
    onSelectFilter: (BudgetHealthFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val filterOptions = remember(overview, selectedFilter) {
        buildList {
            add(BudgetHealthFilter.ALL to (overview?.activeBudgetCount ?: 0))
            if (((overview?.overBudgetCount ?: 0) > 0) || (selectedFilter == BudgetHealthFilter.OVER_BUDGET)) {
                add(BudgetHealthFilter.OVER_BUDGET to (overview?.overBudgetCount ?: 0))
            }
            if (((overview?.attentionCount ?: 0) > 0) || (selectedFilter == BudgetHealthFilter.ATTENTION)) {
                add(BudgetHealthFilter.ATTENTION to (overview?.attentionCount ?: 0))
            }
            add(BudgetHealthFilter.ON_TRACK to (overview?.onTrackCount ?: 0))
        }
    }

    ButtonGroup(
        overflowIndicator = { menuState ->
            ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
        },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
    ) {
        filterOptions.forEachIndexed { index, (filter, count) ->
            val isSelected = selectedFilter == filter
            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    val baseLabel = stringResource(
                        when (filter) {
                            BudgetHealthFilter.ALL -> R.string.budgets_filter_all
                            BudgetHealthFilter.OVER_BUDGET -> R.string.budgets_filter_over
                            BudgetHealthFilter.ATTENTION -> R.string.budgets_filter_attention
                            BudgetHealthFilter.ON_TRACK -> R.string.budgets_filter_on_track
                        },
                    )
                    val shapes = when {
                        filterOptions.size <= 1 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        index == filterOptions.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    FilledTonalToggleButton(
                        checked = isSelected,
                        onCheckedChange = { onSelectFilter(filter) },
                        buttonSize = ToggleButtonSize.ExtraSmall,
                        shapes = shapes,
                        colors = FilledTonalToggleButtonDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                        contentPadding = PaddingValues(
                            horizontal = spacing.sm,
                            vertical = spacing.none,
                        ),
                        interactionSource = interactionSource,
                        modifier = Modifier
                            .animateWidth(
                                interactionSource = interactionSource,
                                compressionLimit = spacing.xs,
                            )
                            .semantics { role = Role.RadioButton },
                    ) {
                        Text(
                            text = "$baseLabel · $count",
                            style = MaterialTheme.typography.labelMediumEmphasized.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                menuContent = { state ->
                    val baseLabel = stringResource(
                        when (filter) {
                            BudgetHealthFilter.ALL -> R.string.budgets_filter_all
                            BudgetHealthFilter.OVER_BUDGET -> R.string.budgets_filter_over
                            BudgetHealthFilter.ATTENTION -> R.string.budgets_filter_attention
                            BudgetHealthFilter.ON_TRACK -> R.string.budgets_filter_on_track
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(text = "$baseLabel · $count") },
                        onClick = {
                            onSelectFilter(filter)
                            state.dismiss()
                        },
                    )
                },
            )
        }
    }
}

@Composable
private fun BudgetSortControl(
    sortField: BudgetSortField,
    sortDirection: BudgetSortDirection,
    onSelectSortField: (BudgetSortField) -> Unit,
    onToggleSortDirection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val hapticFeedback = LocalHapticFeedback.current
    var menuExpanded by remember { mutableStateOf(value = false) }

    val isFieldHighlighted = (sortField != BudgetSortField.PRIORITY) || menuExpanded
    val isDirectionReversed = sortDirection != sortField.defaultDirection
    val isAscending = sortDirection == BudgetSortDirection.ASCENDING

    val fieldContainerColor by animateColorAsState(
        targetValue = if (isFieldHighlighted) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "budgetSortFieldContainerColor",
    )
    val fieldContentColor by animateColorAsState(
        targetValue = if (isFieldHighlighted) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "budgetSortFieldContentColor",
    )

    val orderContainerColor by animateColorAsState(
        targetValue = if (isDirectionReversed) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "budgetSortOrderContainerColor",
    )
    val orderContentColor by animateColorAsState(
        targetValue = if (isDirectionReversed) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "budgetSortOrderContentColor",
    )

    val chevronRotation by animateFloatAsState(
        targetValue = if (menuExpanded) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "budgetSortChevronRotation",
    )
    val arrowRotation by animateFloatAsState(
        targetValue = if (isAscending) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "budgetSortArrowRotation",
    )

    val currentFieldLabel = stringResource(sortField.labelRes())
    val fieldDescription = stringResource(
        R.string.budgets_sort_field_description,
        currentFieldLabel,
    )
    val orderDescription = stringResource(sortField.directionDescriptionRes(sortDirection))
    val fields = BudgetSortField.entries

    Box(modifier = modifier) {
        SplitButtonLayout(
            leadingButton = {
                SplitButtonDefaults.TonalLeadingButton(
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        menuExpanded = !menuExpanded
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = fieldContainerColor,
                        contentColor = fieldContentColor,
                    ),
                    shapes = SplitButtonDefaults.leadingButtonShapesFor(
                        SplitButtonDefaults.SmallContainerHeight,
                    ),
                    contentPadding = PaddingValues(
                        start = spacing.compactButtonHorizontal,
                        end = spacing.sm,
                    ),
                    modifier = Modifier
                        .animateContentSize(
                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                        )
                        .semantics { contentDescription = fieldDescription },
                ) {
                    val motionScheme = MaterialTheme.motionScheme
                    AnimatedContent(
                        targetState = sortField,
                        transitionSpec = {
                            val spatial = motionScheme.fastSpatialSpec<IntOffset>()
                            val effects = motionScheme.fastEffectsSpec<Float>()
                            (slideInVertically(animationSpec = spatial) { height -> height / 2 } +
                                fadeIn(animationSpec = effects))
                                .togetherWith(
                                    slideOutVertically(animationSpec = spatial) { height -> -height / 2 } +
                                        fadeOut(animationSpec = effects),
                                )
                                .using(SizeTransform(clip = false))
                        },
                        label = "budgetSortFieldLabel",
                    ) { field ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.compactGap),
                        ) {
                            Icon(
                                painter = painterResource(field.iconRes()),
                                contentDescription = null,
                                modifier = Modifier.size(17.dp),
                            )
                            Text(
                                text = stringResource(field.labelRes()),
                                style = if (field != BudgetSortField.PRIORITY) {
                                    MaterialTheme.typography.labelLargeEmphasized
                                } else {
                                    MaterialTheme.typography.labelLarge
                                },
                                maxLines = 1,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(spacing.xs))

                    Icon(
                        painter = painterResource(R.drawable.ic_keyboard_arrow_down),
                        contentDescription = null,
                        modifier = Modifier
                            .size(16.dp)
                            .graphicsLayer { rotationZ = chevronRotation },
                    )
                }
            },
            trailingButton = {
                SplitButtonDefaults.TonalTrailingButton(
                    checked = isDirectionReversed,
                    onCheckedChange = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleSortDirection()
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = orderContainerColor,
                        contentColor = orderContentColor,
                    ),
                    shapes = SplitButtonDefaults.trailingButtonShapesFor(
                        SplitButtonDefaults.SmallContainerHeight,
                    ),
                    modifier = Modifier.semantics {
                        contentDescription = orderDescription
                    },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_downward),
                        contentDescription = null,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { rotationZ = arrowRotation },
                    )
                }
            },
        )

        DropdownMenuPopup(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            popupPositionProvider = MenuDefaults.rememberDropdownMenuPopupPositionProvider(
                dropdownMenuAnchorPosition = MenuAnchorPosition.Below,
                offset = DpOffset(
                    x = spacing.none,
                    y = spacing.xs,
                ),
            ),
            modifier = Modifier.padding(
                start = spacing.dropdownMenuShadowHorizontal,
                top = spacing.dropdownMenuShadowTop,
                end = spacing.dropdownMenuShadowHorizontal,
                bottom = spacing.dropdownMenuShadowBottom,
            ),
        ) {
            DropdownMenuGroup(
                shapes = MenuDefaults.groupShape(index = 0, count = 1),
                modifier = Modifier.widthIn(min = 240.dp),
            ) {
                fields.forEachIndexed { index, field ->
                    val isSelected = field == sortField
                    SelectableDropdownMenuItem(
                        selected = isSelected,
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            menuExpanded = false
                            onSelectSortField(field)
                        },
                        text = {
                            Text(
                                text = stringResource(field.labelRes()),
                                style = if (isSelected) {
                                    MaterialTheme.typography.titleSmallEmphasized
                                } else {
                                    MaterialTheme.typography.titleSmall
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        supportingText = {
                            Text(
                                text = stringResource(field.descriptionRes()),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        shapes = MenuDefaults.itemShape(index = index, count = fields.size),
                        colors = MenuDefaults.selectableItemColors(),
                        leadingIcon = {
                            Icon(
                                painter = painterResource(field.iconRes()),
                                contentDescription = null,
                                modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                            )
                        },
                        selectedLeadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun BudgetProgressCard(
    item: BudgetProgressItem,
    locale: Locale,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val tonePalette = budgetTonePalette(
        tone = item.budget.accentTone,
        customColorArgb = item.budget.customAccentColorArgb,
    )
    val statusPalette = budgetStatusPalette(item.status)

    val formattedSpent = remember(item.spent, locale) {
        formatCurrency(amount = item.spent, locale = locale)
    }
    val formattedLimit = remember(item.effectiveLimit, locale) {
        formatCurrency(amount = item.effectiveLimit, locale = locale)
    }
    val formattedRemainingOrOver = remember(item.remaining, item.overrunAmount, item.isOverBudget, locale) {
        if (item.isOverBudget) {
            formatCurrency(amount = item.overrunAmount, locale = locale)
        } else {
            formatCurrency(amount = item.remaining.coerceAtLeast(BigDecimal.ZERO), locale = locale)
        }
    }
    val formattedDailySafe = remember(item.dailySafeSpend, locale) {
        formatCurrency(amount = item.dailySafeSpend, locale = locale)
    }
    val formattedRollover = remember(item.rolloverAmount, locale) {
        if (item.rolloverAmount > BigDecimal.ZERO) {
            formatCurrency(amount = item.rolloverAmount, locale = locale)
        } else {
            null
        }
    }

    val scopeText = when {
        item.budget.isAllExpenses -> stringResource(R.string.budgets_card_all_expenses)
        item.budget.categories.size == 1 -> item.budget.categories.first().name
        else -> pluralStringResource(
            R.plurals.budgets_card_category_count,
            item.budget.categories.size,
            item.budget.categories.size,
        )
    }
    val periodLabel = stringResource(item.budget.period.labelRes())
    val monogram = remember(item.budget.name) {
        item.budget.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "B"
    }

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.listItemContentGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = tonePalette.container,
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = monogram,
                            style = MaterialTheme.typography.titleMediumEmphasized,
                            color = tonePalette.onContainer,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                ) {
                    Text(
                        text = item.budget.name,
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.compactGap),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "$periodLabel · $scopeText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )

                        if (formattedRollover != null) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Row(
                                    modifier = Modifier.padding(
                                        horizontal = spacing.badgeHorizontal,
                                        vertical = spacing.badgeVertical,
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_autorenew),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.budgets_card_rollover_badge, formattedRollover),
                                        style = MaterialTheme.typography.labelSmallEmphasized.copy(
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                BudgetStatusBadge(
                    status = item.status,
                    palette = statusPalette,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = stringResource(R.string.budgets_hero_spent_of, formattedSpent, formattedLimit),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                Spacer(modifier = Modifier.width(spacing.sm))

                Text(
                    text = if (item.isOverBudget) {
                        stringResource(R.string.budgets_card_over_suffix, formattedRemainingOrOver)
                    } else {
                        stringResource(R.string.budgets_card_left_suffix, formattedRemainingOrOver)
                    },
                    style = MaterialTheme.typography.titleMediumEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (item.isOverBudget) {
                        ChremaThemeDefaults.extendedColors.expense
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                )
            }

            BudgetPaceProgressBar(
                progress = item.progressFraction,
                timeProgress = item.window.timeProgressRatio,
                showPaceMarker = item.window.isCurrentCycle,
                indicatorColor = statusPalette.indicator,
                trackColor = statusPalette.track,
                thickness = 7.dp,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val leftMeta = when {
                    !item.window.isCurrentCycle -> formatCycleWindowCompact(
                        period = item.budget.period,
                        window = item.window,
                        locale = locale,
                        resetDay = item.budget.resetDay,
                        resetMonth = item.budget.resetMonth,
                    )

                    item.budget.period == BudgetPeriod.DAILY -> formatCycleWindowCompact(
                        period = item.budget.period,
                        window = item.window,
                        locale = locale,
                    )

                    item.isOverBudget -> pluralStringResource(
                        R.plurals.budgets_days_left,
                        item.window.remainingDays,
                        item.window.remainingDays,
                    )

                    else -> {
                        val safeText = stringResource(R.string.budgets_hero_per_day, formattedDailySafe)
                        "${stringResource(R.string.budgets_hero_metric_daily_safe)}: $safeText"
                    }
                }

                Text(
                    text = leftMeta,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                val rightMeta = buildString {
                    append(
                        pluralStringResource(
                            R.plurals.budgets_card_tx_count,
                            item.transactionCount,
                            item.transactionCount,
                        ),
                    )
                    if (
                        item.window.isCurrentCycle &&
                        !item.isOverBudget &&
                        (item.budget.period != BudgetPeriod.DAILY)
                    ) {
                        append(" · ")
                        append(
                            pluralStringResource(
                                R.plurals.budgets_days_left,
                                item.window.remainingDays,
                                item.window.remainingDays,
                            ),
                        )
                    }
                }
                Text(
                    text = rightMeta,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun BudgetStatusBadge(
    status: BudgetHealthStatus,
    palette: BudgetStatusPalette,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = palette.badgeContainer,
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = spacing.badgeHorizontal,
                vertical = spacing.xs,
            ),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (status != BudgetHealthStatus.ON_TRACK) {
                Icon(
                    painter = painterResource(
                        if (status == BudgetHealthStatus.OVER_BUDGET) {
                            R.drawable.ic_warning
                        } else {
                            R.drawable.ic_trending_up
                        },
                    ),
                    contentDescription = null,
                    tint = palette.badgeContent,
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = stringResource(status.labelRes()),
                style = MaterialTheme.typography.labelSmallEmphasized,
                color = palette.badgeContent,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun UnbudgetedSpendingSection(
    insights: List<UnbudgetedCategoryInsight>,
    locale: Locale,
    onCreateBudget: (Long, BigDecimal) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val visibleInsights = remember(insights) { insights.take(5) }
    val totalUnbudgeted = remember(insights) {
        insights.fold(BigDecimal.ZERO) { acc, insight -> acc.add(insight.spent) }
    }
    val formattedTotal = remember(totalUnbudgeted, locale) {
        formatCurrency(amount = totalUnbudgeted, locale = locale)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.connectedCardGap),
    ) {
        Column(
            modifier = Modifier.padding(
                start = spacing.sectionHeaderInset,
                bottom = spacing.xs,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.xxs),
        ) {
            Text(
                text = stringResource(R.string.budgets_unbudgeted_title),
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(
                    R.string.budgets_unbudgeted_subtitle,
                    formattedTotal,
                ),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        visibleInsights.forEachIndexed { index, insight ->
            val formattedSpent = remember(insight.spent, locale) {
                formatCurrency(amount = insight.spent, locale = locale)
            }
            val countText = pluralStringResource(
                R.plurals.budgets_card_tx_count,
                insight.transactionCount,
                insight.transactionCount,
            )

            SegmentedListItem(
                onClick = { onCreateBudget(insight.category.id, insight.suggestedLimit) },
                shapes = ListItemDefaults.segmentedShapes(
                    index = index,
                    count = visibleInsights.size,
                ),
                colors = ListItemDefaults.segmentedColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
                contentPadding = spacing.listItemContentPadding,
                verticalAlignment = Alignment.CenterVertically,
                leadingContent = {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.ic_category),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
                supportingContent = {
                    Text(
                        text = "$formattedSpent · $countText",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                trailingContent = {
                    FilledTonalButton(
                        onClick = { onCreateBudget(insight.category.id, insight.suggestedLimit) },
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = spacing.compactButtonContentPadding,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(spacing.xs))
                        Text(
                            text = stringResource(R.string.budgets_unbudgeted_create_action),
                            style = MaterialTheme.typography.labelMediumEmphasized,
                        )
                    }
                },
            ) {
                Text(
                    text = insight.category.name,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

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
        accentTone = BudgetAccentTone.EMERALD,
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
        accentTone = BudgetAccentTone.GOLD,
        note = "",
        startDate = LocalDate.of(2026, 10, 1),
        createdAt = 0L,
        categories = listOf(TransactionCategory(2, "Food & Dining", TransactionType.EXPENSE)),
    )
    val items = listOf(
        BudgetProgressItem(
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
            matchingTransactions = emptyList(),
        ),
        BudgetProgressItem(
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
            matchingTransactions = emptyList(),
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
                    allBudgets = items,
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
