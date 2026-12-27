package com.example.chrema.feature.transactions.editor

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.ui.components.ChremaChipSelectorSection
import com.example.chrema.ui.components.transactionTypeContainerColor
import com.example.chrema.ui.components.transactionTypeOnContainerColor
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.time.LocalDate
import java.util.Locale

@Composable
internal fun TransactionAccountSection(
    type: TransactionType,
    accounts: List<Account>,
    selectedAccount: Account?,
    selectedDestinationAccount: Account?,
    canRecordTransfer: Boolean,
    accountError: TransactionAccountError?,
    destinationAccountError: TransactionDestinationAccountError?,
    locale: Locale,
    onAddAccount: () -> Unit,
    onAccountSelected: (Long) -> Unit,
    onDestinationAccountSelected: (Long) -> Unit,
    onSwapTransferAccounts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacing.formSectionGap),
    ) {
        AccountPickerField(
            label = stringResource(
                if (type == TransactionType.TRANSFER) {
                    R.string.add_transaction_from_account_label
                } else {
                    R.string.add_transaction_account_label
                },
            ),
            accounts = accounts,
            selectedAccount = selectedAccount,
            locale = locale,
            errorText = accountError?.let { stringResource(R.string.add_transaction_account_error_required) },
            onSelectAccount = onAccountSelected,
            modifier = Modifier.fillMaxWidth(),
        )

        if (type == TransactionType.TRANSFER) {
            if (!canRecordTransfer) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.listItemContentPadding),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.cardHeaderGap),
                    ) {
                        Text(
                            text = stringResource(R.string.add_transaction_transfer_need_two_accounts),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = onAddAccount,
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(text = stringResource(R.string.accounts_add_button))
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    FilledTonalIconButton(
                        onClick = onSwapTransferAccounts,
                        shapes = IconButtonDefaults.shapes(),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = transactionTypeContainerColor(TransactionType.TRANSFER),
                            contentColor = transactionTypeOnContainerColor(TransactionType.TRANSFER),
                        ),
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_swap_horiz),
                            contentDescription = stringResource(R.string.add_transaction_swap_accounts),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                AccountPickerField(
                    label = stringResource(R.string.add_transaction_to_account_label),
                    accounts = accounts,
                    selectedAccount = selectedDestinationAccount,
                    locale = locale,
                    errorText = destinationAccountError?.let { error ->
                        when (error) {
                            TransactionDestinationAccountError.REQUIRED ->
                                stringResource(R.string.add_transaction_destination_error_required)
                            TransactionDestinationAccountError.SAME_AS_SOURCE ->
                                stringResource(R.string.add_transaction_destination_error_same)
                        }
                    },
                    onSelectAccount = onDestinationAccountSelected,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
internal fun TransactionCategorySelector(
    type: TransactionType,
    categories: List<TransactionCategory>,
    selectedCategoryId: Long?,
    onSelectCategory: (Long?) -> Unit,
    onCreateNewCategory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val addButtonContainerColor by animateColorAsState(
        targetValue = transactionTypeContainerColor(type),
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "categoryAddActionContainerColor",
    )
    val addButtonContentColor by animateColorAsState(
        targetValue = transactionTypeOnContainerColor(type),
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "categoryAddActionContentColor",
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.xxs),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.add_transaction_category_label),
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.add_transaction_category_placeholder),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        ChremaChipSelectorSection(
            items = categories,
            itemKey = TransactionCategory::id,
            itemLabel = TransactionCategory::name,
            isSelected = { category -> category.id == selectedCategoryId },
            onToggleItem = { category ->
                onSelectCategory(if (category.id == selectedCategoryId) null else category.id)
            },
            createLabel = stringResource(R.string.add_transaction_category_create_action),
            onCreateClick = onCreateNewCategory,
            createButtonColors = ButtonDefaults.filledTonalButtonColors(
                containerColor = addButtonContainerColor,
                contentColor = addButtonContentColor,
            ),
        )
    }
}

@Composable
internal fun TransactionDateSelector(
    selectedDate: LocalDate,
    today: LocalDate,
    yesterday: LocalDate,
    locale: Locale,
    onSelectDate: (LocalDate) -> Unit,
    onOpenDatePicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val customDateSelected = (selectedDate != today) && (selectedDate != yesterday)
    val customLabel = if (customDateSelected) {
        remember(selectedDate, locale) {
            formatDateSkeleton(date = selectedDate, skeleton = "yMMMd", locale = locale)
        }
    } else {
        stringResource(R.string.add_transaction_pick_date)
    }

    val spacing = ChremaThemeDefaults.spacing
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        Text(
            text = stringResource(R.string.add_transaction_date_label),
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = spacing.xxs),
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
            verticalArrangement = Arrangement.spacedBy(spacing.none),
        ) {
            DatePresetChip(
                label = stringResource(R.string.transactions_date_today),
                selected = selectedDate == today,
                onClick = { onSelectDate(today) },
            )
            DatePresetChip(
                label = stringResource(R.string.transactions_date_yesterday),
                selected = selectedDate == yesterday,
                onClick = { onSelectDate(yesterday) },
            )
            FilterChip(
                selected = customDateSelected,
                onClick = onOpenDatePicker,
                shapes = FilterChipDefaults.shapes(),
                colors = FilterChipDefaults.tonalFilterChipColors(),
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_calendar_today),
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                },
                label = {
                    Text(
                        text = customLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}

@Composable
private fun DatePresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        shapes = FilterChipDefaults.shapes(),
        colors = FilterChipDefaults.tonalFilterChipColors(),
        leadingIcon = if (selected) {
            {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
            }
        } else {
            null
        },
        label = {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
    )
}
