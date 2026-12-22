package com.example.chrema.feature.transactions

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
private val MANAGE_ITEM_GAP = 2.dp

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
            onNavigateBack = onNavigateBack,
            onSelectType = manageViewModel::onSelectType,
            onOpenCreateDialog = manageViewModel::onOpenCreateDialog,
            onOpenRenameDialog = manageViewModel::onOpenRenameDialog,
            onOpenDeleteDialog = manageViewModel::onOpenDeleteDialog,
            onDismissDialog = manageViewModel::onDismissDialog,
            onDialogNameChange = manageViewModel::onDialogNameChange,
            onConfirmCreate = manageViewModel::onConfirmCreate,
            onConfirmRename = manageViewModel::onConfirmRename,
            onConfirmDelete = manageViewModel::onConfirmDelete,
        )
    }
}

@Composable
fun ManageCategoriesScreen(
    uiState: ManageCategoriesUiState,
    onNavigateBack: () -> Unit,
    onSelectType: (TransactionType) -> Unit,
    onOpenCreateDialog: () -> Unit,
    onOpenRenameDialog: (TransactionCategory) -> Unit,
    onOpenDeleteDialog: (TransactionCategoryWithCount) -> Unit,
    onDismissDialog: () -> Unit,
    onDialogNameChange: (String) -> Unit,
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
                verticalArrangement = Arrangement.spacedBy(MANAGE_ITEM_GAP),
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
                        val shape = transactionRowShape(
                            index = index,
                            count = visibleCategories.size,
                        )
                        ManageCategoryRow(
                            item = item,
                            shape = shape,
                            onRenameClick = { onOpenRenameDialog(item.category) },
                            onDeleteClick = { onOpenDeleteDialog(item) },
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = visibleCategories.isNotEmpty(),
            enter = fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()) +
                scaleIn(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()),
            exit = fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()) +
                scaleOut(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        ) {
            ExtendedFloatingActionButton(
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
            )
        }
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
                categoryName = dialog.name,
                error = dialog.error,
                isSubmitting = dialog.isSubmitting,
                onCategoryNameChange = onDialogNameChange,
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
                categoryName = dialog.name,
                error = dialog.error,
                isSubmitting = dialog.isSubmitting,
                onCategoryNameChange = onDialogNameChange,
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.action_back),
                    )
                }

                Text(
                    text = stringResource(R.string.manage_categories_title),
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }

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

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            types.forEach { (type, count) ->
                val isSelected = selectedType == type
                val containerColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        transactionTypeContainerColor(type)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                    label = "categoryTabContainer_${type.name}",
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        transactionTypeOnContainerColor(type)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                    label = "categoryTabContent_${type.name}",
                )

                Surface(
                    shape = CircleShape,
                    color = containerColor,
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .selectable(
                            selected = isSelected,
                            role = Role.Tab,
                            onClick = { onSelectType(type) },
                        ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp, horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = stringResource(type.labelRes()),
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = contentColor.copy(alpha = 0.78f),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ManageCategoryRow(
    item: TransactionCategoryWithCount,
    shape: Shape,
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

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.category.name,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(onClick = onRenameClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_edit),
                    contentDescription = stringResource(
                        R.string.manage_categories_rename_action,
                        item.category.name,
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            IconButton(onClick = onDeleteClick) {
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

            Button(onClick = onCreateCategory) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CategoryNameEditorDialog(
    title: String,
    subtitle: String?,
    placeholder: String,
    confirmLabel: String,
    categoryName: String,
    error: ManageCategoryNameError?,
    isSubmitting: Boolean,
    onCategoryNameChange: (String) -> Unit,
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
                    value = categoryName,
                    onValueChange = onCategoryNameChange,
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
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onConfirm() },
                    ),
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
                        enabled = !isSubmitting,
                    ) {
                        Text(text = stringResource(R.string.action_cancel))
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = onConfirm,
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
                        enabled = !isSubmitting,
                    ) {
                        Text(text = stringResource(R.string.action_cancel))
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = onConfirm,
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
                onNavigateBack = {},
                onSelectType = {},
                onOpenCreateDialog = {},
                onOpenRenameDialog = {},
                onOpenDeleteDialog = {},
                onDismissDialog = {},
                onDialogNameChange = {},
                onConfirmCreate = {},
                onConfirmRename = {},
                onConfirmDelete = {},
            )
        }
    }
}
