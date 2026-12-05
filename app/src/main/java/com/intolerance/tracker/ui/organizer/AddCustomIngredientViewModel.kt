package com.intolerance.tracker.ui.organizer

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.intolerance.tracker.data.repository.IngredientRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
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
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    /** External id of the ingredient just saved, set together with [saved]. */
    val savedExternalId: String? = null,
    val saveFailed: Boolean = false,
    /** True when the form edits an existing custom ingredient instead of creating one. */
    val isEditing: Boolean = false,
    /** False until the edited ingredient has filled the form. */
    val isLoaded: Boolean = true
) {
    val canSave: Boolean get() =
        isLoaded && name.isNotBlank() && category != null && fodmapLevel != null && !isSaving && !saved
}

@HiltViewModel
class AddCustomIngredientViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val ingredientRepository: IngredientRepository
) : ViewModel() {
    private val editedExternalId: String? = savedStateHandle.get<String>(KEY_EXTERNAL_ID)

    // The form survives process death: it is restored from the saved-state handle.
    private val _state = MutableStateFlow(
        AddCustomIngredientState(
            name = savedStateHandle.get<String>(KEY_NAME).orEmpty(),
            category = savedStateHandle.get<String>(KEY_CATEGORY),
            fodmapLevel = savedStateHandle.get<String>(KEY_LEVEL),
            isEditing = editedExternalId != null,
            isLoaded = editedExternalId == null || savedStateHandle.contains(KEY_NAME)
        )
    )
    val state = _state.asStateFlow()

    init {
        val externalId = editedExternalId
        if (externalId != null && !_state.value.isLoaded) loadEdited(externalId)
    }

    private fun loadEdited(externalId: String) {
        viewModelScope.launch {
            val ingredient = ingredientRepository.getByExternalId(externalId) ?: return@launch
            setName(ingredient.name)
            setCategory(ingredient.category)
            setFodmapLevel(ingredient.fodmapLevel)
            _state.update { it.copy(isLoaded = true) }
        }
    }

    fun setName(name: String) {
        savedStateHandle[KEY_NAME] = name
        _state.update { it.copy(name = name) }
    }

    fun setCategory(category: String) {
        savedStateHandle[KEY_CATEGORY] = category
        _state.update { it.copy(category = category) }
    }

    fun setFodmapLevel(level: String) {
        savedStateHandle[KEY_LEVEL] = level
        _state.update { it.copy(fodmapLevel = level) }
    }

    fun save() {
        val current = _state.value
        if (!current.canSave) return
        val category = current.category ?: return
        val fodmapLevel = current.fodmapLevel ?: return

        _state.update { it.copy(isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            try {
                val externalId = editedExternalId?.also {
                    ingredientRepository.updateCustomIngredient(it, current.name, category, fodmapLevel)
                } ?: ingredientRepository.addCustomIngredient(current.name, category, fodmapLevel)
                _state.update { it.copy(isSaving = false, saved = true, savedExternalId = externalId) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.update { it.copy(isSaving = false, saveFailed = true) }
            }
        }
    }

    fun saveFailureShown() = _state.update { it.copy(saveFailed = false) }

    private companion object {
        /** Navigation argument, present only when editing. */
        const val KEY_EXTERNAL_ID = "externalId"
        const val KEY_NAME = "draft_ingredient_name"
        const val KEY_CATEGORY = "draft_ingredient_category"
        const val KEY_LEVEL = "draft_ingredient_level"
    }
}
