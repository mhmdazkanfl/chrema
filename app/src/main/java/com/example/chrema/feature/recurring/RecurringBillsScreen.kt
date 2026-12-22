package com.example.chrema.feature.recurring

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.chrema.R
import com.example.chrema.navigation.RecurringBillsNavKey
import com.example.chrema.ui.theme.ChremaTheme

fun EntryProviderScope<NavKey>.recurringBillsEntry() {
    entry<RecurringBillsNavKey> {
        RecurringBillsScreen()
    }
}

@Composable
fun RecurringBillsScreen(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.nav_recurring_bills),
            style = MaterialTheme.typography.headlineMediumEmphasized,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RecurringBillsScreenPreview() {
    ChremaTheme {
        Surface {
            RecurringBillsScreen()
        }
    }
}
