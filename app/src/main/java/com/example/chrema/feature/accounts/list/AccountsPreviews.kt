package com.example.chrema.feature.accounts.list

import android.content.res.Configuration
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.AccountGroup
import com.example.chrema.data.repository.AccountGroupSection
import com.example.chrema.ui.theme.ChremaTheme
import java.math.BigDecimal

@Preview(name = "Populated - Light", showBackground = true)
@Preview(
    name = "Populated - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AccountsScreenPopulatedPreview() {
    ChremaTheme {
        Surface {
            AccountsScreen(
                uiState = AccountsUiState(
                    isLoading = false,
                    totalBalance = BigDecimal("15250.50"),
                    ungroupedAccounts = listOf(
                        Account(
                            id = 10,
                            groupId = null,
                            name = "Emergency Stash",
                            description = "Standalone reserve",
                            balance = BigDecimal("500.00"),
                        ),
                    ),
                    groups = listOf(
                        AccountGroupSection(
                            group = AccountGroup(id = 1, name = "Bank"),
                            accounts = listOf(
                                Account(
                                    id = 1,
                                    groupId = 1,
                                    name = "Main Checking",
                                    description = "Primary salary account",
                                    balance = BigDecimal("5250.50"),
                                ),
                                Account(
                                    id = 2,
                                    groupId = 1,
                                    name = "High-Yield Savings",
                                    description = "",
                                    balance = BigDecimal("9200.00"),
                                ),
                            ),
                            totalBalance = BigDecimal("14450.50"),
                        ),
                        AccountGroupSection(
                            group = AccountGroup(id = 2, name = "Cash"),
                            accounts = listOf(
                                Account(
                                    id = 3,
                                    groupId = 2,
                                    name = "Wallet",
                                    description = "Daily spending cash",
                                    balance = BigDecimal("300.00"),
                                ),
                            ),
                            totalBalance = BigDecimal("300.00"),
                        ),
                    ),
                ),
                onAddAccount = {},
                onAccountClick = {},
                onManageGroups = {},
            )
        }
    }
}

@Preview(name = "Empty - Light", showBackground = true)
@Preview(
    name = "Empty - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AccountsScreenEmptyPreview() {
    ChremaTheme {
        Surface {
            AccountsScreen(
                uiState = AccountsUiState(isLoading = false),
                onAddAccount = {},
                onAccountClick = {},
                onManageGroups = {},
            )
        }
    }
}
