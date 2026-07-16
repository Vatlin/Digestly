package com.intolerance.tracker.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.R

/**
 * Standard screen state wrapper. Feature ViewModels should expose `StateFlow<UiState<T>>`
 * (or embed [UiState] inside a feature-specific state when only part of the screen loads).
 */
@Immutable
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>

    data class Content<T>(val value: T) : UiState<T>

    data class Error(val message: String) : UiState<Nothing>
}

val <T> UiState<T>.isLoading: Boolean
    get() = this is UiState.Loading

val <T> UiState<T>.contentOrNull: T?
    get() = (this as? UiState.Content)?.value

inline fun <T, R> UiState<T>.map(transform: (T) -> R): UiState<R> = when (this) {
    UiState.Loading -> UiState.Loading
    is UiState.Error -> UiState.Error(message)
    is UiState.Content -> UiState.Content(transform(value))
}

@Composable
fun <T> UiStateContent(
    state: UiState<T>,
    modifier: Modifier = Modifier,
    loading: @Composable (Modifier) -> Unit = { DefaultLoadingContent(it) },
    error: @Composable (String, Modifier) -> Unit = { message, contentModifier ->
        DefaultErrorContent(message = message, modifier = contentModifier)
    },
    content: @Composable (T, Modifier) -> Unit
) {
    when (state) {
        UiState.Loading -> loading(modifier)
        is UiState.Error -> error(state.message, modifier)
        is UiState.Content -> content(state.value, modifier)
    }
}

@Composable
fun DefaultLoadingContent(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

@Composable
fun DefaultErrorContent(
    message: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message.ifBlank { stringResource(R.string.error_generic) },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(16.dp)
        )
    }
}
