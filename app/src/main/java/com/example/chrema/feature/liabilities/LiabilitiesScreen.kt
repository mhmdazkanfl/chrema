package com.example.chrema.feature.liabilities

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
import com.example.chrema.navigation.LiabilitiesNavKey
import com.example.chrema.ui.theme.ChremaTheme

fun EntryProviderScope<NavKey>.liabilitiesEntry() {
    entry<LiabilitiesNavKey> {
        LiabilitiesScreen()
    }
}

@Composable
fun LiabilitiesScreen(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.nav_liabilities),
            style = MaterialTheme.typography.headlineMediumEmphasized,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LiabilitiesScreenPreview() {
    ChremaTheme {
        Surface {
            LiabilitiesScreen()
        }
    }
}
