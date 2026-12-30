package com.example.chrema.feature.transactions.detail

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.chrema.R
import com.example.chrema.core.format.rememberAppLocale
import com.example.chrema.data.repository.TransactionAccountRef
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.ui.components.ChremaDeleteConfirmDialog
import com.example.chrema.ui.components.rememberIsScrolledState
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TransactionDetailScreen(
    uiState: TransactionDetailUiState,
    onNavigateBack: () -> Unit,
    onEditTransaction: () -> Unit,
    onDuplicateTransaction: () -> Unit,
    onMakeRecurring: () -> Unit,
    onAccountClick: (Long) -> Unit,
    onOpenDeleteDialog: () -> Unit,
    onDismissDeleteDialog: () -> Unit,
    onConfirmDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val scrollState = rememberScrollState()
    val isScrolled by scrollState.rememberIsScrolledState()
    val locale = rememberAppLocale()

    Column(modifier = modifier.fillMaxSize()) {
        TransactionDetailTopBar(
            showActions = uiState.transaction != null,
            isScrolled = isScrolled,
            onNavigateBack = onNavigateBack,
            onEdit = onEditTransaction,
            onDuplicate = onDuplicateTransaction,
            onDelete = onOpenDeleteDialog,
        )

        val transaction = uiState.transaction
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

            transaction == null -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(spacing.screenHorizontal),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.transaction_detail_not_found),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(
                            horizontal = spacing.screenHorizontal,
                            vertical = spacing.screenTop,
                        ),
                    verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
                ) {
                    TransactionDetailHeroCard(
                        transaction = transaction,
                        locale = locale,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    TransactionDetailsSection(
                        transaction = transaction,
                        locale = locale,
                        onAccountClick = onAccountClick,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    SegmentedListItem(
                        onClick = onMakeRecurring,
                        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
                        colors = ListItemDefaults.segmentedColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                        contentPadding = spacing.listItemContentPadding,
                        leadingContent = {
                            Icon(
                                painter = painterResource(R.drawable.ic_autorenew),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        },
                        supportingContent = {
                            Text(
                                text = stringResource(R.string.transaction_detail_make_recurring_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        trailingContent = {
                            Icon(
                                painter = painterResource(R.drawable.ic_chevron_right),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(R.string.transaction_detail_make_recurring),
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }

    if (uiState.isDeleteDialogOpen) {
        ChremaDeleteConfirmDialog(
            title = stringResource(R.string.transaction_delete_dialog_title),
            message = stringResource(R.string.transaction_delete_dialog_message),
            isSubmitting = uiState.isDeleting,
            onDismissRequest = onDismissDeleteDialog,
            onConfirm = onConfirmDelete,
        )
    }
}

@Preview(name = "Detail - Light", showBackground = true)
@Preview(
    name = "Detail - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun TransactionDetailScreenPreview() {
    ChremaTheme {
        Surface {
            TransactionDetailScreen(
                uiState = TransactionDetailUiState(
                    isLoading = false,
                    transaction = TransactionRecord(
                        id = 1,
                        type = TransactionType.EXPENSE,
                        amount = BigDecimal("48.75"),
                        title = "Whole Foods Market",
                        note = "Weekly fresh produce and pantry essentials",
                        category = TransactionCategory(1, "Groceries", TransactionType.EXPENSE),
                        account = TransactionAccountRef(id = 1, name = "Main Checking"),
                        destinationAccount = null,
                        occurredAt = 1_766_400_000_000L,
                        createdAt = 1_766_400_000_000L,
                    ),
                ),
                onNavigateBack = {},
                onEditTransaction = {},
                onDuplicateTransaction = {},
                onMakeRecurring = {},
                onAccountClick = {},
                onOpenDeleteDialog = {},
                onDismissDeleteDialog = {},
                onConfirmDelete = {},
            )
        }
    }
}
