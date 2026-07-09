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

import androidx.compose.ui.Alignment

import androidx.compose.ui.Modifier

import androidx.compose.ui.res.stringResource

import androidx.compose.ui.text.font.FontWeight

import androidx.compose.ui.unit.dp

import androidx.hilt.navigation.compose.hiltViewModel

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import com.intolerance.tracker.R

import com.intolerance.tracker.domain.analysis.OutcomeAnalysisType

import com.intolerance.tracker.ui.common.AppTopBar

import com.intolerance.tracker.ui.common.ChartAxisConfig

import com.intolerance.tracker.ui.common.DisclaimerBanner

import com.intolerance.tracker.ui.common.InfoCard

import com.intolerance.tracker.ui.common.LocalizedLabels

import com.intolerance.tracker.ui.common.SafeLineChart

import com.intolerance.tracker.ui.common.ScoreBarRow

import kotlin.math.roundToInt



@OptIn(ExperimentalMaterial3Api::class)

@Composable

fun AnalysisScreen(

    onSuspectClick: (Long, OutcomeAnalysisType) -> Unit,

    viewModel: AnalysisViewModel = hiltViewModel()

) {

    val state by viewModel.state.collectAsStateWithLifecycle()

    val query = state.searchQuery.trim()

    val suspects = if (query.isBlank()) {

        state.suspects

    } else {

        state.suspects.filter { it.ingredientName.contains(query, ignoreCase = true) }

    }

    val pairSuspects = if (query.isBlank()) {

        state.pairSuspects

    } else {

        state.pairSuspects.filter { it.displayName.contains(query, ignoreCase = true) }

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

                InfoCard(title = intensityTrendTitle(state.outcomeType)) {

                    Text(

                        stringResource(R.string.trend_range_auto),

                        style = MaterialTheme.typography.labelMedium,

                        color = MaterialTheme.colorScheme.onSurfaceVariant

                    )

                    SafeLineChart(

                        values = state.intensityTrend.map { it.value.toFloat() },

                        xLabels = state.intensityTrend.map { it.label },

                        yAxisLabel = intensityTrendYAxisLabel(state.outcomeType),

                        axisConfig = intensityTrendAxisConfig(state.outcomeType),

                        modifier = Modifier.padding(top = 8.dp),

                        emptyLabel = if (state.isLoading) {

                            stringResource(R.string.loading_trend)

                        } else {

                            stringResource(R.string.no_trend_data)

                        }

                    )

                    if (state.outcomeType == OutcomeAnalysisType.GAS) {

                        Text(

                            stringResource(R.string.gas_trend_hint),

                            style = MaterialTheme.typography.labelSmall,

                            color = MaterialTheme.colorScheme.onSurfaceVariant,

                            modifier = Modifier.padding(top = 8.dp)

                        )

                    }

                }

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



            if (state.isLoading) {

                item {

                    CircularProgressIndicator(modifier = Modifier.padding(16.dp))

                }

            } else if (suspects.isEmpty()) {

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

            }



            if (!state.isLoading) {

                item {

                    Text(

                        stringResource(R.string.top_combinations),

                        style = MaterialTheme.typography.titleSmall,

                        fontWeight = FontWeight.SemiBold,

                        color = MaterialTheme.colorScheme.onSurface,

                        modifier = Modifier.padding(top = 8.dp)

                    )

                    Text(

                        stringResource(R.string.combinations_hint),

                        style = MaterialTheme.typography.bodySmall,

                        modifier = Modifier.padding(top = 4.dp)

                    )

                }



                if (pairSuspects.isEmpty()) {

                    item {

                        InfoCard(title = stringResource(R.string.no_combinations_title)) {

                            Text(stringResource(R.string.no_combinations_body))

                        }

                    }

                } else {

                    itemsIndexed(pairSuspects.take(10)) { index, pair ->

                        InfoCard(title = "${index + 1}. ${pair.displayName}") {

                            ScoreBarRow(

                                label = stringResource(

                                    R.string.score_confidence,

                                    LocalizedLabels.scoreLabel(pair.score),

                                    LocalizedLabels.confidenceLevel(pair.confidence)

                                ),

                                scorePercent = pair.score,

                                confidencePercent = pair.confidencePercent

                            )

                            Text(

                                stringResource(

                                    R.string.suspects_clear,

                                    pair.suspectCount,

                                    pair.clearCount

                                )

                            )

                        }

                    }

                }

            }

        }

    }

}



@Composable

private fun intensityTrendTitle(outcomeType: OutcomeAnalysisType): String = when (outcomeType) {

    OutcomeAnalysisType.GAS -> stringResource(R.string.gas_trend_title)

    OutcomeAnalysisType.BRISTOL -> stringResource(R.string.bristol_trend_title)

}



@Composable

private fun intensityTrendYAxisLabel(outcomeType: OutcomeAnalysisType): String = when (outcomeType) {

    OutcomeAnalysisType.GAS -> stringResource(R.string.intensity_trend_y_gas)

    OutcomeAnalysisType.BRISTOL -> stringResource(R.string.intensity_trend_y_bristol)

}



private fun intensityTrendAxisConfig(outcomeType: OutcomeAnalysisType): ChartAxisConfig = when (outcomeType) {

    OutcomeAnalysisType.GAS -> ChartAxisConfig(yMax = 3f, yTickValues = listOf(1f, 2f, 3f))

    OutcomeAnalysisType.BRISTOL -> ChartAxisConfig(yMax = 7f, yTickValues = listOf(1f, 3f, 5f, 7f))

}

