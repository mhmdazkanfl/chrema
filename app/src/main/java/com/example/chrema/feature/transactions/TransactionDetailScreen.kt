package com.example.chrema.feature.transactions

import android.content.res.Configuration
import android.text.format.DateFormat
import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.chrema.R
import com.example.chrema.data.repository.TransactionAccountRef
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.navigation.TransactionDetailNavKey
import com.example.chrema.ui.theme.ChremaTheme
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DETAIL_HORIZONTAL_PADDING = 20.dp

fun EntryProviderScope<NavKey>.transactionDetailEntry(
    onNavigateBack: () -> Unit,
    onEditTransaction: (Long) -> Unit,
    onDuplicateTransaction: (Long) -> Unit,
    onAccountClick: (Long) -> Unit,
) {
    entry<TransactionDetailNavKey> { (transactionId) ->
        val detailViewModel: TransactionDetailViewModel = viewModel(
            factory = TransactionDetailViewModel.factory(transactionId = transactionId),
        )
        val uiState by detailViewModel.uiState.collectAsStateWithLifecycle()

        LaunchedEffect(uiState.isDeleted) {
            if (uiState.isDeleted) {
                onNavigateBack()
            }
        }

        TransactionDetailScreen(
            uiState = uiState,
            onNavigateBack = onNavigateBack,
            onEditTransaction = { onEditTransaction(transactionId) },
            onDuplicateTransaction = { onDuplicateTransaction(transactionId) },
            onAccountClick = onAccountClick,
            onOpenDeleteDialog = detailViewModel::onOpenDeleteDialog,
            onDismissDeleteDialog = detailViewModel::onDismissDeleteDialog,
            onConfirmDelete = detailViewModel::onConfirmDelete,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TransactionDetailScreen(
    uiState: TransactionDetailUiState,
    onNavigateBack: () -> Unit,
    onEditTransaction: () -> Unit,
    onDuplicateTransaction: () -> Unit,
    onAccountClick: (Long) -> Unit,
    onOpenDeleteDialog: () -> Unit,
    onDismissDeleteDialog: () -> Unit,
    onConfirmDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val isScrolled by remember { derivedStateOf { scrollState.value > 0 } }

    val configuration = LocalConfiguration.current
    val locale = remember(configuration) {
        val configLocale = configuration.locales[0]
        if ((configLocale != null) && configLocale.country.isNotEmpty()) {
            configLocale
        } else {
            Locale.getDefault()
        }
    }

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
                        .padding(DETAIL_HORIZONTAL_PADDING),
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
                            horizontal = DETAIL_HORIZONTAL_PADDING,
                            vertical = 16.dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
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
                }
            }
        }
    }

    if (uiState.isDeleteDialogOpen) {
        AlertDialog(
            onDismissRequest = onDismissDeleteDialog,
            title = {
                Text(text = stringResource(R.string.transaction_delete_dialog_title))
            },
            text = {
                Text(text = stringResource(R.string.transaction_delete_dialog_message))
            },
            confirmButton = {
                TextButton(
                    enabled = !uiState.isDeleting,
                    onClick = onConfirmDelete,
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(text = stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !uiState.isDeleting,
                    onClick = onDismissDeleteDialog,
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun TransactionDetailTopBar(
    showActions: Boolean,
    isScrolled: Boolean,
    onNavigateBack: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor by animateColorAsState(
        targetValue = if (isScrolled) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "txDetailTopBarColor",
    )
    val dividerAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "txDetailTopBarDividerAlpha",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = containerColor,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.transaction_detail_title),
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
                actions = {
                    if (showActions) {
                        IconButton(
                            onClick = onDuplicate,
                            shapes = IconButtonDefaults.shapes(),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_content_copy),
                                contentDescription = stringResource(R.string.transaction_detail_duplicate),
                            )
                        }

                        IconButton(
                            onClick = onDelete,
                            shapes = IconButtonDefaults.shapes(),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_delete),
                                contentDescription = stringResource(R.string.transaction_detail_delete),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }

                        FilledTonalButton(
                            onClick = onEdit,
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.padding(end = 8.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_edit),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.account_detail_edit_button))
                        }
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
private fun TransactionDetailHeroCard(
    transaction: TransactionRecord,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val containerColor = transactionTypeContainerColor(transaction.type)
    val contentColor = transactionTypeOnContainerColor(transaction.type)
    val categoryName = transaction.category?.name
    val typeLabel = stringResource(transaction.type.labelRes())
    val deletedAccountLabel = stringResource(R.string.transactions_transfer_deleted_account)

    val heroTitle = when {
        transaction.title.isNotBlank() -> transaction.title
        transaction.type == TransactionType.TRANSFER -> stringResource(
            R.string.transactions_transfer_route,
            transaction.account.name,
            transaction.destinationAccount?.name ?: deletedAccountLabel,
        )

        categoryName != null -> categoryName
        else -> typeLabel
    }

    val formattedAmount = remember(transaction.type, transaction.amount, locale) {
        formatSignedTransactionAmount(
            type = transaction.type,
            amount = transaction.amount,
            locale = locale,
        )
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = containerColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = contentColor.copy(alpha = 0.12f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        painter = painterResource(transaction.type.iconRes()),
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = stringResource(transaction.type.labelRes()),
                        style = MaterialTheme.typography.labelMediumEmphasized,
                        color = contentColor,
                    )
                }
            }

            Text(
                text = formattedAmount,
                style = MaterialTheme.typography.headlineLargeEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = contentColor,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 20.sp,
                    maxFontSize = 36.sp,
                ),
            )

            Text(
                text = heroTitle,
                style = MaterialTheme.typography.titleMedium,
                color = contentColor.copy(alpha = 0.85f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private data class DetailRowSpec(
    val label: String,
    val value: String,
    val isMuted: Boolean = false,
    @param:DrawableRes val iconRes: Int? = null,
    val onClick: (() -> Unit)? = null,
)

@Composable
private fun TransactionDetailsSection(
    transaction: TransactionRecord,
    locale: Locale,
    onAccountClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "yMMMd"), locale)
    }
    val occurredDateText = remember(transaction.occurredAt, dateFormatter) {
        Instant.ofEpochMilli(transaction.occurredAt)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(dateFormatter)
    }
    val createdDateText = remember(transaction.createdAt, dateFormatter) {
        Instant.ofEpochMilli(transaction.createdAt)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(dateFormatter)
    }

    val deletedAccountLabel = stringResource(R.string.transactions_transfer_deleted_account)
    val rows = buildList {
        if (transaction.type != TransactionType.TRANSFER) {
            val category = transaction.category
            add(
                DetailRowSpec(
                    label = stringResource(R.string.transaction_detail_category_label),
                    value = category?.name
                        ?: stringResource(R.string.transaction_detail_no_category),
                    isMuted = category == null,
                ),
            )
        }

        if (transaction.type == TransactionType.TRANSFER) {
            add(
                DetailRowSpec(
                    label = stringResource(R.string.transaction_detail_from_account_label),
                    value = transaction.account.name,
                    iconRes = R.drawable.ic_accounts_outlined,
                    onClick = { onAccountClick(transaction.account.id) },
                ),
            )
            val destination = transaction.destinationAccount
            add(
                DetailRowSpec(
                    label = stringResource(R.string.transaction_detail_to_account_label),
                    value = destination?.name ?: deletedAccountLabel,
                    isMuted = destination == null,
                    iconRes = R.drawable.ic_accounts_outlined,
                    onClick = destination?.let { dest -> { onAccountClick(dest.id) } },
                ),
            )
        } else {
            add(
                DetailRowSpec(
                    label = stringResource(R.string.transaction_detail_account_label),
                    value = transaction.account.name,
                    iconRes = R.drawable.ic_accounts_outlined,
                    onClick = { onAccountClick(transaction.account.id) },
                ),
            )
        }

        add(
            DetailRowSpec(
                label = stringResource(R.string.transaction_detail_date_label),
                value = occurredDateText,
                iconRes = R.drawable.ic_calendar_today,
            ),
        )

        val hasNote = transaction.note.isNotBlank()
        add(
            DetailRowSpec(
                label = stringResource(R.string.transaction_detail_note_label),
                value = if (hasNote) {
                    transaction.note
                } else {
                    stringResource(R.string.transaction_detail_no_note)
                },
                isMuted = !hasNote,
                iconRes = R.drawable.ic_notes,
            ),
        )

        add(
            DetailRowSpec(
                label = stringResource(R.string.transaction_detail_recorded_label),
                value = createdDateText,
            ),
        )
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.transaction_detail_section_title),
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            rows.forEachIndexed { index, spec ->
                TransactionDetailFieldRow(
                    spec = spec,
                    shapes = ListItemDefaults.segmentedShapes(
                        index = index,
                        count = rows.size,
                    ),
                )
            }
        }
    }
}

@Composable
private fun TransactionDetailFieldRow(
    spec: DetailRowSpec,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
) {
    val colors = ListItemDefaults.segmentedColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    )
    val contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    val leading: (@Composable () -> Unit)? = spec.iconRes?.let { iconRes ->
        {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
    val overline: @Composable () -> Unit = {
        Text(
            text = spec.label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    val valueContent: @Composable () -> Unit = {
        Text(
            text = spec.value,
            style = MaterialTheme.typography.bodyLarge,
            color = if (spec.isMuted) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
    }
    val trailing: (@Composable () -> Unit)? = if (spec.onClick != null) {
        {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    } else {
        null
    }

    if (spec.onClick != null) {
        SegmentedListItem(
            onClick = spec.onClick,
            shapes = shapes,
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            colors = colors,
            contentPadding = contentPadding,
            leadingContent = leading,
            overlineContent = overline,
            trailingContent = trailing,
            content = valueContent,
        )
    } else {
        SegmentedListItem(
            shapes = shapes,
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            colors = colors,
            contentPadding = contentPadding,
            leadingContent = leading,
            overlineContent = overline,
            content = valueContent,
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
                onAccountClick = {},
                onOpenDeleteDialog = {},
                onDismissDeleteDialog = {},
                onConfirmDelete = {},
            )
        }
    }
}
