package com.example.chrema.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.chrema.R
import com.example.chrema.ui.ChremaEmptyState
import com.example.chrema.ui.ChremaEmptyStateAction
import com.example.chrema.ui.ChremaEmptyStateActionStyle
import com.example.chrema.ui.ChremaEmptyStateDefaults
import com.example.chrema.ui.ChremaEmptyStateSize
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults

@Preview(name = "Standard Primary - Light", showBackground = true)
@Preview(
    name = "Standard Primary - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ChremaEmptyStatePrimaryPreview() {
    ChremaTheme {
        Surface {
            ChremaEmptyState(
                iconRes = R.drawable.ic_transactions_outlined,
                title = "No transactions yet",
                description = "Log your expenses, income, and transfers to see where your money goes in real time.",
                primaryAction = ChremaEmptyStateAction(
                    label = "Add transaction",
                    onClick = {},
                    iconRes = R.drawable.ic_add,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(ChremaThemeDefaults.spacing.screenHorizontal),
            )
        }
    }
}

@Preview(name = "Compact Filtered - Light", showBackground = true)
@Preview(
    name = "Compact Filtered - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ChremaEmptyStateCompactPreview() {
    ChremaTheme {
        Surface {
            ChremaEmptyState(
                iconRes = R.drawable.ic_search,
                title = "No matching transactions",
                description = "No transactions match your current period or filters.",
                primaryAction = ChremaEmptyStateAction(
                    label = "Reset filters",
                    onClick = {},
                ),
                secondaryAction = ChremaEmptyStateAction(
                    label = "View all time",
                    onClick = {},
                ),
                size = ChremaEmptyStateSize.Compact,
                colors = ChremaEmptyStateDefaults.tertiaryColors(),
                badgePolygons = ChremaEmptyStateDefaults.TertiaryPolygons,
                primaryActionStyle = ChremaEmptyStateActionStyle.Tonal,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(ChremaThemeDefaults.spacing.screenHorizontal),
            )
        }
    }
}
