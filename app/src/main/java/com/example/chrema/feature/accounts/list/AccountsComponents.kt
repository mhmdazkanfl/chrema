package com.example.chrema.feature.accounts.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.data.repository.Account
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.util.Locale

@Composable
internal fun AccountBalanceCard(
    label: String,
    balance: BigDecimal,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val formattedBalance = remember(balance, locale) {
        formatCurrency(amount = balance, locale = locale)
    }
    val isNegative = balance < BigDecimal.ZERO
    val containerColor = if (isNegative) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val contentColor = if (isNegative) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = containerColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.heroCardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.compactGap),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor.copy(alpha = 0.8f),
            )

            Text(
                text = formattedBalance,
                style = MaterialTheme.typography.headlineLargeEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = contentColor,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 18.sp,
                    maxFontSize = 32.sp,
                ),
            )
        }
    }
}

@Composable
internal fun AccountGroupSectionHeader(
    groupName: String,
    totalBalance: BigDecimal,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val formattedGroupTotal = remember(totalBalance, locale) {
        formatCurrency(amount = totalBalance, locale = locale)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.sectionHeaderInset),
        horizontalArrangement = Arrangement.spacedBy(spacing.listItemContentGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = groupName,
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        Text(
            text = formattedGroupTotal,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
internal fun AccountRowItem(
    account: Account,
    locale: Locale,
    shapes: ListItemShapes,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val formattedBalance = remember(account.balance, locale) {
        formatCurrency(amount = account.balance, locale = locale)
    }
    val balanceColor = if (account.balance < BigDecimal.ZERO) {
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
        contentPadding = spacing.listItemChevronContentPadding,
        supportingContent = account.description.takeIf { it.isNotBlank() }?.let { description ->
            {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        trailingContent = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formattedBalance,
                    style = MaterialTheme.typography.titleMediumEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = balanceColor,
                    maxLines = 1,
                )

                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp),
                )
            }
        },
    ) {
        Text(
            text = account.name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
