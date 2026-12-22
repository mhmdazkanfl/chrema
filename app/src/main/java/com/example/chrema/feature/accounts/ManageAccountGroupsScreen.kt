package com.example.chrema.feature.accounts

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Shape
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
import com.example.chrema.data.repository.AccountGroup
import com.example.chrema.data.repository.AccountGroupWithCount
import com.example.chrema.navigation.ManageAccountGroupsNavKey
import com.example.chrema.ui.theme.ChremaTheme

private val MANAGE_HORIZONTAL_PADDING = 20.dp
private val MANAGE_ITEM_GAP = 2.dp

private val ManageSingleItemShape = RoundedCornerShape(20.dp)
private val ManageTopItemShape = RoundedCornerShape(
    topStart = 20.dp,
    topEnd = 20.dp,
    bottomStart = 6.dp,
    bottomEnd = 6.dp,
)
private val ManageMiddleItemShape = RoundedCornerShape(6.dp)
private val ManageBottomItemShape = RoundedCornerShape(
    topStart = 6.dp,
    topEnd = 6.dp,
    bottomStart = 20.dp,
    bottomEnd = 20.dp,
)

fun EntryProviderScope<NavKey>.manageAccountGroupsEntry(
    onNavigateBack: () -> Unit,
) {
    entry<ManageAccountGroupsNavKey> {
        val manageViewModel: ManageAccountGroupsViewModel = viewModel(
            factory = ManageAccountGroupsViewModel.Factory,
        )
        val uiState by manageViewModel.uiState.collectAsStateWithLifecycle()

        ManageAccountGroupsScreen(
            uiState = uiState,
            onNavigateBack = onNavigateBack,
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
fun ManageAccountGroupsScreen(
    uiState: ManageAccountGroupsUiState,
    onNavigateBack: () -> Unit,
    onOpenCreateDialog: () -> Unit,
    onOpenRenameDialog: (AccountGroup) -> Unit,
    onOpenDeleteDialog: (AccountGroupWithCount) -> Unit,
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

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ManageGroupsTopBar(
                isScrolled = isScrolled,
                onNavigateBack = onNavigateBack,
            )

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = MANAGE_HORIZONTAL_PADDING,
                    end = MANAGE_HORIZONTAL_PADDING,
                    top = 16.dp,
                    bottom = 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(MANAGE_ITEM_GAP),
            ) {
                if (!uiState.isLoading && uiState.groups.isEmpty()) {
                    item(key = "groups_empty") {
                        ManageGroupsEmptyState(
                            onAddGroup = onOpenCreateDialog,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                        )
                    }
                } else {
                    itemsIndexed(
                        items = uiState.groups,
                        key = { _, item -> "manage_group_${item.group.id}" },
                    ) { index, item ->
                        val shape = manageGroupRowShape(
                            index = index,
                            count = uiState.groups.size,
                        )
                        ManageGroupRow(
                            item = item,
                            shape = shape,
                            onRenameClick = { onOpenRenameDialog(item.group) },
                            onDeleteClick = { onOpenDeleteDialog(item) },
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = uiState.groups.isNotEmpty(),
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
                    Text(text = stringResource(R.string.manage_groups_add_button))
                },
            )
        }
    }

    when (val dialog = uiState.activeDialog) {
        is ManageGroupDialogState.Create -> {
            GroupNameEditorDialog(
                title = stringResource(R.string.create_group_dialog_title),
                subtitle = stringResource(R.string.create_group_dialog_subtitle),
                confirmLabel = stringResource(R.string.action_create),
                groupName = dialog.name,
                error = dialog.error,
                isSubmitting = dialog.isSubmitting,
                onGroupNameChange = onDialogNameChange,
                onDismissRequest = onDismissDialog,
                onConfirm = onConfirmCreate,
            )
        }

        is ManageGroupDialogState.Rename -> {
            GroupNameEditorDialog(
                title = stringResource(R.string.manage_groups_rename_dialog_title),
                subtitle = null,
                confirmLabel = stringResource(R.string.action_save),
                groupName = dialog.name,
                error = dialog.error,
                isSubmitting = dialog.isSubmitting,
                onGroupNameChange = onDialogNameChange,
                onDismissRequest = onDismissDialog,
                onConfirm = onConfirmRename,
            )
        }

        is ManageGroupDialogState.Delete -> {
            DeleteGroupConfirmDialog(
                item = dialog.groupWithCount,
                isSubmitting = dialog.isSubmitting,
                onDismissRequest = onDismissDialog,
                onConfirm = onConfirmDelete,
            )
        }

        null -> Unit
    }
}

@Composable
private fun ManageGroupsTopBar(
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
        label = "manageGroupsTopBarColor",
    )
    val dividerAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "manageGroupsTopBarDividerAlpha",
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
                    text = stringResource(R.string.manage_groups_title),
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
private fun ManageGroupRow(
    item: AccountGroupWithCount,
    shape: Shape,
    onRenameClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val countLabel = if (item.accountCount == 0) {
        stringResource(R.string.manage_groups_no_accounts)
    } else {
        pluralStringResource(
            R.plurals.manage_groups_account_count,
            item.accountCount,
            item.accountCount,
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
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.group.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }

            IconButton(onClick = onRenameClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_edit),
                    contentDescription = stringResource(
                        R.string.manage_groups_rename_action,
                        item.group.name,
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            IconButton(onClick = onDeleteClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete),
                    contentDescription = stringResource(
                        R.string.manage_groups_delete_action,
                        item.group.name,
                    ),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun ManageGroupsEmptyState(
    onAddGroup: () -> Unit,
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
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_folder),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.manage_groups_empty_title),
                style = MaterialTheme.typography.titleLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.manage_groups_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(onClick = onAddGroup) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.manage_groups_add_button))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GroupNameEditorDialog(
    title: String,
    subtitle: String?,
    confirmLabel: String,
    groupName: String,
    error: ManageGroupNameError?,
    isSubmitting: Boolean,
    onGroupNameChange: (String) -> Unit,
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
                    value = groupName,
                    onValueChange = onGroupNameChange,
                    label = { Text(text = stringResource(R.string.create_group_name_label)) },
                    placeholder = {
                        Text(text = stringResource(R.string.create_group_name_placeholder))
                    },
                    isError = error != null,
                    supportingText = error?.let { groupError ->
                        {
                            Text(
                                text = when (groupError) {
                                    ManageGroupNameError.BLANK ->
                                        stringResource(R.string.create_group_error_blank)

                                    ManageGroupNameError.DUPLICATE ->
                                        stringResource(R.string.create_group_error_duplicate)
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
private fun DeleteGroupConfirmDialog(
    item: AccountGroupWithCount,
    isSubmitting: Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val message = if (item.accountCount > 0) {
        pluralStringResource(
            R.plurals.manage_groups_delete_dialog_message_with_accounts,
            item.accountCount,
            item.accountCount,
        )
    } else {
        stringResource(R.string.manage_groups_delete_dialog_message_empty)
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
                        R.string.manage_groups_delete_dialog_title,
                        item.group.name,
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

private fun manageGroupRowShape(index: Int, count: Int): Shape = when {
    count <= 1 -> ManageSingleItemShape
    index == 0 -> ManageTopItemShape
    index == count - 1 -> ManageBottomItemShape
    else -> ManageMiddleItemShape
}

@Preview(name = "Populated - Light", showBackground = true)
@Preview(
    name = "Populated - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ManageAccountGroupsScreenPreview() {
    ChremaTheme {
        Surface {
            ManageAccountGroupsScreen(
                uiState = ManageAccountGroupsUiState(
                    isLoading = false,
                    groups = listOf(
                        AccountGroupWithCount(
                            group = AccountGroup(id = 1, name = "Bank"),
                            accountCount = 2,
                        ),
                        AccountGroupWithCount(
                            group = AccountGroup(id = 2, name = "Cash"),
                            accountCount = 1,
                        ),
                        AccountGroupWithCount(
                            group = AccountGroup(id = 3, name = "Investments"),
                            accountCount = 0,
                        ),
                    ),
                ),
                onNavigateBack = {},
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
