package com.example.chrema.feature.debts.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorPosition
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.window.PopupProperties
import com.example.chrema.R
import com.example.chrema.ui.DropdownOptionsScrollColumn
import com.example.chrema.ui.theme.ChremaThemeDefaults

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DebtCounterpartyField(
    state: TextFieldState,
    recentPeople: List<String>,
    errorText: String?,
    onSelectRecentPerson: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val scaleSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

    var anchorWidthPx by remember { mutableIntStateOf(0) }
    var isFocused by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    var openedViaChevron by remember { mutableStateOf(false) }
    var skipNextAutoExpand by remember { mutableStateOf(true) }

    val query = state.text.toString().trim()
    val hasRecentPeople = recentPeople.isNotEmpty()
    val isExactMatch = remember(query, recentPeople) {
        query.isNotEmpty() && recentPeople.any { it.equals(query, ignoreCase = true) }
    }
    val filteredPeople = remember(query, recentPeople, isExactMatch) {
        when {
            query.isEmpty() || isExactMatch -> recentPeople
            else -> recentPeople.filter { it.contains(query, ignoreCase = true) }
        }
    }

    LaunchedEffect(query) {
        if (skipNextAutoExpand) {
            skipNextAutoExpand = false
            return@LaunchedEffect
        }
        if (isFocused && hasRecentPeople) {
            openedViaChevron = false
            expanded = query.isNotEmpty() && !isExactMatch && filteredPeople.isNotEmpty()
        }
    }

    val showPopup = hasRecentPeople && expanded && filteredPeople.isNotEmpty()
    val chevronRotation = animateFloatAsState(
        targetValue = if (showPopup) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "counterpartyPickerChevron",
    )

    ExposedDropdownMenuBox(
        expanded = showPopup,
        onExpandedChange = { nextExpanded ->
            if (hasRecentPeople) {
                openedViaChevron = false
                expanded = nextExpanded
            }
        },
        modifier = modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            state = state,
            labelPosition = TextFieldLabelPosition.Inside(),
            label = { Text(text = stringResource(R.string.debt_form_counterparty_label)) },
            placeholder = { Text(text = stringResource(R.string.debt_form_counterparty_placeholder)) },
            isError = errorText != null,
            supportingText = errorText?.let { message -> { Text(text = message) } },
            trailingIcon = if (hasRecentPeople || query.isNotEmpty()) {
                {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.none),
                        modifier = Modifier.padding(end = spacing.xs),
                    ) {
                        AnimatedVisibility(
                            visible = query.isNotEmpty() && isFocused,
                            enter = fadeIn(animationSpec = fadeSpec) + scaleIn(
                                initialScale = 0.8f,
                                animationSpec = scaleSpec,
                            ),
                            exit = fadeOut(animationSpec = fadeSpec) + scaleOut(
                                targetScale = 0.8f,
                                animationSpec = scaleSpec,
                            ),
                        ) {
                            IconButton(
                                onClick = {
                                    skipNextAutoExpand = true
                                    state.clearText()
                                    if (hasRecentPeople) {
                                        expanded = true
                                    }
                                },
                                shapes = IconButtonDefaults.shapes(),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_close),
                                    contentDescription = stringResource(R.string.debt_form_counterparty_clear),
                                )
                            }
                        }

                        if (hasRecentPeople) {
                            IconButton(
                                onClick = {
                                    val next = !expanded
                                    openedViaChevron = next
                                    if (next) {
                                        focusManager.clearFocus()
                                    }
                                    expanded = next
                                },
                                shapes = IconButtonDefaults.shapes(),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_keyboard_arrow_down),
                                    contentDescription = stringResource(R.string.debt_form_counterparty_suggestions),
                                    modifier = Modifier.graphicsLayer {
                                        rotationZ = chevronRotation.value
                                    },
                                )
                            }
                        }
                    }
                }
            } else {
                null
            },
            lineLimits = TextFieldLineLimits.SingleLine,
            shape = OutlinedTextFieldDefaults.roundedShape,
            colors = OutlinedTextFieldDefaults.tonalColors(),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(
                    type = ExposedDropdownMenuAnchorType.PrimaryEditable,
                    enabled = hasRecentPeople,
                )
                .onFocusChanged { focusState ->
                    isFocused = focusState.isFocused
                    if (!focusState.isFocused && !openedViaChevron) {
                        expanded = false
                    }
                }
                .onSizeChanged { size -> anchorWidthPx = size.width },
        )

        DropdownMenuPopup(
            expanded = showPopup,
            onDismissRequest = {
                expanded = false
                openedViaChevron = false
            },
            popupPositionProvider = MenuDefaults.rememberDropdownMenuPopupPositionProvider(
                dropdownMenuAnchorPosition = MenuAnchorPosition.Below,
                offset = DpOffset(x = -spacing.dropdownMenuShadowHorizontal, y = spacing.none),
            ),
            properties = PopupProperties(focusable = openedViaChevron),
            modifier = Modifier
                .exposedDropdownSize(matchAnchorWidth = false)
                .padding(
                    start = spacing.dropdownMenuShadowHorizontal,
                    top = spacing.dropdownMenuShadowTop,
                    end = spacing.dropdownMenuShadowHorizontal,
                    bottom = spacing.dropdownMenuShadowBottom,
                ),
        ) {
            val groupModifier = if (anchorWidthPx > 0) {
                Modifier.width(with(density) { anchorWidthPx.toDp() })
            } else {
                Modifier.fillMaxWidth()
            }

            DropdownMenuGroup(
                shapes = MenuDefaults.groupShape(index = 0, count = 1),
                modifier = groupModifier,
            ) {
                DropdownOptionsScrollColumn(modifier = Modifier.fillMaxWidth()) {
                    filteredPeople.forEachIndexed { index, person ->
                        val isSelected = person.equals(query, ignoreCase = true)
                        SelectableDropdownMenuItem(
                            selected = isSelected,
                            onClick = {
                                skipNextAutoExpand = true
                                expanded = false
                                onSelectRecentPerson(person)
                                focusManager.clearFocus()
                            },
                            text = {
                                Text(
                                    text = person,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            shapes = MenuDefaults.itemShape(
                                index = index,
                                count = filteredPeople.size,
                            ),
                            selectedLeadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_check),
                                    contentDescription = null,
                                    modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}
