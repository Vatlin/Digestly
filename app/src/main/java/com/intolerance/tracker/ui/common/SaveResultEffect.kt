package com.intolerance.tracker.ui.common

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.stringResource
import com.intolerance.tracker.R

/**
 * Reacts to the outcome of a form save: navigates once when [saved] turns true, and shows a
 * snackbar when [saveFailed] does. Navigation lives here, in the screen's composition, so a save
 * that finishes after the activity was recreated still pops the current back stack.
 */
@Composable
fun SaveResultEffect(
    saved: Boolean,
    saveFailed: Boolean,
    snackbarHostState: SnackbarHostState,
    onSaved: () -> Unit,
    onFailureShown: () -> Unit
) {
    val message = stringResource(R.string.save_failed)
    LaunchedEffect(saved) {
        if (saved) onSaved()
    }
    LaunchedEffect(saveFailed) {
        if (saveFailed) {
            snackbarHostState.showSnackbar(message)
            onFailureShown()
        }
    }
}
