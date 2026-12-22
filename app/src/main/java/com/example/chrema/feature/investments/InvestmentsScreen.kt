package com.example.chrema.feature.investments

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
import com.example.chrema.navigation.InvestmentsNavKey
import com.example.chrema.ui.theme.ChremaTheme

fun EntryProviderScope<NavKey>.investmentsEntry() {
    entry<InvestmentsNavKey> {
        InvestmentsScreen()
    }
}

@Composable
fun InvestmentsScreen(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.nav_investments),
            style = MaterialTheme.typography.headlineMediumEmphasized,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun InvestmentsScreenPreview() {
    ChremaTheme {
        Surface {
            InvestmentsScreen()
        }
    }
}
