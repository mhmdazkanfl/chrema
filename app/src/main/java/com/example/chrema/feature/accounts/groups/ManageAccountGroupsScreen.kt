package com.example.chrema.feature.accounts.groups

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.example.chrema.R
import com.example.chrema.data.repository.AccountGroup
import com.example.chrema.data.repository.AccountGroupWithCount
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
fun ManageAccountGroupsScreen(
    uiState: ManageAccountGroupsUiState,
    dialogGroupNameState: TextFieldState,
    onNavigateBack: () -> Unit,
    onOpenCreateDialog: () -> Unit,
    onOpenRenameDialog: (AccountGroup) -> Unit,
    onOpenDeleteDialog: (AccountGroupWithCount) -> Unit,
    onDismissDialog: () -> Unit,
    onConfirmCreate: () -> Unit,
    onConfirmRename: () -> Unit,
    onConfirmDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val listState = rememberLazyListState()
    val isScrolled by listState.rememberIsScrolledState()

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ChremaTopAppBar(
                title = stringResource(R.string.manage_groups_title),
                isScrolled = isScrolled,
                onNavigateBack = onNavigateBack,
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
                        top = spacing.screenTop,
                        bottom = spacing.fabScrollBottom,
                    ),
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                ) {
                    if (uiState.groups.isEmpty()) {
                        item(key = "groups_empty", contentType = "empty_state") {
                            ChremaEmptyState(
                                iconRes = R.drawable.ic_folder,
                                title = stringResource(R.string.manage_groups_empty_title),
                                description = stringResource(R.string.manage_groups_empty_subtitle),
                                primaryAction = ChremaEmptyStateAction(
                                    label = stringResource(R.string.manage_groups_add_button),
                                    onClick = onOpenCreateDialog,
                                    iconRes = R.drawable.ic_add,
                                ),
                                colors = ChremaEmptyStateDefaults.secondaryColors(),
                                badgePolygons = ChremaEmptyStateDefaults.SecondaryPolygons,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = spacing.sm),
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = uiState.groups,
                            key = { _, item -> "manage_group_${item.group.id}" },
                            contentType = { _, _ -> "group_row" },
                        ) { index, item ->
                            ManageGroupRow(
                                item = item,
                                shapes = ListItemDefaults.segmentedShapes(
                                    index = index,
                                    count = uiState.groups.size,
                                ),
                                onRenameClick = { onOpenRenameDialog(item.group) },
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
            text = { Text(text = stringResource(R.string.manage_groups_add_button)) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(spacing.fabMargin)
                .animateFloatingActionButton(
                    visible = !uiState.isLoading && uiState.groups.isNotEmpty(),
                    alignment = Alignment.BottomEnd,
                ),
        )
    }

    when (val dialog = uiState.activeDialog) {
        is ManageGroupDialogState.Create -> {
            ChremaNameEditorDialog(
                title = stringResource(R.string.create_group_dialog_title),
                subtitle = stringResource(R.string.create_group_dialog_subtitle),
                fieldLabel = stringResource(R.string.create_group_name_label),
                placeholder = stringResource(R.string.create_group_name_placeholder),
                confirmLabel = stringResource(R.string.action_create),
                nameState = dialogGroupNameState,
                errorText = dialog.error?.toGroupErrorText(),
                isSubmitting = dialog.isSubmitting,
                onDismissRequest = onDismissDialog,
                onConfirm = onConfirmCreate,
            )
        }

        is ManageGroupDialogState.Rename -> {
            ChremaNameEditorDialog(
                title = stringResource(R.string.manage_groups_rename_dialog_title),
                fieldLabel = stringResource(R.string.create_group_name_label),
                placeholder = stringResource(R.string.create_group_name_placeholder),
                confirmLabel = stringResource(R.string.action_save),
                nameState = dialogGroupNameState,
                errorText = dialog.error?.toGroupErrorText(),
                isSubmitting = dialog.isSubmitting,
                onDismissRequest = onDismissDialog,
                onConfirm = onConfirmRename,
            )
        }

        is ManageGroupDialogState.Delete -> {
            val item = dialog.groupWithCount
            val message = if (item.accountCount > 0) {
                pluralStringResource(
                    R.plurals.manage_groups_delete_dialog_message_with_accounts,
                    item.accountCount,
                    item.accountCount,
                )
            } else {
                stringResource(R.string.manage_groups_delete_dialog_message_empty)
            }
            ChremaDeleteConfirmDialog(
                title = stringResource(R.string.manage_groups_delete_dialog_title, item.group.name),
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
private fun NameValidationError.toGroupErrorText(): String = when (this) {
    NameValidationError.BLANK -> stringResource(R.string.create_group_error_blank)
    NameValidationError.DUPLICATE -> stringResource(R.string.create_group_error_duplicate)
}

@Composable
private fun ManageGroupRow(
    item: AccountGroupWithCount,
    shapes: ListItemShapes,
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

    val spacing = ChremaThemeDefaults.spacing
    SegmentedListItem(
        shapes = shapes,
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        contentPadding = spacing.listItemActionContentPadding,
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
                horizontalArrangement = Arrangement.spacedBy(spacing.xxs),
            ) {
                IconButton(
                    onClick = onRenameClick,
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_edit),
                        contentDescription = stringResource(
                            R.string.manage_groups_rename_action,
                            item.group.name,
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
                            R.string.manage_groups_delete_action,
                            item.group.name,
                        ),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
    ) {
        Text(
            text = item.group.name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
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
                dialogGroupNameState = rememberTextFieldState(),
                onNavigateBack = {},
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
