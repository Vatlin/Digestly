package com.intolerance.tracker.ui.organizer

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.intolerance.tracker.data.local.entity.IngredientEntity
import com.intolerance.tracker.data.repository.IngredientRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class IngredientDetailState(
    val isLoading: Boolean = true,
    val ingredient: IngredientEntity? = null
)

@HiltViewModel
class IngredientDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val ingredientRepository: IngredientRepository
) : ViewModel() {
    private val externalId: String = savedStateHandle.get<String>("externalId").orEmpty()

    private val _state = MutableStateFlow(IngredientDetailState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val ingredient = ingredientRepository.getByExternalId(externalId)
            _state.update { it.copy(isLoading = false, ingredient = ingredient) }
        }
    }

    fun toggleFavorite() {
        val current = _state.value.ingredient ?: return
        viewModelScope.launch {
            ingredientRepository.toggleFavorite(current.id, !current.isFavorite)
            _state.update {
                it.copy(ingredient = current.copy(isFavorite = !current.isFavorite))
            }
        }
    }
}
