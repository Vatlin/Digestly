package com.intolerance.tracker.ui.export

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.intolerance.tracker.data.repository.CsvExportResult
import com.intolerance.tracker.data.repository.ExportRepository
import com.intolerance.tracker.data.repository.ImportRepository
import com.intolerance.tracker.data.repository.ImportResult
import com.intolerance.tracker.ui.common.UiState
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
                    onError(error.message.orEmpty())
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
                    onError(error.message.orEmpty())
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
                onError(error.message.orEmpty())
            }
        }
    }
}
