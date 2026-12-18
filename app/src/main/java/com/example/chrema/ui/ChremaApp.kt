package com.example.chrema.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarArrangement
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.example.chrema.feature.accounts.accountsEntry
import com.example.chrema.feature.dashboard.dashboardEntry
import com.example.chrema.feature.settings.settingsEntry
import com.example.chrema.feature.transactions.transactionsEntry
import com.example.chrema.navigation.DashboardNavKey
import com.example.chrema.navigation.Navigator
import com.example.chrema.navigation.TOP_LEVEL_NAV_KEYS
import com.example.chrema.navigation.TopLevelDestination
import com.example.chrema.navigation.rememberNavigationState
import com.example.chrema.ui.theme.ChremaTheme

@Composable
fun ChremaApp(modifier: Modifier = Modifier) {
    val navigationState = rememberNavigationState(
        startRoute = DashboardNavKey,
        topLevelRoutes = TOP_LEVEL_NAV_KEYS,
    )
    val navigator = remember(navigationState) { Navigator(navigationState) }

    val entryProvider = remember {
        entryProvider {
            dashboardEntry()
            transactionsEntry()
            accountsEntry()
            settingsEntry()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            ChremaNavigationBar(
                selectedDestination = navigationState.topLevelRoute,
                onSelectDestination = { destination ->
                    navigator.navigate(destination.navKey)
                },
            )
        },
    ) { innerPadding ->
        NavDisplay(
            entries = navigationState.toDecoratedEntries(entryProvider),
            onBack = navigator::goBack,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        )
    }
}

@Composable
private fun ChremaNavigationBar(
    selectedDestination: NavKey,
    onSelectDestination: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    ShortNavigationBar(
        modifier = modifier,
        arrangement = ShortNavigationBarArrangement.EqualWeight,
    ) {
        TopLevelDestination.entries.forEach { destination ->
            val isSelected = selectedDestination == destination.navKey
            val label = stringResource(destination.labelRes)
            val iconRes = if (isSelected) {
                destination.selectedIconRes
            } else {
                destination.unselectedIconRes
            }

            ShortNavigationBarItem(
                selected = isSelected,
                onClick = { onSelectDestination(destination) },
                icon = {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = label,
                    )
                },
                label = { Text(text = label) },
            )
        }
    }
}

@Preview(name = "Light", showSystemUi = true)
@Preview(
    name = "Dark",
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ChremaAppPreview() {
    ChremaTheme {
        ChremaApp()
    }
}
