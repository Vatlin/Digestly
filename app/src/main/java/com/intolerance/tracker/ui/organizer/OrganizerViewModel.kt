package com.intolerance.tracker.ui.organizer

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.intolerance.tracker.data.local.entity.IngredientEntity
import com.intolerance.tracker.data.repository.IngredientRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class IngredientBrowserState(
    val query: String = "",
    val results: List<IngredientEntity> = emptyList(),
    /** Empty means every level. */
    val filterLevels: Set<String> = emptySet(),
    val filterCategory: String? = null,
    val favoritesOnly: Boolean = false,
    /** True until the first search finishes, so "loading" is not mistaken for "no results". */
    val isLoading: Boolean = true,
    val hasError: Boolean = false
)

@HiltViewModel
class IngredientBrowserViewModel @Inject constructor(
    private val ingredientRepository: IngredientRepository
) : ViewModel() {
    private val _state = MutableStateFlow(IngredientBrowserState())
    val state = _state.asStateFlow()

    private var searchJob: Job? = null

    init { runSearch(debounce = false) }

    /** Called on every keystroke; results of the previous query stay visible while typing. */
    fun search(query: String) {
        _state.update { it.copy(query = query) }
        runSearch(debounce = true)
    }

    private fun runSearch(debounce: Boolean) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (debounce) delay(SEARCH_DEBOUNCE_MS)
            val current = _state.value
            runCatching {
                ingredientRepository.searchFilteredAll(query = current.query, category = current.filterCategory)
                    .filter { matchesChips(it, current) }
            }.onSuccess { results ->
                _state.update { it.copy(results = results, isLoading = false, hasError = false) }
            }.onFailure { error ->
                if (error is CancellationException) throw error
                _state.update { it.copy(isLoading = false, hasError = true) }
            }
        }
    }

    private fun matchesChips(ingredient: IngredientEntity, state: IngredientBrowserState): Boolean {
        if (state.filterLevels.isNotEmpty() && ingredient.fodmapLevel !in state.filterLevels) return false
        return !state.favoritesOnly || ingredient.isFavorite
    }

    fun toggleLevel(level: String) {
        _state.update {
            val levels = if (level in it.filterLevels) it.filterLevels - level else it.filterLevels + level
            it.copy(filterLevels = levels)
        }
        runSearch(debounce = false)
    }

    fun toggleFavoritesOnly() {
        _state.update { it.copy(favoritesOnly = !it.favoritesOnly) }
        runSearch(debounce = false)
    }

    fun setCategory(category: String?) {
        _state.update { it.copy(filterCategory = category) }
        runSearch(debounce = false)
    }

    fun refresh() {
        runSearch(debounce = false)
    }

    fun toggleFavorite(ingredient: IngredientEntity) {
        viewModelScope.launch {
            ingredientRepository.toggleFavorite(ingredient.id, !ingredient.isFavorite)
            runSearch(debounce = false)
        }
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 250L
    }
}
