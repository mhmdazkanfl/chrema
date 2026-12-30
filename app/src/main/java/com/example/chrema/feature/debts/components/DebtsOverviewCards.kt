package com.example.chrema.feature.debts.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.formatSignedCurrency
import com.example.chrema.core.format.formatWholePercent
import com.example.chrema.feature.debts.analytics.CounterpartyNetSummary
import com.example.chrema.feature.debts.analytics.DebtDirectionFilter
import com.example.chrema.feature.debts.analytics.DebtsPortfolioSummary
import com.example.chrema.ui.theme.ChremaThemeDefaults
import com.example.chrema.ui.theme.ChremaTileShapes
import java.math.BigDecimal
import java.util.Locale

private const val COLLAPSED_PEOPLE_LIMIT = 4
private val PERSON_SELECT_INDICATOR_SIZE = 20.dp
private val PERSON_SELECT_CHECK_SIZE = 13.dp

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun DebtsPortfolioHeroCard(
    portfolio: DebtsPortfolioSummary,
    selectedDirection: DebtDirectionFilter,
    isValuesVisible: Boolean,
    locale: Locale,
    onSelectDirection: (DebtDirectionFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val extended = ChremaThemeDefaults.extendedColors
    val hiddenText = stringResource(R.string.home_balance_hidden)
    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    val formattedNet = remember(portfolio.netPosition, locale) {
        formatSignedCurrency(portfolio.netPosition, locale)
    }
    val formattedReceivable = remember(portfolio.totalReceivable, locale) {
        formatCurrency(portfolio.totalReceivable, locale)
    }
    val formattedPayable = remember(portfolio.totalPayable, locale) {
        formatCurrency(portfolio.totalPayable, locale)
    }
    val formattedSettledAmount = remember(portfolio.totalSettledAmount, locale) {
        formatCurrency(portfolio.totalSettledAmount, locale)
    }
    val formattedSettlementPercent = remember(portfolio.overallSettlementProgress, locale) {
        portfolio.overallSettlementProgress?.let { formatWholePercent(it, locale) }
    }
    val formattedNetWorthImpact = remember(portfolio.netWorthNetImpact, locale) {
        formatSignedCurrency(portfolio.netWorthNetImpact, locale)
    }

    val netColor = when {
        portfolio.netPosition > BigDecimal.ZERO -> extended.income
        portfolio.netPosition < BigDecimal.ZERO -> extended.expense
        else -> MaterialTheme.colorScheme.onSurface
    }
    val netHintRes = when {
        portfolio.netPosition > BigDecimal.ZERO -> R.string.debts_hero_net_lender_hint
        portfolio.netPosition < BigDecimal.ZERO -> R.string.debts_hero_net_borrower_hint
        else -> R.string.debts_hero_net_even_hint
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.heroCardPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.debts_hero_net_position_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (portfolio.overdueCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.errorContainer,
                        ) {
                            Text(
                                text = pluralStringResource(
                                    R.plurals.debts_hero_overdue_badge,
                                    portfolio.overdueCount,
                                    portfolio.overdueCount,
                                ),
                                style = MaterialTheme.typography.labelSmallEmphasized.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(spacing.badgeContentPadding),
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = pluralStringResource(
                                R.plurals.debts_hero_open_count,
                                portfolio.openCount,
                                portfolio.openCount,
                            ),
                            style = MaterialTheme.typography.labelSmallEmphasized.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(spacing.badgeContentPadding),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
                AnimatedContent(
                    targetState = isValuesVisible,
                    transitionSpec = {
                        fadeIn(animationSpec = fadeSpec) togetherWith fadeOut(animationSpec = fadeSpec)
                    },
                    label = "debtsHeroNetPosition",
                ) { visible ->
                    Text(
                        text = if (visible) formattedNet else hiddenText,
                        style = MaterialTheme.typography.displaySmallEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (visible) netColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = 22.sp,
                            maxFontSize = 36.sp,
                            stepSize = 2.sp,
                        ),
                    )
                }

                Text(
                    text = stringResource(netHintRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(spacing.connectedCardGap),
            ) {
                DebtHeroDirectionTile(
                    label = stringResource(R.string.debts_hero_receivable_label),
                    amountText = if (isValuesVisible) formattedReceivable else hiddenText,
                    countText = pluralStringResource(
                        R.plurals.debts_hero_open_count,
                        portfolio.openReceivableCount,
                        portfolio.openReceivableCount,
                    ),
                    iconRes = R.drawable.ic_income,
                    accentColor = extended.income,
                    selectedContainerColor = extended.incomeContainer,
                    selectedContentColor = extended.onIncomeContainer,
                    isSelected = selectedDirection == DebtDirectionFilter.RECEIVABLE,
                    shape = ChremaTileShapes.ConnectedLeft,
                    onClick = {
                        val next = if (selectedDirection == DebtDirectionFilter.RECEIVABLE) {
                            DebtDirectionFilter.ALL
                        } else {
                            DebtDirectionFilter.RECEIVABLE
                        }
                        onSelectDirection(next)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )

                DebtHeroDirectionTile(
                    label = stringResource(R.string.debts_hero_payable_label),
                    amountText = if (isValuesVisible) formattedPayable else hiddenText,
                    countText = pluralStringResource(
                        R.plurals.debts_hero_open_count,
                        portfolio.openPayableCount,
                        portfolio.openPayableCount,
                    ),
                    iconRes = R.drawable.ic_expense,
                    accentColor = extended.expense,
                    selectedContainerColor = extended.expenseContainer,
                    selectedContentColor = extended.onExpenseContainer,
                    isSelected = selectedDirection == DebtDirectionFilter.PAYABLE,
                    shape = ChremaTileShapes.ConnectedRight,
                    onClick = {
                        val next = if (selectedDirection == DebtDirectionFilter.PAYABLE) {
                            DebtDirectionFilter.ALL
                        } else {
                            DebtDirectionFilter.PAYABLE
                        }
                        onSelectDirection(next)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }

            if ((portfolio.overallSettlementProgress != null) && (formattedSettlementPercent != null) &&
                (portfolio.totalSettledAmount > BigDecimal.ZERO)
            ) {
                val animatedProgress by animateFloatAsState(
                    targetValue = portfolio.overallSettlementProgress,
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    label = "debtsOverallSettlementProgress",
                )
                val isProgressActive = (portfolio.overallSettlementProgress > 0f) &&
                    (portfolio.overallSettlementProgress < 1f)

                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(
                                R.string.debts_hero_settlement_progress_label,
                                formattedSettlementPercent,
                            ),
                            style = MaterialTheme.typography.labelLargeEmphasized.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(
                                R.string.debts_hero_settlement_progress_amount,
                                if (isValuesVisible) formattedSettledAmount else hiddenText,
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    LinearWavyProgressIndicator(
                        progress = { animatedProgress },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        waveSpeed = if (isProgressActive) 10.dp else 0.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (portfolio.netWorthExcludedCount > 0) {
                Text(
                    text = pluralStringResource(
                        R.plurals.debts_hero_net_worth_excluded,
                        portfolio.netWorthExcludedCount,
                        portfolio.netWorthExcludedCount,
                        if (isValuesVisible) formattedNetWorthImpact else hiddenText,
                    ),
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

@Composable
private fun DebtHeroDirectionTile(
    label: String,
    amountText: String,
    countText: String,
    iconRes: Int,
    accentColor: Color,
    selectedContainerColor: Color,
    selectedContentColor: Color,
    isSelected: Boolean,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) selectedContainerColor else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "debtHeroTileContainer",
    )
    val valueColor by animateColorAsState(
        targetValue = if (isSelected) selectedContentColor else accentColor,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "debtHeroTileValueColor",
    )
    val labelColor by animateColorAsState(
        targetValue = if (isSelected) selectedContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "debtHeroTileLabelColor",
    )

    Surface(
        onClick = onClick,
        shape = shape,
        color = containerColor,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = valueColor,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Text(
                text = amountText,
                style = MaterialTheme.typography.titleMediumEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = valueColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 13.sp,
                    maxFontSize = 17.sp,
                    stepSize = 1.sp,
                ),
            )

            Text(
                text = countText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun DebtDueHighlightsCard(
    portfolio: DebtsPortfolioSummary,
    isValuesVisible: Boolean,
    locale: Locale,
    onDebtClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val nextDue = portfolio.nextDueSummary ?: return
    if ((portfolio.overdueCount == 0) && (portfolio.dueSoonCount == 0)) return

    val spacing = ChremaThemeDefaults.spacing
    val extended = ChremaThemeDefaults.extendedColors
    val hiddenText = stringResource(R.string.home_balance_hidden)
    val isOverdueAlert = portfolio.overdueCount > 0
    val containerColor = if (isOverdueAlert) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        extended.warningContainer
    }
    val contentColor = if (isOverdueAlert) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        extended.onWarningContainer
    }

    val formattedOverdueAmount = remember(portfolio.overdueAmount, locale) {
        formatCurrency(portfolio.overdueAmount, locale)
    }
    val dueLabel = debtDueBadgeText(nextDue) ?: ""

    Surface(
        onClick = { onDebtClick(nextDue.debt.id) },
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = containerColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardPadding),
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = ChremaTileShapes.BadgeMedium,
                color = contentColor.copy(alpha = 0.14f),
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(
                            if (isOverdueAlert) R.drawable.ic_warning else R.drawable.ic_schedule,
                        ),
                        contentDescription = null,
                        tint = contentColor,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.xxs),
            ) {
                Text(
                    text = if (isOverdueAlert) {
                        pluralStringResource(
                            R.plurals.debts_attention_overdue_summary,
                            portfolio.overdueCount,
                            portfolio.overdueCount,
                            if (isValuesVisible) formattedOverdueAmount else hiddenText,
                        )
                    } else {
                        stringResource(R.string.debts_attention_next_due_label)
                    },
                    style = MaterialTheme.typography.titleSmallEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = stringResource(
                        R.string.debts_attention_next_due_value,
                        "${nextDue.debt.counterpartyName} · ${nextDue.debt.title}",
                        dueLabel,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = contentColor,
            )
        }
    }
}

@Composable
internal fun DebtPeopleSummaryCard(
    people: List<CounterpartyNetSummary>,
    selectedPersonKey: String?,
    isValuesVisible: Boolean,
    locale: Locale,
    onSelectPerson: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (people.isEmpty()) return

    val spacing = ChremaThemeDefaults.spacing
    val extended = ChremaThemeDefaults.extendedColors
    val hiddenText = stringResource(R.string.home_balance_hidden)
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    val hasOverflow = people.size > COLLAPSED_PEOPLE_LIMIT
    val visiblePeople = remember(people, isExpanded, selectedPersonKey) {
        if (!hasOverflow || isExpanded) {
            people
        } else {
            val base = people.take(COLLAPSED_PEOPLE_LIMIT)
            val selectedOutside = selectedPersonKey?.let { key ->
                if (base.none { it.normalizedKey == key }) {
                    people.firstOrNull { it.normalizedKey == key }
                } else {
                    null
                }
            }
            if (selectedOutside != null) base + selectedOutside else base
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
        val scaleSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
        val hasSelection = selectedPersonKey != null

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.debts_people_title),
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    AnimatedContent(
                        targetState = hasSelection,
                        transitionSpec = {
                            fadeIn(animationSpec = fadeSpec) togetherWith fadeOut(animationSpec = fadeSpec)
                        },
                        label = "debtsPeopleSubtitle",
                    ) { isFiltered ->
                        Text(
                            text = stringResource(
                                if (isFiltered) {
                                    R.string.debts_people_subtitle_filtered
                                } else {
                                    R.string.debts_people_subtitle
                                },
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                AnimatedVisibility(
                    visible = hasSelection,
                    enter = fadeIn(animationSpec = fadeSpec) + scaleIn(
                        initialScale = 0.88f,
                        animationSpec = scaleSpec,
                    ),
                    exit = fadeOut(animationSpec = fadeSpec) + scaleOut(
                        targetScale = 0.88f,
                        animationSpec = scaleSpec,
                    ),
                ) {
                    FilledTonalButton(
                        onClick = { onSelectPerson(null) },
                        shapes = ButtonDefaults.shapesFor(ButtonDefaults.ExtraSmallContainerHeight),
                        contentPadding = PaddingValues(
                            horizontal = spacing.compactButtonHorizontal,
                            vertical = spacing.none,
                        ),
                        modifier = Modifier.height(ButtonDefaults.ExtraSmallContainerHeight),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.ExtraSmallIconSize),
                        )
                        Spacer(modifier = Modifier.width(spacing.microGap))
                        Text(
                            text = stringResource(R.string.debts_people_clear),
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            maxLines = 1,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    ),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                visiblePeople.forEachIndexed { index, person ->
                    val isSelected = selectedPersonKey == person.normalizedKey
                    val isDimmed = (selectedPersonKey != null) && !isSelected
                    val contentAlpha = if (isDimmed) 0.62f else 1f
                    val rowContainerColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        label = "personRowContainer_${person.normalizedKey}",
                    )
                    val indicatorFillColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.Transparent
                        },
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        label = "personIndicatorFill_${person.normalizedKey}",
                    )
                    val indicatorBorderColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.6f * contentAlpha)
                        },
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        label = "personIndicatorBorder_${person.normalizedKey}",
                    )
                    val formattedNet = remember(person.netAmount, locale) {
                        formatSignedCurrency(person.netAmount, locale)
                    }
                    val formattedReceivable = remember(person.receivableTotal, locale) {
                        formatCurrency(person.receivableTotal, locale)
                    }
                    val formattedPayable = remember(person.payableTotal, locale) {
                        formatCurrency(person.payableTotal, locale)
                    }
                    val hasBothSides = (person.receivableTotal > BigDecimal.ZERO) &&
                        (person.payableTotal > BigDecimal.ZERO)

                    val netColor = when {
                        person.netAmount > BigDecimal.ZERO -> extended.income
                        person.netAmount < BigDecimal.ZERO -> extended.expense
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val netDirectionLabel = stringResource(
                        when {
                            person.netAmount > BigDecimal.ZERO -> R.string.debts_people_owes_you
                            person.netAmount < BigDecimal.ZERO -> R.string.debts_people_you_owe
                            else -> R.string.debts_people_even
                        },
                    )

                    val supportingText = when {
                        hasBothSides -> stringResource(
                            R.string.debts_people_both_sides,
                            if (isValuesVisible) formattedReceivable else hiddenText,
                            if (isValuesVisible) formattedPayable else hiddenText,
                        )
                        person.overdueCount > 0 -> {
                            val openText = pluralStringResource(
                                R.plurals.debts_people_item_count,
                                person.openCount,
                                person.openCount,
                            )
                            val overdueText = pluralStringResource(
                                R.plurals.debts_hero_overdue_badge,
                                person.overdueCount,
                                person.overdueCount,
                            )
                            "$openText · $overdueText"
                        }
                        else -> pluralStringResource(
                            R.plurals.debts_people_item_count,
                            person.openCount,
                            person.openCount,
                        )
                    }

                    SegmentedListItem(
                        onClick = {
                            onSelectPerson(if (isSelected) null else person.normalizedKey)
                        },
                        shapes = ListItemDefaults.segmentedShapes(
                            index = index,
                            count = visiblePeople.size,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        colors = ListItemDefaults.segmentedColors(
                            containerColor = rowContainerColor,
                        ),
                        contentPadding = spacing.listItemContentPadding,
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics(mergeDescendants = true) {
                                role = Role.Button
                                selected = isSelected
                            },
                        supportingContent = {
                            Text(
                                text = supportingText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = if ((person.overdueCount > 0) && !hasBothSides) {
                                    MaterialTheme.colorScheme.error.copy(alpha = contentAlpha)
                                } else if (isSelected) {
                                    MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        trailingContent = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.md),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                                ) {
                                    Text(
                                        text = if (isValuesVisible) formattedNet else hiddenText,
                                        style = MaterialTheme.typography.titleSmallEmphasized.copy(
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = if (isValuesVisible) {
                                            netColor.copy(alpha = contentAlpha)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha)
                                        },
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    Text(
                                        text = netDirectionLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha)
                                        },
                                        maxLines = 1,
                                    )
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = indicatorFillColor,
                                    border = BorderStroke(1.5.dp, indicatorBorderColor),
                                    modifier = Modifier.size(PERSON_SELECT_INDICATOR_SIZE),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = isSelected,
                                            enter = fadeIn(animationSpec = fadeSpec) + scaleIn(
                                                initialScale = 0.6f,
                                                animationSpec = scaleSpec,
                                            ),
                                            exit = fadeOut(animationSpec = fadeSpec) + scaleOut(
                                                targetScale = 0.6f,
                                                animationSpec = scaleSpec,
                                            ),
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_check),
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(PERSON_SELECT_CHECK_SIZE),
                                            )
                                        }
                                    }
                                }
                            }
                        },
                    ) {
                        Text(
                            text = person.displayName,
                            style = if (isSelected) {
                                MaterialTheme.typography.titleSmallEmphasized
                            } else {
                                MaterialTheme.typography.titleSmall
                            },
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (hasOverflow) {
                TextButton(
                    onClick = { isExpanded = !isExpanded },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text(
                        text = if (isExpanded) {
                            stringResource(R.string.debts_people_show_less)
                        } else {
                            pluralStringResource(R.plurals.debts_people_show_all, people.size, people.size)
                        },
                        style = MaterialTheme.typography.labelLargeEmphasized,
                    )
                }
            }
        }
    }
}
