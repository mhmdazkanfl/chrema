package com.example.chrema.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.chrema.R
import com.example.chrema.ui.ChremaEmptyState
import com.example.chrema.ui.ChremaEmptyStateDefaults
import com.example.chrema.ui.ChremaEmptyStateSize
import com.example.chrema.ui.ChremaTopAppBar
import com.example.chrema.ui.theme.ChremaThemeDefaults

inline fun <reified K : NavKey> EntryProviderScope<NavKey>.placeholderEntry(
    @StringRes titleRes: Int,
    @DrawableRes iconRes: Int,
) {
    entry<K> {
        ChremaPlaceholderScreen(
            titleRes = titleRes,
            iconRes = iconRes,
        )
    }
}

@Composable
fun ChremaPlaceholderScreen(
    @StringRes titleRes: Int,
    @DrawableRes iconRes: Int,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val title = stringResource(titleRes)

    Column(modifier = modifier.fillMaxSize()) {
        ChremaTopAppBar(
            title = title,
            isScrolled = false,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = spacing.screenHorizontal),
            contentAlignment = Alignment.Center,
        ) {
            ChremaEmptyState(
                iconRes = iconRes,
                title = title,
                description = stringResource(R.string.placeholder_coming_soon),
                size = ChremaEmptyStateSize.Compact,
                colors = ChremaEmptyStateDefaults.secondaryColors(),
                badgePolygons = ChremaEmptyStateDefaults.SecondaryPolygons,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
