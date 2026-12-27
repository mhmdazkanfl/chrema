package com.example.chrema.feature.accounts.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.data.repository.AccountDetail
import com.example.chrema.ui.ChremaTopAppBar
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

@Composable
internal fun AccountDetailTopBar(
    title: String,
    showEditAction: Boolean,
    isScrolled: Boolean,
    onNavigateBack: () -> Unit,
    onEditAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    ChremaTopAppBar(
        title = title,
        isScrolled = isScrolled,
        onNavigateBack = onNavigateBack,
        modifier = modifier,
        actions = {
            if (showEditAction) {
                FilledTonalButton(
                    onClick = onEditAccount,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = spacing.compactButtonContentPadding,
                    modifier = Modifier.padding(end = spacing.topBarActionEnd),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_edit),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(spacing.compactGap))
                    Text(text = stringResource(R.string.action_edit))
                }
            }
        },
    )
}

@Composable
internal fun AccountDetailsSection(
    account: AccountDetail,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val createdDateLabel = remember(account.createdAt, locale) {
        val date = Instant.ofEpochMilli(account.createdAt)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        formatDateSkeleton(date = date, skeleton = "yMMMd", locale = locale)
    }
    val hasDescription = account.description.isNotBlank()
    val spacing = ChremaThemeDefaults.spacing

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacing.sectionHeaderGap),
    ) {
        Text(
            text = stringResource(R.string.account_detail_section_title),
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = spacing.sectionHeaderInset),
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            AccountDetailFieldRow(
                label = stringResource(R.string.add_account_name_label),
                value = account.name,
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = 4),
            )

            AccountDetailFieldRow(
                label = stringResource(R.string.add_account_group_label),
                value = account.group?.name ?: stringResource(R.string.account_detail_no_group),
                isMuted = account.group == null,
                shapes = ListItemDefaults.segmentedShapes(index = 1, count = 4),
            )

            AccountDetailFieldRow(
                label = stringResource(R.string.add_account_description_label),
                value = if (hasDescription) {
                    account.description
                } else {
                    stringResource(R.string.account_detail_no_description)
                },
                isMuted = !hasDescription,
                shapes = ListItemDefaults.segmentedShapes(index = 2, count = 4),
            )

            AccountDetailFieldRow(
                label = stringResource(R.string.account_detail_created_label),
                value = createdDateLabel,
                shapes = ListItemDefaults.segmentedShapes(index = 3, count = 4),
            )
        }
    }
}

@Composable
private fun AccountDetailFieldRow(
    label: String,
    value: String,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
    isMuted: Boolean = false,
) {
    val spacing = ChremaThemeDefaults.spacing
    SegmentedListItem(
        shapes = shapes,
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        contentPadding = spacing.listItemContentPadding,
        overlineContent = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isMuted) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

@Composable
internal fun AccountRecentTransactionsHeader(
    onAddTransaction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.sectionHeaderInset),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(R.string.account_detail_recent_transactions_title),
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
        )

        FilledTonalButton(
            onClick = onAddTransaction,
            shapes = ButtonDefaults.shapesFor(ButtonDefaults.ExtraSmallContainerHeight),
            contentPadding = spacing.pillContentPadding,
            modifier = Modifier.heightIn(min = ButtonDefaults.ExtraSmallContainerHeight),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_add),
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.ExtraSmallIconSize),
            )
            Spacer(modifier = Modifier.width(spacing.microGap))
            Text(text = stringResource(R.string.account_detail_add_transaction_button))
        }
    }
}
