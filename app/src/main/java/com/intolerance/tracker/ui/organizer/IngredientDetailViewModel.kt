package com.intolerance.tracker.ui.organizer

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.intolerance.tracker.data.local.entity.IngredientEntity
import com.intolerance.tracker.data.repository.IngredientRepository
import com.intolerance.tracker.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class IngredientDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val ingredientRepository: IngredientRepository
) : ViewModel() {
    private val externalId: String = savedStateHandle.get<String>("externalId").orEmpty()

    private val _state = MutableStateFlow<UiState<IngredientEntity>>(UiState.Loading)
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val ingredient = ingredientRepository.getByExternalId(externalId)
            _state.value = when (ingredient) {
                null -> UiState.Error(NOT_FOUND_MESSAGE_KEY)
                else -> UiState.Content(ingredient)
            }
        }
    }

    fun toggleFavorite() {
        val ingredient = (_state.value as? UiState.Content)?.value ?: return
        viewModelScope.launch {
            ingredientRepository.toggleFavorite(ingredient.id, !ingredient.isFavorite)
            _state.update { current ->
                when (current) {
                    is UiState.Content -> UiState.Content(
                        ingredient.copy(isFavorite = !ingredient.isFavorite)
                    )
                    else -> current
                }
            }
        }
    }

    companion object {
        const val NOT_FOUND_MESSAGE_KEY = "ingredient_not_found"
    }
}
