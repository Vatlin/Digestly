package com.intolerance.tracker.ui.export

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.intolerance.tracker.ui.common.AppButton

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.AppTopBarBackButton
import com.intolerance.tracker.ui.common.DisclaimerBanner
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.common.isLoading
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportScreen(
    onBack: () -> Unit,
    viewModel: ExportViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val isBusy = uiState.action.isLoading

    val shareExportTitle = stringResource(R.string.share_export)

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.onImportFileSelected(it) }
    }

    fun shareFile(file: java.io.File, mime: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, shareExportTitle))
    }

    if (uiState.showReplaceConfirmDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissReplaceDialog() },
            title = { Text(stringResource(R.string.import_csv_warning_title)) },
            text = { Text(stringResource(R.string.import_csv_warning_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.confirmImport(
                            onSuccess = { result ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        context.getString(
                                            R.string.import_success,
                                            result.mealsImported,
                                            result.outcomesImported
                                        )
                                    )
                                }
                            },
                            onError = { message ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        context.getString(
                                            R.string.import_error,
                                            message.ifBlank { context.getString(R.string.import_failed_generic) }
                                        )
                                    )
                                }
                            }
                        )
                    }
                ) { Text(stringResource(R.string.import_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissReplaceDialog() }) {
                    Text(stringResource(R.string.import_cancel))
                }
            }
        )
    }

    if (uiState.showWarningsDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissWarningsDialog() },
            title = { Text(stringResource(R.string.import_warnings_title)) },
            text = {
                Text(uiState.importWarnings.joinToString("\n"))
            },
            confirmButton = {
                TextButton(onClick = { viewModel.dismissWarningsDialog() }) {
                    Text(stringResource(R.string.ok))
                }
            }
        )
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.export_title),
                navigationIcon = { AppTopBarBackButton(onClick = onBack) }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DisclaimerBanner(stringResource(R.string.export_disclaimer))
            InfoCard(title = stringResource(R.string.export_data_title)) {
                Text(
                    stringResource(R.string.export_data_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.padding(vertical = 8.dp))
                }
                AppButton(
                    onClick = {
                        viewModel.exportCsv(
                            onSuccess = { result ->
                                scope.launch {
                                    shareFile(result.file, "text/csv")
                                    snackbarHostState.showSnackbar(
                                        context.getString(
                                            R.string.export_success,
                                            result.mealsExported,
                                            result.outcomesExported
                                        )
                                    )
                                }
                            },
                            onError = { message ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        context.getString(
                                            R.string.export_error,
                                            message.ifBlank { context.getString(R.string.unknown_error) }
                                        )
                                    )
                                }
                            }
                        )
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.export_csv)) }
                AppButton(
                    onClick = {
                        importLauncher.launch(arrayOf("text/*", "text/csv", "application/csv"))
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                ) { Text(stringResource(R.string.import_csv)) }
                AppButton(
                    onClick = {
                        viewModel.exportPdf(
                            onSuccess = { file ->
                                scope.launch {
                                    shareFile(file, "application/pdf")
                                }
                            },
                            onError = { message ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        context.getString(
                                            R.string.export_error,
                                            message.ifBlank { context.getString(R.string.unknown_error) }
                                        )
                                    )
                                }
                            }
                        )
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                ) { Text(stringResource(R.string.export_pdf)) }
            }
        }
    }
}
