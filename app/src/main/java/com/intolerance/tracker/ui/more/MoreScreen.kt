package com.intolerance.tracker.ui.more

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.data.preferences.AppLanguage
import com.intolerance.tracker.data.preferences.ThemeMode
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.locale.AppLocaleState
import com.intolerance.tracker.ui.locale.LocaleViewModel
import com.intolerance.tracker.ui.theme.AppliedThemeState
import com.intolerance.tracker.ui.theme.ThemeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreScreen(
    onSettings: () -> Unit,
    onExport: () -> Unit,
    viewModel: MoreViewModel = hiltViewModel(),
    themeViewModel: ThemeViewModel = hiltViewModel(),
    localeViewModel: LocaleViewModel = hiltViewModel()
) {
    var showClearDiaryDialog by rememberSaveable { mutableStateOf(false) }
    var diaryClearedMessage by rememberSaveable { mutableStateOf(false) }
    var showContactSheet by rememberSaveable { mutableStateOf(false) }
    val themeMode by themeViewModel.themeMode.collectAsStateWithLifecycle(
        initialValue = AppliedThemeState.mode
    )
    val appLanguage by localeViewModel.appLanguage.collectAsStateWithLifecycle(
        initialValue = AppLocaleState.language
    )

    if (showContactSheet) {
        ContactSheet(onDismiss = { showContactSheet = false })
    }

    if (showClearDiaryDialog) {
        AlertDialog(
            onDismissRequest = { showClearDiaryDialog = false },
            title = { Text(stringResource(R.string.clear_diary_dialog_title)) },
            text = {
                Text(stringResource(R.string.clear_diary_dialog_body))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDiaryDialog = false
                        viewModel.clearAllDiary { diaryClearedMessage = true }
                    }
                ) {
                    Text(stringResource(R.string.clear_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDiaryDialog = false }) {
                    Text(stringResource(R.string.clear_dismiss))
                }
            }
        )
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.more_title),
                primaryStyle = true,
                actions = {
                    IconButton(onClick = { showContactSheet = true }) {
                        Icon(
                            imageVector = Icons.Default.MailOutline,
                            contentDescription = stringResource(R.string.contact_cd),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InfoCard(title = stringResource(R.string.appearance_title)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = themeMode == mode,
                            onClick = { themeViewModel.setThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = ThemeMode.entries.size
                            ),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                activeContentColor = MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            Text(LocalizedLabels.themeMode(mode))
                        }
                    }
                }
            }
            InfoCard(title = stringResource(R.string.language_title)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    AppLanguage.entries.forEachIndexed { index, language ->
                        SegmentedButton(
                            selected = appLanguage == language,
                            onClick = { localeViewModel.setLanguage(language) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = AppLanguage.entries.size
                            ),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                activeContentColor = MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            Text(
                                when (language) {
                                    AppLanguage.ENGLISH -> stringResource(R.string.language_english)
                                    AppLanguage.FRENCH -> stringResource(R.string.language_french)
                                }
                            )
                        }
                    }
                }
            }
            InfoCard(title = stringResource(R.string.analysis_settings_title), modifier = Modifier.clickable(onClick = onSettings)) {
                Text(stringResource(R.string.analysis_settings_subtitle))
            }
            InfoCard(title = stringResource(R.string.export_data_title), modifier = Modifier.clickable(onClick = onExport)) {
                Text(stringResource(R.string.export_data_subtitle))
            }
            InfoCard(
                title = stringResource(R.string.clear_diary_title),
                modifier = Modifier.clickable { showClearDiaryDialog = true }
            ) {
                Text(stringResource(R.string.clear_diary_subtitle))
            }
            if (diaryClearedMessage) {
                Text(
                    stringResource(R.string.diary_cleared),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                stringResource(R.string.privacy_note),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
