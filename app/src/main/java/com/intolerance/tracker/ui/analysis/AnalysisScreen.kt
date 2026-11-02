package com.intolerance.tracker.ui.analysis

import com.intolerance.tracker.ui.common.AppFilterChip

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.domain.analysis.EvidenceLevel
import com.intolerance.tracker.domain.analysis.OutcomeAnalysisType
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.DefaultErrorContent
import com.intolerance.tracker.ui.common.EmptyState
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.common.UiState
import com.intolerance.tracker.ui.common.contentOrNull
import com.intolerance.tracker.ui.theme.Spacing

private const val HIGHLIGHT_COUNT = 3
private const val MAX_LISTED = 20

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisScreen(
    onSuspectClick: (Long, OutcomeAnalysisType) -> Unit,
    viewModel: AnalysisViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showHelp by remember { mutableStateOf(false) }
    val query = state.searchQuery.trim()
    val analysisData = state.data.contentOrNull
    val suspects = analysisData?.suspects.orEmpty().filter {
        query.isBlank() || it.ingredientName.contains(query, ignoreCase = true)
    }
    val pairSuspects = analysisData?.pairSuspects.orEmpty().filter {
        query.isBlank() || it.displayName.contains(query, ignoreCase = true)
    }
    val highlights = suspects
        .filter { it.stats.evidence == EvidenceLevel.STRONG || it.stats.evidence == EvidenceLevel.EMERGING }
        .take(HIGHLIGHT_COUNT)
    val highlightIds = highlights.map { it.ingredientId }.toSet()
    val others = suspects.filter { it.ingredientId !in highlightIds }.take(MAX_LISTED)

    if (showHelp) {
        HowItWorksSheet(onDismiss = { showHelp = false })
    }

    Scaffold(
        topBar = {
            AppTopBar(title = stringResource(R.string.analysis_title), primaryStyle = true)
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.m)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    OutcomeAnalysisType.entries.forEach { type ->
                        AppFilterChip(
                            selected = state.outcomeType == type,
                            onClick = { viewModel.setOutcomeType(type) },
                            label = { Text(LocalizedLabels.outcomeAnalysisType(type)) }
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.analysis_headline),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { heading() }
                    )
                    TextButton(onClick = { showHelp = true }) {
                        Text(stringResource(R.string.how_it_works_action))
                    }
                }
            }

            item {
                AnalysisFilters(
                    sortMode = state.sortMode,
                    onSortChange = viewModel::setSortMode,
                    query = state.searchQuery,
                    onQueryChange = viewModel::setSearchQuery
                )
            }

            when (val dataState = state.data) {
                UiState.Loading -> item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(Spacing.xl),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> item {
                    DefaultErrorContent(message = "", onRetry = viewModel::refresh)
                }
                is UiState.Content -> if (suspects.isEmpty()) {
                    item {
                        EmptyState(
                            icon = Icons.Default.Search,
                            title = stringResource(R.string.no_suspects_title),
                            body = stringResource(R.string.no_suspects_body)
                        )
                    }
                } else {
                    items(highlights, key = { "top-${it.ingredientId}" }) { suspect ->
                        SuspectCard(
                            rank = highlights.indexOf(suspect) + 1,
                            suspect = suspect,
                            onClick = { onSuspectClick(suspect.ingredientId, state.outcomeType) }
                        )
                    }
                    if (query.isBlank()) {
                        AnalysisGroupListSection(analysisData?.groupSuspects.orEmpty())
                    }
                    if (others.isNotEmpty()) {
                        item {
                            Text(
                                stringResource(R.string.others_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .padding(top = Spacing.s)
                                    .semantics { heading() }
                            )
                        }
                        items(others, key = { "other-${it.ingredientId}" }) { suspect ->
                            SuspectCard(
                                rank = null,
                                suspect = suspect,
                                onClick = { onSuspectClick(suspect.ingredientId, state.outcomeType) }
                            )
                        }
                    }
                    AnalysisPairListSection(pairSuspects)
                }
            }

            item {
                AnalysisIntensityTrendCard(
                    outcomeType = state.outcomeType,
                    symptomTrend = analysisData?.symptomTrend.orEmpty(),
                    window = state.trendWindow,
                    onWindowChange = viewModel::setTrendWindow,
                    dataState = state.data
                )
            }
        }
    }
}
