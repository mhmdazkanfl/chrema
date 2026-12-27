package com.example.chrema.feature.transactions.categories

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.SmallExtendedFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.chrema.R
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionCategoryWithCount
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.ui.ChremaEmptyState
import com.example.chrema.ui.ChremaEmptyStateAction
import com.example.chrema.ui.ChremaEmptyStateDefaults
import com.example.chrema.ui.ChremaTopAppBar
import com.example.chrema.ui.components.ChremaDeleteConfirmDialog
import com.example.chrema.ui.components.ChremaNameEditorDialog
import com.example.chrema.ui.components.NameValidationError
import com.example.chrema.ui.components.rememberIsScrolledState
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ManageCategoriesScreen(
    uiState: ManageCategoriesUiState,
    dialogCategoryNameState: TextFieldState,
    onNavigateBack: () -> Unit,
    onSelectType: (TransactionType) -> Unit,
    onOpenCreateDialog: () -> Unit,
    onOpenRenameDialog: (TransactionCategory) -> Unit,
    onOpenDeleteDialog: (TransactionCategoryWithCount) -> Unit,
    onDismissDialog: () -> Unit,
    onConfirmCreate: () -> Unit,
    onConfirmRename: () -> Unit,
    onConfirmDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val listState = rememberLazyListState()
    val isScrolled by listState.rememberIsScrolledState()
    val visibleCategories = uiState.visibleCategories

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ChremaTopAppBar(
                title = stringResource(R.string.manage_categories_title),
                isScrolled = isScrolled,
                onNavigateBack = onNavigateBack,
            )

            CategoryTypeSwitcher(
                selectedType = uiState.selectedType,
                expenseCount = uiState.expenseCategories.size,
                incomeCount = uiState.incomeCategories.size,
                onSelectType = onSelectType,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = spacing.screenHorizontal,
                        end = spacing.screenHorizontal,
                        top = spacing.md,
                        bottom = spacing.sm,
                    ),
            )

            if (uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    LoadingIndicator()
                }
            } else {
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
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                ) {
                    if (visibleCategories.isEmpty()) {
                        item(
                            key = "categories_empty_${uiState.selectedType.name}",
                            contentType = "empty_state",
                        ) {
                            ChremaEmptyState(
                                iconRes = R.drawable.ic_category,
                                title = stringResource(
                                    if (uiState.selectedType == TransactionType.INCOME) {
                                        R.string.manage_categories_empty_income_title
                                    } else {
                                        R.string.manage_categories_empty_expense_title
                                    },
                                ),
                                description = stringResource(R.string.manage_categories_empty_subtitle),
                                primaryAction = ChremaEmptyStateAction(
                                    label = stringResource(R.string.manage_categories_add_button),
                                    onClick = onOpenCreateDialog,
                                    iconRes = R.drawable.ic_add,
                                ),
                                colors = ChremaEmptyStateDefaults.colors(),
                                badgePolygons = ChremaEmptyStateDefaults.PrimaryPolygons,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = spacing.screenTop),
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = visibleCategories,
                            key = { _, item -> item.category.id },
                            contentType = { _, _ -> "category_row" },
                        ) { index, item ->
                            ManageCategoryRow(
                                item = item,
                                shapes = ListItemDefaults.segmentedShapes(
                                    index = index,
                                    count = visibleCategories.size,
                                ),
                                onRenameClick = { onOpenRenameDialog(item.category) },
                                onDeleteClick = { onOpenDeleteDialog(item) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
        }

        SmallExtendedFloatingActionButton(
            onClick = onOpenCreateDialog,
            expanded = !isScrolled,
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = null,
                )
            },
            text = { Text(text = stringResource(R.string.manage_categories_add_button)) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(spacing.fabMargin)
                .animateFloatingActionButton(
                    visible = !uiState.isLoading && visibleCategories.isNotEmpty(),
                    alignment = Alignment.BottomEnd,
                ),
        )
    }

    when (val dialog = uiState.activeDialog) {
        is ManageCategoryDialogState.Create -> {
            val isIncome = dialog.type == TransactionType.INCOME
            ChremaNameEditorDialog(
                title = stringResource(
                    if (isIncome) R.string.create_income_category_dialog_title else R.string.create_expense_category_dialog_title,
                ),
                subtitle = stringResource(R.string.create_category_dialog_subtitle),
                fieldLabel = stringResource(R.string.create_category_name_label),
                placeholder = stringResource(
                    if (isIncome) R.string.create_income_category_placeholder else R.string.create_expense_category_placeholder,
                ),
                confirmLabel = stringResource(R.string.action_create),
                nameState = dialogCategoryNameState,
                errorText = dialog.error?.toCategoryErrorText(),
                isSubmitting = dialog.isSubmitting,
                onDismissRequest = onDismissDialog,
                onConfirm = onConfirmCreate,
            )
        }

        is ManageCategoryDialogState.Rename -> {
            val isIncome = dialog.category.type == TransactionType.INCOME
            ChremaNameEditorDialog(
                title = stringResource(R.string.manage_categories_rename_dialog_title),
                fieldLabel = stringResource(R.string.create_category_name_label),
                placeholder = stringResource(
                    if (isIncome) R.string.create_income_category_placeholder else R.string.create_expense_category_placeholder,
                ),
                confirmLabel = stringResource(R.string.action_save),
                nameState = dialogCategoryNameState,
                errorText = dialog.error?.toCategoryErrorText(),
                isSubmitting = dialog.isSubmitting,
                onDismissRequest = onDismissDialog,
                onConfirm = onConfirmRename,
            )
        }

        is ManageCategoryDialogState.Delete -> {
            val item = dialog.categoryWithCount
            val message = if (item.transactionCount == 0) {
                stringResource(R.string.manage_categories_delete_dialog_message_empty)
            } else {
                pluralStringResource(
                    R.plurals.manage_categories_delete_dialog_message_with_transactions,
                    item.transactionCount,
                    item.transactionCount,
                )
            }
            ChremaDeleteConfirmDialog(
                title = stringResource(R.string.manage_categories_delete_dialog_title, item.category.name),
                message = message,
                isSubmitting = dialog.isSubmitting,
                onDismissRequest = onDismissDialog,
                onConfirm = onConfirmDelete,
            )
        }

        null -> Unit
    }
}

@Composable
private fun NameValidationError.toCategoryErrorText(): String = when (this) {
    NameValidationError.BLANK -> stringResource(R.string.create_category_error_blank)
    NameValidationError.DUPLICATE -> stringResource(R.string.create_category_error_duplicate)
}

@Preview(name = "Populated - Light", showBackground = true)
@Preview(
    name = "Populated - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ManageCategoriesScreenPreview() {
    ChremaTheme {
        Surface {
            ManageCategoriesScreen(
                uiState = ManageCategoriesUiState(
                    isLoading = false,
                    selectedType = TransactionType.EXPENSE,
                    expenseCategories = listOf(
                        TransactionCategoryWithCount(
                            category = TransactionCategory(1, "Food & Dining", TransactionType.EXPENSE),
                            transactionCount = 12,
                        ),
                        TransactionCategoryWithCount(
                            category = TransactionCategory(2, "Groceries", TransactionType.EXPENSE),
                            transactionCount = 4,
                        ),
                        TransactionCategoryWithCount(
                            category = TransactionCategory(3, "Transport", TransactionType.EXPENSE),
                            transactionCount = 0,
                        ),
                    ),
                    incomeCategories = listOf(
                        TransactionCategoryWithCount(
                            category = TransactionCategory(4, "Salary", TransactionType.INCOME),
                            transactionCount = 2,
                        ),
                    ),
                ),
                dialogCategoryNameState = rememberTextFieldState(),
                onNavigateBack = {},
                onSelectType = {},
                onOpenCreateDialog = {},
                onOpenRenameDialog = {},
                onOpenDeleteDialog = {},
                onDismissDialog = {},
                onConfirmCreate = {},
                onConfirmRename = {},
                onConfirmDelete = {},
            )
        }
    }
}
