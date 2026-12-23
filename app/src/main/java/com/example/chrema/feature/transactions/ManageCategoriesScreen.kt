package com.example.chrema.feature.transactions

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilledTonalToggleButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SmallExtendedFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.chrema.R
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionCategoryWithCount
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.navigation.ManageCategoriesNavKey
import com.example.chrema.ui.theme.ChremaTheme

private val MANAGE_HORIZONTAL_PADDING = 20.dp

fun EntryProviderScope<NavKey>.manageCategoriesEntry(
    onNavigateBack: () -> Unit,
) {
    entry<ManageCategoriesNavKey> {
        val manageViewModel: ManageCategoriesViewModel = viewModel(
            factory = ManageCategoriesViewModel.Factory,
        )
        val uiState by manageViewModel.uiState.collectAsStateWithLifecycle()

        ManageCategoriesScreen(
            uiState = uiState,
            dialogCategoryNameState = manageViewModel.dialogCategoryNameState,
            onNavigateBack = onNavigateBack,
            onSelectType = manageViewModel::onSelectType,
            onOpenCreateDialog = manageViewModel::onOpenCreateDialog,
            onOpenRenameDialog = manageViewModel::onOpenRenameDialog,
            onOpenDeleteDialog = manageViewModel::onOpenDeleteDialog,
            onDismissDialog = manageViewModel::onDismissDialog,
            onConfirmCreate = manageViewModel::onConfirmCreate,
            onConfirmRename = manageViewModel::onConfirmRename,
            onConfirmDelete = manageViewModel::onConfirmDelete,
        )
    }
}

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
    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf {
            (listState.firstVisibleItemIndex > 0) || (listState.firstVisibleItemScrollOffset > 0)
        }
    }

    val visibleCategories = uiState.visibleCategories

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ManageCategoriesTopBar(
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
                        start = MANAGE_HORIZONTAL_PADDING,
                        end = MANAGE_HORIZONTAL_PADDING,
                        top = 12.dp,
                        bottom = 8.dp,
                    ),
            )

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = MANAGE_HORIZONTAL_PADDING,
                    end = MANAGE_HORIZONTAL_PADDING,
                    top = 8.dp,
                    bottom = 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                if (!uiState.isLoading && visibleCategories.isEmpty()) {
                    item(key = "categories_empty_${uiState.selectedType.name}") {
                        ManageCategoriesEmptyState(
                            type = uiState.selectedType,
                            onCreateCategory = onOpenCreateDialog,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                        )
                    }
                } else {
                    itemsIndexed(
                        items = visibleCategories,
                        key = { _, item -> item.category.id },
                    ) { index, item ->
                        val shapes = ListItemDefaults.segmentedShapes(
                            index = index,
                            count = visibleCategories.size,
                        )
                        ManageCategoryRow(
                            item = item,
                            shapes = shapes,
                            onRenameClick = { onOpenRenameDialog(item.category) },
                            onDeleteClick = { onOpenDeleteDialog(item) },
                        )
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
            text = {
                Text(text = stringResource(R.string.manage_categories_add_button))
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .animateFloatingActionButton(
                    visible = visibleCategories.isNotEmpty(),
                    alignment = Alignment.BottomEnd,
                ),
        )
    }

    when (val dialog = uiState.activeDialog) {
        is ManageCategoryDialogState.Create -> {
            CategoryNameEditorDialog(
                title = stringResource(
                    if (dialog.type == TransactionType.INCOME) {
                        R.string.create_income_category_dialog_title
                    } else {
                        R.string.create_expense_category_dialog_title
                    },
                ),
                subtitle = stringResource(R.string.create_category_dialog_subtitle),
                placeholder = stringResource(
                    if (dialog.type == TransactionType.INCOME) {
                        R.string.create_income_category_placeholder
                    } else {
                        R.string.create_expense_category_placeholder
                    },
                ),
                confirmLabel = stringResource(R.string.action_create),
                categoryNameState = dialogCategoryNameState,
                error = dialog.error,
                isSubmitting = dialog.isSubmitting,
                onDismissRequest = onDismissDialog,
                onConfirm = onConfirmCreate,
            )
        }

        is ManageCategoryDialogState.Rename -> {
            CategoryNameEditorDialog(
                title = stringResource(R.string.manage_categories_rename_dialog_title),
                subtitle = null,
                placeholder = stringResource(
                    if (dialog.category.type == TransactionType.INCOME) {
                        R.string.create_income_category_placeholder
                    } else {
                        R.string.create_expense_category_placeholder
                    },
                ),
                confirmLabel = stringResource(R.string.action_save),
                categoryNameState = dialogCategoryNameState,
                error = dialog.error,
                isSubmitting = dialog.isSubmitting,
                onDismissRequest = onDismissDialog,
                onConfirm = onConfirmRename,
            )
        }

        is ManageCategoryDialogState.Delete -> {
            DeleteCategoryConfirmDialog(
                item = dialog.categoryWithCount,
                isSubmitting = dialog.isSubmitting,
                onDismissRequest = onDismissDialog,
                onConfirm = onConfirmDelete,
            )
        }

        null -> Unit
    }
}

@Composable
private fun ManageCategoriesTopBar(
    isScrolled: Boolean,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor by animateColorAsState(
        targetValue = if (isScrolled) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "manageCategoriesTopBarColor",
    )
    val dividerAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "manageCategoriesTopBarDividerAlpha",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = containerColor,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.manage_categories_title),
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                subtitle = {},
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
            )

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = dividerAlpha),
            )
        }
    }
}

@Composable
private fun CategoryTypeSwitcher(
    selectedType: TransactionType,
    expenseCount: Int,
    incomeCount: Int,
    onSelectType: (TransactionType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val types = listOf(
        TransactionType.EXPENSE to expenseCount,
        TransactionType.INCOME to incomeCount,
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        types.forEachIndexed { index, (type, count) ->
            val isSelected = selectedType == type
            val shapes = if (index == 0) {
                ButtonGroupDefaults.connectedLeadingButtonShapes()
            } else {
                ButtonGroupDefaults.connectedTrailingButtonShapes()
            }

            FilledTonalToggleButton(
                checked = isSelected,
                onCheckedChange = { checked ->
                    if (checked) {
                        onSelectType(type)
                    }
                },
                buttonSize = ToggleButtonSize.Small,
                shapes = shapes,
                colors = FilledTonalToggleButtonDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    checkedContainerColor = transactionTypeContainerColor(type),
                    checkedContentColor = transactionTypeOnContainerColor(type),
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(type.labelRes()),
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ManageCategoryRow(
    item: TransactionCategoryWithCount,
    shapes: ListItemShapes,
    onRenameClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val countLabel = if (item.transactionCount == 0) {
        stringResource(R.string.manage_categories_no_transactions)
    } else {
        pluralStringResource(
            R.plurals.transactions_count,
            item.transactionCount,
            item.transactionCount,
        )
    }

    SegmentedListItem(
        shapes = shapes,
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        contentPadding = PaddingValues(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        supportingContent = {
            Text(
                text = countLabel,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                IconButton(
                    onClick = onRenameClick,
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_edit),
                        contentDescription = stringResource(
                            R.string.manage_categories_rename_action,
                            item.category.name,
                        ),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                IconButton(
                    onClick = onDeleteClick,
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete),
                        contentDescription = stringResource(
                            R.string.manage_categories_delete_action,
                            item.category.name,
                        ),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
    ) {
        Text(
            text = item.category.name,
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ManageCategoriesEmptyState(
    type: TransactionType,
    onCreateCategory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(
                    if (type == TransactionType.INCOME) {
                        R.string.manage_categories_empty_income_title
                    } else {
                        R.string.manage_categories_empty_expense_title
                    },
                ),
                style = MaterialTheme.typography.titleLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.manage_categories_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onCreateCategory,
                shapes = ButtonDefaults.shapes(),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.manage_categories_add_button))
            }
        }
    }
}

@Composable
internal fun CategoryNameEditorDialog(
    title: String,
    subtitle: String?,
    placeholder: String,
    confirmLabel: String,
    categoryNameState: TextFieldState,
    error: ManageCategoryNameError?,
    isSubmitting: Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                if (subtitle != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    state = categoryNameState,
                    labelPosition = TextFieldLabelPosition.Inside(),
                    label = { Text(text = stringResource(R.string.create_category_name_label)) },
                    placeholder = { Text(text = placeholder) },
                    isError = error != null,
                    supportingText = error?.let { nameError ->
                        {
                            Text(
                                text = when (nameError) {
                                    ManageCategoryNameError.BLANK ->
                                        stringResource(R.string.create_category_error_blank)

                                    ManageCategoryNameError.DUPLICATE ->
                                        stringResource(R.string.create_category_error_duplicate)
                                },
                            )
                        }
                    },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    shape = OutlinedTextFieldDefaults.roundedShape,
                    colors = OutlinedTextFieldDefaults.tonalColors(),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    onKeyboardAction = { onConfirm() },
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismissRequest,
                        shapes = ButtonDefaults.shapes(),
                        enabled = !isSubmitting,
                    ) {
                        Text(text = stringResource(R.string.action_cancel))
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = onConfirm,
                        shapes = ButtonDefaults.shapes(),
                        enabled = !isSubmitting,
                    ) {
                        Text(text = confirmLabel)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeleteCategoryConfirmDialog(
    item: TransactionCategoryWithCount,
    isSubmitting: Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val message = if (item.transactionCount == 0) {
        stringResource(R.string.manage_categories_delete_dialog_message_empty)
    } else {
        pluralStringResource(
            R.plurals.manage_categories_delete_dialog_message_with_transactions,
            item.transactionCount,
            item.transactionCount,
        )
    }

    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
            ) {
                Text(
                    text = stringResource(
                        R.string.manage_categories_delete_dialog_title,
                        item.category.name,
                    ),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismissRequest,
                        shapes = ButtonDefaults.shapes(),
                        enabled = !isSubmitting,
                    ) {
                        Text(text = stringResource(R.string.action_cancel))
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = onConfirm,
                        shapes = ButtonDefaults.shapes(),
                        enabled = !isSubmitting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                    ) {
                        Text(text = stringResource(R.string.action_delete))
                    }
                }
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
