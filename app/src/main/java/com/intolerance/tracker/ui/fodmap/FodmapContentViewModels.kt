package com.intolerance.tracker.ui.fodmap

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.intolerance.tracker.data.local.entity.IngredientEntity
import com.intolerance.tracker.data.model.FoodChartItem
import com.intolerance.tracker.data.repository.FodmapRepository
import com.intolerance.tracker.data.repository.IngredientRepository
import com.intolerance.tracker.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FodmapEducationViewModel @Inject constructor(
    private val fodmapRepository: FodmapRepository
) : ViewModel() {
    private val _state = MutableStateFlow<UiState<List<Pair<String, String>>>>(UiState.Loading)
    val state = _state.asStateFlow()

    init {
        load()
    }

    fun retry() {
        _state.value = UiState.Loading
        load()
    }

    private fun load() {
        viewModelScope.launch {
            runCatching { fodmapRepository.loadEducationArticles() }
                .onSuccess { articles -> _state.value = UiState.Content(articles) }
                .onFailure { error -> _state.value = UiState.Error(error.message.orEmpty()) }
        }
    }
}

@HiltViewModel
class FodmapFoodChartViewModel @Inject constructor(
    private val fodmapRepository: FodmapRepository,
    private val ingredientRepository: IngredientRepository
) : ViewModel() {
    private val _state = MutableStateFlow<UiState<List<ResolvedFoodChartCategory>>>(UiState.Loading)
    val state = _state.asStateFlow()

    init {
        load()
    }

    fun retry() {
        _state.value = UiState.Loading
        load()
    }

    private fun load() {
        viewModelScope.launch {
            runCatching { loadResolvedFoodChart() }
                .onSuccess { categories -> _state.value = UiState.Content(categories) }
                .onFailure { error -> _state.value = UiState.Error(error.message.orEmpty()) }
        }
    }

    private suspend fun loadResolvedFoodChart(): List<ResolvedFoodChartCategory> {
        val categories = fodmapRepository.loadFoodChart()
        val externalIds = categories
            .flatMap { it.eatFreely + it.avoid }
            .map { it.ingredientId }
            .distinct()

        val entitiesByExternalId = ingredientRepository
            .getByExternalIds(externalIds)
            .associateBy { it.externalId }

        return categories.map { category ->
            ResolvedFoodChartCategory(
                id = category.id,
                label = category.label,
                emoji = category.emoji,
                eatFreely = category.eatFreely.map { resolveItem(it, entitiesByExternalId) },
                avoid = category.avoid.map { resolveItem(it, entitiesByExternalId) }
            )
        }
    }

    private fun resolveItem(
        item: FoodChartItem,
        entitiesByExternalId: Map<String, IngredientEntity>
    ): ResolvedFoodChartItem {
        val entity = entitiesByExternalId[item.ingredientId]
        return ResolvedFoodChartItem(
            ingredientId = item.ingredientId,
            displayName = item.label ?: entity?.name ?: formatIngredientId(item.ingredientId),
            isLinked = entity != null,
            fodmapLevel = entity?.fodmapLevel
        )
    }

    private fun formatIngredientId(id: String): String =
        id.replace('_', ' ').replaceFirstChar { it.uppercase() }
}
