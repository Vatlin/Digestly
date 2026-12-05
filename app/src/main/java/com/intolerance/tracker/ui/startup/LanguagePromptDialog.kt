package com.intolerance.tracker.ui.startup

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.intolerance.tracker.R
import com.intolerance.tracker.data.preferences.AppLanguage

/** First launch only. Bilingual, since the user's language is not known yet. */
@Composable
fun LanguagePromptDialog(onSelect: (AppLanguage) -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.language_prompt_title)) },
        confirmButton = {
            TextButton(onClick = { onSelect(AppLanguage.FRENCH) }) {
                Text(stringResource(R.string.language_french))
            }
        },
        dismissButton = {
            TextButton(onClick = { onSelect(AppLanguage.ENGLISH) }) {
                Text(stringResource(R.string.language_english))
            }
        }
    )
}
