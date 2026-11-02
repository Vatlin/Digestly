package com.intolerance.tracker.ui.organizer

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.intolerance.tracker.data.repository.IngredientRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class AddCustomIngredientState(
    val name: String = "",
    val category: String? = null,
    val fodmapLevel: String? = null,
    val isSaving: Boolean = false
) {
    val canSave: Boolean get() =
        name.isNotBlank() && category != null && fodmapLevel != null && !isSaving
}

@HiltViewModel
class AddCustomIngredientViewModel @Inject constructor(
    private val ingredientRepository: IngredientRepository
) : ViewModel() {
    private val _state = MutableStateFlow(AddCustomIngredientState())
    val state = _state.asStateFlow()

    fun setName(name: String) {
        _state.update { it.copy(name = name) }
    }

    fun setCategory(category: String) {
        _state.update { it.copy(category = category) }
    }

    fun setFodmapLevel(level: String) {
        _state.update { it.copy(fodmapLevel = level) }
    }

    fun save(onDone: () -> Unit) {
        val current = _state.value
        if (!current.canSave) return
        val category = current.category ?: return
        val fodmapLevel = current.fodmapLevel ?: return

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true) }
            ingredientRepository.addCustomIngredient(
                name = current.name,
                category = category,
                fodmapLevel = fodmapLevel
            )
            onDone()
        }
    }
}
