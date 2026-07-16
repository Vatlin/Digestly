package com.intolerance.tracker.ui.analysis

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.domain.analysis.OutcomeAnalysisType
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.DefaultErrorContent
import com.intolerance.tracker.ui.common.DisclaimerBanner
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.common.ScoreBarRow
import com.intolerance.tracker.ui.common.UiState
import com.intolerance.tracker.ui.common.contentOrNull
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisScreen(
    onSuspectClick: (Long, OutcomeAnalysisType) -> Unit,
    viewModel: AnalysisViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val query = state.searchQuery.trim()
    val analysisData = state.data.contentOrNull
    val suspects = if (query.isBlank()) {
        analysisData?.suspects.orEmpty()
    } else {
        analysisData?.suspects.orEmpty().filter { it.ingredientName.contains(query, ignoreCase = true) }
    }
    val pairSuspects = if (query.isBlank()) {
        analysisData?.pairSuspects.orEmpty()
    } else {
        analysisData?.pairSuspects.orEmpty().filter { it.displayName.contains(query, ignoreCase = true) }
    }

    Scaffold(
        topBar = {
            AppTopBar(title = stringResource(R.string.analysis_title), primaryStyle = true)
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DisclaimerBanner(stringResource(R.string.disclaimer_correlation))
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutcomeAnalysisType.entries.forEach { type ->
                        FilterChip(
                            selected = state.outcomeType == type,
                            onClick = { viewModel.setOutcomeType(type) },
                            label = { Text(LocalizedLabels.outcomeAnalysisType(type)) }
                        )
                    }
                }
            }

            item {
                AnalysisIntensityTrendCard(
                    outcomeType = state.outcomeType,
                    intensityTrend = analysisData?.intensityTrend.orEmpty(),
                    dataState = state.data
                )
            }

            item {
                Text(
                    stringResource(
                        R.string.top_suspects_for,
                        LocalizedLabels.outcomeAnalysisType(state.outcomeType)
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.sortMode == SortMode.SCORE,
                        onClick = { viewModel.setSortMode(SortMode.SCORE) },
                        label = { Text(stringResource(R.string.sort_scores)) }
                    )
                    FilterChip(
                        selected = state.sortMode == SortMode.RATIO,
                        onClick = { viewModel.setSortMode(SortMode.RATIO) },
                        label = { Text(stringResource(R.string.sort_ratio)) }
                    )
                }
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::setSearchQuery,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    label = { Text(stringResource(R.string.search)) }
                )
            }

            when (val dataState = state.data) {
                UiState.Loading -> {
                    item {
                        CircularProgressIndicator(modifier = Modifier.padding(16.dp))
                    }
                }
                is UiState.Error -> {
                    item {
                        DefaultErrorContent(message = dataState.message)
                    }
                }
                is UiState.Content -> if (suspects.isEmpty()) {
                    item {
                        InfoCard(title = stringResource(R.string.no_suspects_title)) {
                            Text(stringResource(R.string.no_suspects_body))
                        }
                    }
                } else {
                    itemsIndexed(suspects.take(20)) { index, suspect ->
                        InfoCard(
                            title = "${index + 1}. ${suspect.ingredientName}",
                            modifier = Modifier.clickable {
                                onSuspectClick(suspect.ingredientId, state.outcomeType)
                            }
                        ) {
                            ScoreBarRow(
                                label = stringResource(
                                    R.string.score_confidence,
                                    LocalizedLabels.scoreLabel(suspect.score),
                                    LocalizedLabels.confidenceLevel(suspect.confidence)
                                ),
                                scorePercent = suspect.score,
                                confidencePercent = suspect.confidencePercent
                            )
                            Text(
                                stringResource(
                                    R.string.suspects_clear,
                                    suspect.suspectCount,
                                    suspect.clearCount
                                )
                            )
                            suspect.baselineComparison?.let { baseline ->
                                Text(
                                    stringResource(
                                        R.string.baseline_summary,
                                        (baseline.withSymptomRate * 100).roundToInt(),
                                        (baseline.withoutSymptomRate * 100).roundToInt()
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                    AnalysisPairListSection(pairSuspects)
                }
            }
        }
    }
}
