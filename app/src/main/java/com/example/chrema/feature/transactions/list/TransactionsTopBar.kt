package com.example.chrema.feature.transactions.list

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.chrema.R
import com.example.chrema.ui.ChremaTopAppBar
import com.example.chrema.ui.theme.ChremaThemeDefaults

@Composable
internal fun TransactionsStickyHeader(
    isScrolled: Boolean,
    showSearchAction: Boolean,
    isSearchExpanded: Boolean,
    searchQueryState: TextFieldState,
    onManageCategories: () -> Unit,
    onToggleSearch: () -> Unit,
    onClearSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchBackState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)

    NavigationBackHandler(
        state = searchBackState,
        isBackEnabled = showSearchAction && isSearchExpanded,
    ) {
        keyboardController?.hide()
        onToggleSearch()
    }

    ChremaTopAppBar(
        title = stringResource(R.string.nav_transactions),
        isScrolled = isScrolled || isSearchExpanded,
        modifier = modifier,
        actions = {
            Row(
                modifier = Modifier.padding(end = spacing.topBarActionEnd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
            ) {
                FilledTonalButton(
                    onClick = onManageCategories,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = spacing.compactButtonContentPadding,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_category),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(spacing.compactGap))
                    Text(text = stringResource(R.string.transactions_categories_button))
                }

                if (showSearchAction) {
                    FilledTonalIconToggleButton(
                        checked = isSearchExpanded,
                        onCheckedChange = {
                            if (isSearchExpanded) {
                                keyboardController?.hide()
                            }
                            onToggleSearch()
                        },
                        shapes = IconButtonDefaults.toggleableShapes(),
                    ) {
                        Icon(
                            painter = painterResource(
                                if (isSearchExpanded) R.drawable.ic_close else R.drawable.ic_search,
                            ),
                            contentDescription = stringResource(
                                if (isSearchExpanded) {
                                    R.string.transactions_search_close
                                } else {
                                    R.string.transactions_search_open
                                },
                            ),
                        )
                    }
                }
            }
        },
        bottomContent = {
            AnimatedVisibility(
                visible = showSearchAction && isSearchExpanded,
                enter = expandVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) +
                    fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                exit = shrinkVertically(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) +
                    fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
            ) {
                val focusRequester = remember { FocusRequester() }
                val hasQuery by remember(searchQueryState) {
                    derivedStateOf { searchQueryState.text.isNotEmpty() }
                }
                LaunchedEffect(Unit) {
                    focusRequester.requestFocus()
                }

                OutlinedTextField(
                    state = searchQueryState,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.transactions_search_placeholder),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_search),
                            contentDescription = null,
                            modifier = Modifier
                                .padding(start = spacing.sm)
                                .size(20.dp),
                        )
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (hasQuery) {
                                    onClearSearch()
                                } else {
                                    keyboardController?.hide()
                                    onToggleSearch()
                                }
                            },
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier.padding(end = spacing.sm),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_cancel),
                                contentDescription = stringResource(
                                    if (hasQuery) {
                                        R.string.transactions_search_clear
                                    } else {
                                        R.string.transactions_search_close
                                    },
                                ),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    onKeyboardAction = { keyboardController?.hide() },
                    shape = OutlinedTextFieldDefaults.roundedShape,
                    colors = OutlinedTextFieldDefaults.tonalColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = spacing.screenHorizontal,
                            end = spacing.screenHorizontal,
                            bottom = spacing.md,
                        )
                        .focusRequester(focusRequester),
                )
            }
        },
    )
}
