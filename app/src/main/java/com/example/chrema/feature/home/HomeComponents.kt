package com.example.chrema.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import com.example.chrema.R
import com.example.chrema.core.format.formatAprPercent
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.core.format.formatSignedCurrency
import com.example.chrema.data.local.entity.AssetCategory
import com.example.chrema.data.local.entity.DebtDirection
import com.example.chrema.data.local.entity.LiabilityCategory
import com.example.chrema.data.local.entity.RecurringKind
import com.example.chrema.ui.ChremaTopAppBar
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.util.Locale
import kotlin.math.abs

@Composable
internal fun SensitiveAmountText(
    isVisible: Boolean,
    formattedAmount: String,
    style: TextStyle,
    color: Color,
    label: String,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.CenterStart,
    autoSize: TextAutoSize? = null,
) {
    val hiddenText = stringResource(R.string.home_balance_hidden)
    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    AnimatedContent(
        targetState = isVisible,
        transitionSpec = {
            fadeIn(animationSpec = fadeSpec) togetherWith fadeOut(animationSpec = fadeSpec)
        },
        contentAlignment = contentAlignment,
        label = label,
        modifier = modifier,
    ) { visible ->
        Text(
            text = if (visible) formattedAmount else hiddenText,
            style = style,
            color = if (visible) color else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            autoSize = autoSize,
        )
    }
}

@Composable
internal fun HomeStickyHeader(
    userName: String,
    isBalanceVisible: Boolean,
    isScrolled: Boolean,
    showBalanceToggle: Boolean,
    onToggleBalanceVisibility: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ChremaTopAppBar(
        title = userName.ifBlank { stringResource(R.string.home_default_user_name) },
        isScrolled = isScrolled,
        modifier = modifier,
        actions = {
            if (showBalanceToggle) {
                FilledTonalIconButton(
                    onClick = onToggleBalanceVisibility,
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.padding(end = ChremaThemeDefaults.spacing.topBarActionEnd),
                ) {
                    Icon(
                        painter = painterResource(
                            if (isBalanceVisible) R.drawable.ic_visibility else R.drawable.ic_visibility_off,
                        ),
                        contentDescription = stringResource(
                            if (isBalanceVisible) R.string.home_hide_balance else R.string.home_show_balance,
                        ),
                    )
                }
            }
        },
    )
}

@Composable
internal fun HomeSectionHeader(
    title: String,
    actionLabel: String?,
    actionContentDescription: String?,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        if (actionLabel != null) {
            val spacing = ChremaThemeDefaults.spacing
            TextButton(
                onClick = onActionClick,
                shapes = ButtonDefaults.shapes(),
                contentPadding = PaddingValues(
                    horizontal = spacing.compactButtonHorizontal,
                    vertical = spacing.xs,
                ),
                modifier = if (actionContentDescription != null) {
                    Modifier.semantics { contentDescription = actionContentDescription }
                } else {
                    Modifier
                },
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLargeEmphasized,
                )
            }
        }
    }
}

@Composable
internal fun HomeAccountEntryRow(
    entry: HomeAccountEntry,
    shapes: ListItemShapes,
    isBalanceVisible: Boolean,
    locale: Locale,
    onGroupClick: () -> Unit,
    onAccountClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = when (entry) {
        is HomeAccountEntry.Group -> entry.group.name
        is HomeAccountEntry.Ungrouped -> entry.account.name
    }
    val supportingLabel = when (entry) {
        is HomeAccountEntry.Group -> pluralStringResource(
            R.plurals.manage_groups_account_count,
            entry.accountCount,
            entry.accountCount,
        )
        is HomeAccountEntry.Ungrouped -> entry.account.description.takeIf { it.isNotBlank() }
    }
    val balance = when (entry) {
        is HomeAccountEntry.Group -> entry.totalBalance
        is HomeAccountEntry.Ungrouped -> entry.account.balance
    }
    val onClick = when (entry) {
        is HomeAccountEntry.Group -> onGroupClick
        is HomeAccountEntry.Ungrouped -> {
            { onAccountClick(entry.account.id) }
        }
    }
    val formattedBalance = remember(balance, locale) {
        formatCurrency(amount = balance, locale = locale)
    }
    val balanceColor = if (balance < BigDecimal.ZERO) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        contentPadding = ChremaThemeDefaults.spacing.listItemContentPadding,
        supportingContent = supportingLabel?.let { label ->
            {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        trailingContent = {
            SensitiveAmountText(
                isVisible = isBalanceVisible,
                formattedAmount = formattedBalance,
                style = MaterialTheme.typography.titleSmallEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = balanceColor,
                label = "homeAccountBalanceVisibility",
            )
        },
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun HomeAssetEntryRow(
    entry: HomeAssetEntry,
    shapes: ListItemShapes,
    isBalanceVisible: Boolean,
    locale: Locale,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val formattedValue = remember(entry.currentValue, locale) {
        formatCurrency(amount = entry.currentValue, locale = locale)
    }
    val categoryLabel = stringResource(
        when (entry.category) {
            AssetCategory.REAL_ESTATE -> R.string.assets_category_real_estate
            AssetCategory.VEHICLE -> R.string.assets_category_vehicle
            AssetCategory.PRECIOUS_METALS -> R.string.assets_category_precious_metals
            AssetCategory.SAVINGS_DEPOSIT -> R.string.assets_category_savings_deposit
            AssetCategory.BUSINESS -> R.string.assets_category_business
            AssetCategory.COLLECTIBLES -> R.string.assets_category_collectibles
            AssetCategory.EQUIPMENT -> R.string.assets_category_equipment
            AssetCategory.OTHER -> R.string.assets_category_other
        },
    )
    val subtitle = if (entry.includeInNetWorth) {
        categoryLabel
    } else {
        "$categoryLabel · ${stringResource(R.string.assets_excluded_badge)}"
    }

    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        contentPadding = ChremaThemeDefaults.spacing.listItemContentPadding,
        supportingContent = {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            SensitiveAmountText(
                isVisible = isBalanceVisible,
                formattedAmount = formattedValue,
                style = MaterialTheme.typography.titleSmallEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurface,
                label = "homeAssetValueVisibility",
            )
        },
    ) {
        Text(
            text = entry.name,
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun HomeLiabilityEntryRow(
    entry: HomeLiabilityEntry,
    shapes: ListItemShapes,
    isBalanceVisible: Boolean,
    locale: Locale,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = ChremaThemeDefaults.extendedColors
    val formattedBalance = remember(entry.currentBalance, locale) {
        formatSignedCurrency(amount = entry.currentBalance.negate(), locale = locale)
    }
    val formattedApr = remember(entry.interestRateApr, locale) {
        entry.interestRateApr
            ?.takeIf { it > BigDecimal.ZERO }
            ?.let { formatAprPercent(it, locale) }
    }
    val categoryLabel = stringResource(
        when (entry.category) {
            LiabilityCategory.MORTGAGE -> R.string.liabilities_category_mortgage
            LiabilityCategory.AUTO_LOAN -> R.string.liabilities_category_auto_loan
            LiabilityCategory.CREDIT_CARD -> R.string.liabilities_category_credit_card
            LiabilityCategory.STUDENT_LOAN -> R.string.liabilities_category_student_loan
            LiabilityCategory.PERSONAL_LOAN -> R.string.liabilities_category_personal_loan
            LiabilityCategory.BNPL -> R.string.liabilities_category_bnpl
            LiabilityCategory.BUSINESS_LOAN -> R.string.liabilities_category_business_loan
            LiabilityCategory.TAX -> R.string.liabilities_category_tax
            LiabilityCategory.OTHER -> R.string.liabilities_category_other
        },
    )
    val subtitle = buildString {
        append(categoryLabel)
        if (formattedApr != null) {
            append(" · ")
            append(stringResource(R.string.liabilities_apr_badge, formattedApr))
        }
        if (!entry.includeInNetWorth) {
            append(" · ")
            append(stringResource(R.string.liabilities_excluded_badge))
        }
    }

    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        contentPadding = ChremaThemeDefaults.spacing.listItemContentPadding,
        supportingContent = {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            SensitiveAmountText(
                isVisible = isBalanceVisible,
                formattedAmount = formattedBalance,
                style = MaterialTheme.typography.titleSmallEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = extended.expense,
                label = "homeLiabilityBalanceVisibility",
            )
        },
    ) {
        Text(
            text = entry.name,
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun HomeDebtEntryRow(
    entry: HomeDebtEntry,
    shapes: ListItemShapes,
    isBalanceVisible: Boolean,
    locale: Locale,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = ChremaThemeDefaults.extendedColors
    val isReceivable = entry.direction == DebtDirection.RECEIVABLE
    val signedAmount = if (isReceivable) entry.remainingAmount else entry.remainingAmount.negate()
    val formattedAmount = remember(signedAmount, locale) {
        formatSignedCurrency(amount = signedAmount, locale = locale)
    }
    val dueText = entry.daysUntilDue?.let { days ->
        when {
            days < 0L -> {
                val overdueDays = abs(days).toInt().coerceAtLeast(1)
                pluralStringResource(R.plurals.debts_overdue_days, overdueDays, overdueDays)
            }
            days == 0L -> stringResource(R.string.debts_due_today)
            days == 1L -> stringResource(R.string.debts_due_tomorrow)
            days <= 7L -> pluralStringResource(R.plurals.debts_due_in_days, days.toInt(), days.toInt())
            else -> null
        }
    }
    val subtitle = buildString {
        append(entry.counterpartyName)
        if (dueText != null) {
            append(" · ")
            append(dueText)
        }
        if (!entry.includeInNetWorth) {
            append(" · ")
            append(stringResource(R.string.debts_badge_excluded))
        }
    }
    val subtitleColor = when {
        (entry.daysUntilDue != null) && (entry.daysUntilDue < 0L) -> MaterialTheme.colorScheme.error
        (entry.daysUntilDue != null) && (entry.daysUntilDue <= 7L) -> extended.warning
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        contentPadding = ChremaThemeDefaults.spacing.listItemContentPadding,
        supportingContent = {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = subtitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            SensitiveAmountText(
                isVisible = isBalanceVisible,
                formattedAmount = formattedAmount,
                style = MaterialTheme.typography.titleSmallEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = if (isReceivable) extended.income else extended.expense,
                label = "homeDebtBalanceVisibility",
            )
        },
    ) {
        Text(
            text = entry.title,
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun HomeRecurringEntryRow(
    entry: HomeRecurringEntry,
    shapes: ListItemShapes,
    isBalanceVisible: Boolean,
    locale: Locale,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = ChremaThemeDefaults.extendedColors
    val formattedAmount = remember(entry.amount, locale) {
        formatCurrency(amount = entry.amount, locale = locale)
    }
    val dueText = when {
        entry.daysUntilDue < 0L -> {
            val overdue = abs(entry.daysUntilDue).toInt().coerceAtLeast(1)
            pluralStringResource(R.plurals.recurring_overdue_days, overdue, overdue)
        }
        entry.daysUntilDue == 0L -> stringResource(R.string.recurring_due_today)
        entry.daysUntilDue == 1L -> stringResource(R.string.recurring_due_tomorrow)
        entry.daysUntilDue <= 7L -> pluralStringResource(
            R.plurals.recurring_due_in_days,
            entry.daysUntilDue.toInt(),
            entry.daysUntilDue.toInt(),
        )
        else -> {
            val formattedDate = remember(entry.nextDueDate, locale) {
                formatDateSkeleton(date = entry.nextDueDate, skeleton = "MMMd", locale = locale)
            }
            stringResource(R.string.recurring_due_on_date, formattedDate)
        }
    }
    val subtitle = if (entry.autoPay) {
        "$dueText · ${stringResource(R.string.recurring_badge_autopay)}"
    } else {
        dueText
    }
    val subtitleColor = when {
        entry.daysUntilDue < 0L -> MaterialTheme.colorScheme.error
        entry.daysUntilDue <= 7L -> extended.warning
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val amountColor = when (entry.kind) {
        RecurringKind.BILL -> extended.expense
        RecurringKind.SUBSCRIPTION -> MaterialTheme.colorScheme.tertiary
        RecurringKind.INCOME -> extended.income
        RecurringKind.TRANSFER -> extended.transfer
    }

    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        contentPadding = ChremaThemeDefaults.spacing.listItemContentPadding,
        supportingContent = {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = subtitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            SensitiveAmountText(
                isVisible = isBalanceVisible,
                formattedAmount = formattedAmount,
                style = MaterialTheme.typography.titleSmallEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = amountColor,
                label = "homeRecurringAmountVisibility",
            )
        },
    ) {
        Text(
            text = entry.title,
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
