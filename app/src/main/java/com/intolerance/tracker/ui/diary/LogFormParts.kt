package com.intolerance.tracker.ui.diary

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.intolerance.tracker.R
import com.intolerance.tracker.ui.theme.Spacing

/** Notes stay out of the way until asked for (or already filled in). */
@Composable
internal fun CollapsibleNotes(
    notes: String,
    onNotesChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(notes.isNotBlank()) }
    Column(modifier = modifier) {
        if (!expanded) {
            TextButton(onClick = { expanded = true }) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(Spacing.l))
                Text(
                    text = stringResource(R.string.add_a_note),
                    modifier = Modifier.padding(start = Spacing.xs)
                )
            }
        }
        AnimatedVisibility(visible = expanded) {
            OutlinedTextField(
                value = notes,
                onValueChange = onNotesChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.notes_optional)) },
                maxLines = 3,
                textStyle = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
internal fun DiscardDuplicateButton(onConfirm: () -> Unit) {
    var showDialog by remember { mutableStateOf(false) }
    TextButton(onClick = { showDialog = true }) {
        Text(stringResource(R.string.discard_copy_action), color = MaterialTheme.colorScheme.error)
    }
    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(stringResource(R.string.discard_copy_title)) },
            text = { Text(stringResource(R.string.discard_copy_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDialog = false
                        onConfirm()
                    }
                ) {
                    Text(stringResource(R.string.discard_copy_action), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
