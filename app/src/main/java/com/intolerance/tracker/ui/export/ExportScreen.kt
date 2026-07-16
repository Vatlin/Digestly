package com.intolerance.tracker.ui.export

import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.intolerance.tracker.R
import com.intolerance.tracker.data.repository.CsvExportResult
import com.intolerance.tracker.data.repository.ExportRepository
import com.intolerance.tracker.data.repository.ImportException
import com.intolerance.tracker.data.repository.ImportRepository
import com.intolerance.tracker.data.repository.ImportResult
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.AppTopBarBackButton
import com.intolerance.tracker.ui.common.DisclaimerBanner
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.common.UiState
import com.intolerance.tracker.ui.common.isLoading
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class ExportUiState(
    val action: UiState<Unit> = UiState.Content(Unit),
    val pendingImportUri: Uri? = null,
    val showReplaceConfirmDialog: Boolean = false,
    val importWarnings: List<String> = emptyList(),
    val showWarningsDialog: Boolean = false
)

@HiltViewModel
class ExportViewModel @Inject constructor(
    private val exportRepository: ExportRepository,
    private val importRepository: ImportRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(ExportUiState())
    val uiState = _uiState.asStateFlow()

    fun onImportFileSelected(uri: Uri) {
        _uiState.update { it.copy(pendingImportUri = uri, showReplaceConfirmDialog = true) }
    }

    fun dismissReplaceDialog() {
        _uiState.update { it.copy(pendingImportUri = null, showReplaceConfirmDialog = false) }
    }

    fun dismissWarningsDialog() {
        _uiState.update { it.copy(showWarningsDialog = false, importWarnings = emptyList()) }
    }

    fun exportCsv(
        onSuccess: (CsvExportResult) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(action = UiState.Loading) }
            runCatching { exportRepository.exportCsv() }
                .onSuccess { result ->
                    _uiState.update { it.copy(action = UiState.Content(Unit)) }
                    onSuccess(result)
                }
                .onFailure { error ->
                    _uiState.update { it.copy(action = UiState.Content(Unit)) }
                    onError(error.message ?: "Unknown error")
                }
        }
    }

    fun exportPdf(
        onSuccess: (java.io.File) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(action = UiState.Loading) }
            runCatching { exportRepository.exportPdf() }
                .onSuccess { file ->
                    _uiState.update { it.copy(action = UiState.Content(Unit)) }
                    onSuccess(file)
                }
                .onFailure { error ->
                    _uiState.update { it.copy(action = UiState.Content(Unit)) }
                    onError(error.message ?: "Unknown error")
                }
        }
    }

    fun confirmImport(
        onSuccess: (ImportResult) -> Unit,
        onError: (String) -> Unit
    ) {
        val uri = _uiState.value.pendingImportUri ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(action = UiState.Loading, showReplaceConfirmDialog = false) }
            runCatching {
                importRepository.importCsv(uri, replaceExisting = true)
            }.onSuccess { result ->
                _uiState.update {
                    it.copy(
                        action = UiState.Content(Unit),
                        pendingImportUri = null,
                        importWarnings = result.warnings,
                        showWarningsDialog = result.warnings.isNotEmpty()
                    )
                }
                onSuccess(result)
            }.onFailure { error ->
                _uiState.update {
                    it.copy(action = UiState.Content(Unit), pendingImportUri = null)
                }
                val message = when (error) {
                    is ImportException -> error.message ?: "Import failed"
                    else -> error.message ?: "Import failed"
                }
                onError(message)
            }
        }
    }
}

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
                                        context.getString(R.string.import_error, message)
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
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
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
                Button(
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
                                        context.getString(R.string.export_error, message)
                                    )
                                }
                            }
                        )
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.export_csv)) }
                Button(
                    onClick = {
                        importLauncher.launch(arrayOf("text/*", "text/csv", "application/csv"))
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                ) { Text(stringResource(R.string.import_csv)) }
                Button(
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
                                        context.getString(R.string.export_error, message)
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
