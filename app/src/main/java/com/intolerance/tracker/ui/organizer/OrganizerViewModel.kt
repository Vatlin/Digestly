package com.intolerance.tracker.ui.organizer

import androidx.compose.runtime.Immutable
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
data class IngredientBrowserState(
    val query: String = "",
    val results: List<IngredientEntity> = emptyList(),
    val filterLevel: String? = null,
    val filterCategory: String? = null,
    val lowFodmapOnly: Boolean = false
)

@HiltViewModel
class IngredientBrowserViewModel @Inject constructor(
    private val ingredientRepository: IngredientRepository
) : ViewModel() {
    private val _state = MutableStateFlow(IngredientBrowserState())
    val state = _state.asStateFlow()

    init { search("") }

    fun search(query: String) {
        _state.update { it.copy(query = query) }
        viewModelScope.launch {
            val current = _state.value
            val results = if (current.filterLevel != null) {
                ingredientRepository.getByFodmapLevel(current.filterLevel!!)
                    .filter { matchesFilters(it, current) }
                    .filter { it.name.contains(query, ignoreCase = true) }
            } else {
                ingredientRepository.searchFiltered(
                    query = query,
                    category = current.filterCategory,
                    lowOnly = current.lowFodmapOnly,
                    limit = 100
                )
            }
            _state.update { it.copy(results = results) }
        }
    }

    private fun matchesFilters(ingredient: IngredientEntity, state: IngredientBrowserState): Boolean {
        if (state.filterCategory != null && ingredient.category != state.filterCategory) return false
        if (state.lowFodmapOnly && ingredient.fodmapLevel != "LOW") return false
        return true
    }

    fun setFilter(level: String?) {
        _state.update { it.copy(filterLevel = level) }
        search(_state.value.query)
    }

    fun setCategory(category: String?) {
        _state.update { it.copy(filterCategory = category) }
        search(_state.value.query)
    }

    fun setLowFodmapOnly(enabled: Boolean) {
        _state.update { it.copy(lowFodmapOnly = enabled) }
        search(_state.value.query)
    }

    fun refresh() {
        search(_state.value.query)
    }

    fun toggleFavorite(ingredient: IngredientEntity) {
        viewModelScope.launch {
            ingredientRepository.toggleFavorite(ingredient.id, !ingredient.isFavorite)
            search(_state.value.query)
        }
    }
}
