package com.example.chrema.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember

@Composable
fun LazyListState.rememberIsScrolledState(): State<Boolean> = remember(this) {
    derivedStateOf {
        (firstVisibleItemIndex > 0) || (firstVisibleItemScrollOffset > 0)
    }
}

@Composable
fun ScrollState.rememberIsScrolledState(): State<Boolean> = remember(this) {
    derivedStateOf { value > 0 }
}
