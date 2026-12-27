package com.example.chrema.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.example.chrema.R
import com.example.chrema.ui.theme.ChremaThemeDefaults

enum class NameValidationError {
    BLANK,
    DUPLICATE,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChremaDialogShell(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
    actions: @Composable () -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = AlertDialogDefaults.TonalElevation,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(spacing.dialogPadding),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                if (subtitle != null) {
                    Spacer(modifier = Modifier.height(spacing.dialogTitleGap))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(modifier = Modifier.height(spacing.dialogBodyGap))

                content()

                Spacer(modifier = Modifier.height(spacing.dialogActionsTopGap))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    actions()
                }
            }
        }
    }
}

@Composable
fun ChremaNameEditorDialog(
    title: String,
    fieldLabel: String,
    placeholder: String,
    confirmLabel: String,
    nameState: TextFieldState,
    errorText: String?,
    isSubmitting: Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    val spacing = ChremaThemeDefaults.spacing
    ChremaDialogShell(
        title = title,
        subtitle = subtitle,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        content = {
            OutlinedTextField(
                state = nameState,
                labelPosition = TextFieldLabelPosition.Inside(),
                label = { Text(text = fieldLabel) },
                placeholder = { Text(text = placeholder) },
                isError = errorText != null,
                supportingText = errorText?.let { text -> { Text(text = text) } },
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
        },
        actions = {
            TextButton(
                onClick = onDismissRequest,
                shapes = ButtonDefaults.shapes(),
                enabled = !isSubmitting,
            ) {
                Text(text = stringResource(R.string.action_cancel))
            }

            Spacer(modifier = Modifier.width(spacing.dialogActionGap))

            Button(
                onClick = onConfirm,
                shapes = ButtonDefaults.shapes(),
                enabled = !isSubmitting,
            ) {
                Text(text = confirmLabel)
            }
        },
    )
}

@Composable
fun ChremaDeleteConfirmDialog(
    title: String,
    message: String,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    confirmLabel: String = stringResource(R.string.action_delete),
    isSubmitting: Boolean = false,
) {
    val spacing = ChremaThemeDefaults.spacing
    ChremaDialogShell(
        title = title,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        content = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        actions = {
            TextButton(
                onClick = onDismissRequest,
                shapes = ButtonDefaults.shapes(),
                enabled = !isSubmitting,
            ) {
                Text(text = stringResource(R.string.action_cancel))
            }

            Spacer(modifier = Modifier.width(spacing.dialogActionGap))

            Button(
                onClick = onConfirm,
                shapes = ButtonDefaults.shapes(),
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                Text(text = confirmLabel)
            }
        },
    )
}
