package com.intolerance.tracker.ui.analysis

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.domain.analysis.OnsetHistogramBinner
import com.intolerance.tracker.domain.analysis.OutcomeAnalysisType
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.AppTopBarBackButton
import com.intolerance.tracker.ui.common.BaselineComparisonRow
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.common.SafeColumnChart
import com.intolerance.tracker.ui.common.SafeStackedColumnChart
import com.intolerance.tracker.ui.common.UiStateContent
import com.intolerance.tracker.ui.theme.appSemanticColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisDetailScreen(
    ingredientId: Long,
    outcomeType: OutcomeAnalysisType,
    onBack: () -> Unit,
    viewModel: AnalysisDetailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val semantic = appSemanticColors()

    LaunchedEffect(ingredientId, outcomeType) {
        viewModel.load(ingredientId, outcomeType)
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.summary_title),
                navigationIcon = { AppTopBarBackButton(onClick = onBack) }
            )
        }
    ) { padding ->
        UiStateContent(
            state = state,
            modifier = Modifier.fillMaxSize().padding(padding)
        ) { content, contentModifier ->
            LazyColumn(
                modifier = contentModifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    InfoCard(title = stringResource(R.string.summary_card_title)) {
                        val suspect = content.suspect
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SummaryRow(
                            stringResource(R.string.summary_item),
                            content.ingredientName
                        )
                        SummaryRow(
                            stringResource(R.string.summary_outcome),
                            LocalizedLabels.outcomeAnalysisType(content.outcomeType)
                        )
                        SummaryRow(
                            stringResource(R.string.summary_intensity),
                            content.intensityLabel
                        )
                        SummaryRow(
                            stringResource(R.string.summary_analysis),
                            when (content.outcomeType) {
                                OutcomeAnalysisType.GAS -> content.gasBand?.let {
                                    stringResource(
                                        R.string.analysis_window_band_summary,
                                        it.minHours,
                                        it.maxHours
                                    )
                                } ?: content.windowLabel
                                OutcomeAnalysisType.BRISTOL ->
                                    stringResource(R.string.analysis_bristol_window_summary)
                            }
                        )
                        if (suspect != null) {
                            SummaryRow(
                                stringResource(R.string.summary_score),
                                LocalizedLabels.scoreLabel(suspect.score)
                            )
                            LinearProgressIndicator(
                                progress = { suspect.score / 100f },
                                modifier = Modifier.fillMaxWidth(),
                                color = semantic.danger,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            SummaryRow(
                                stringResource(R.string.summary_confidence),
                                stringResource(
                                    R.string.summary_confidence_events,
                                    LocalizedLabels.confidenceLevel(suspect.confidence),
                                    suspect.totalExposures
                                )
                            )
                            LinearProgressIndicator(
                                progress = { suspect.confidencePercent / 100f },
                                modifier = Modifier.fillMaxWidth(),
                                color = semantic.success,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            SummaryRow(
                                stringResource(R.string.summary_suspect_ratio),
                                stringResource(
                                    R.string.suspects_clear,
                                    suspect.suspectCount,
                                    suspect.clearCount
                                )
                            )
                            suspect.averageOnsetHours?.let { hours ->
                                SummaryRow(
                                    stringResource(R.string.summary_outcome_appears),
                                    stringResource(R.string.outcome_appears_hours, hours)
                                )
                            }
                            if (suspect.confoundingCount > 0) {
                                Text(
                                    stringResource(
                                        R.string.analysis_confounding_count,
                                        suspect.confoundingCount
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                }

            item {
                InfoCard(title = stringResource(R.string.analysis_detail_settings_title)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SummaryRow(
                            stringResource(R.string.analysis_settings_window),
                            when (content.outcomeType) {
                                OutcomeAnalysisType.GAS -> content.gasBand?.let {
                                    stringResource(
                                        R.string.analysis_window_band_summary,
                                        it.minHours,
                                        it.maxHours
                                    )
                                }.orEmpty()
                                OutcomeAnalysisType.BRISTOL ->
                                    stringResource(R.string.analysis_bristol_window_summary)
                            }
                        )
                        SummaryRow(
                            stringResource(R.string.analysis_settings_threshold),
                            content.intensityLabel
                        )
                        SummaryRow(
                            stringResource(R.string.analysis_settings_total_meals),
                            content.totalMealsWithIngredient.toString()
                        )
                        SummaryRow(
                            stringResource(R.string.analysis_settings_excluded),
                            stringResource(R.string.analysis_settings_excluded_value, content.excludedCount)
                        )
                    }
                }
            }

            item {
                InfoCard(
                    title = stringResource(
                        R.string.baseline_title,
                        content.ingredientName
                    )
                ) {
                    val baseline = content.baseline
                    if (baseline == null) {
                        Text(
                            stringResource(R.string.baseline_not_enough_data),
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        BaselineComparisonRow(
                            withLabel = stringResource(
                                R.string.baseline_with,
                                content.ingredientName
                            ),
                            withoutLabel = stringResource(
                                R.string.baseline_without,
                                content.ingredientName
                            ),
                            withRatePercent = (baseline.withSymptomRate * 100).roundToInt(),
                            withoutRatePercent = (baseline.withoutSymptomRate * 100).roundToInt()
                        )
                        Text(
                            stringResource(R.string.baseline_disclaimer),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        Text(
                            stringResource(
                                R.string.baseline_rate_hint,
                                LocalizedLabels.outcomeAnalysisType(content.outcomeType),
                                content.intensityLabel
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            item {
                InfoCard(
                    title = stringResource(
                        R.string.onset_title,
                        LocalizedLabels.outcomeAnalysisType(content.outcomeType),
                        content.ingredientName.uppercase()
                    )
                ) {
                    val histogram = content.suspect?.onsetHistogram.orEmpty()
                    val hourLabels = OnsetHistogramBinner.binLabels()
                    SafeColumnChart(
                        values = histogram.map { it.toFloat() },
                        xLabels = hourLabels,
                        yAxisLabel = stringResource(R.string.onset_y_axis),
                        modifier = Modifier.padding(top = 8.dp),
                        emptyLabel = stringResource(R.string.no_onset_data)
                    )
                }
            }

            item {
                InfoCard(title = stringResource(R.string.suspect_clear_trend_title)) {
                    val trend = content.suspectClearTrend
                    SafeStackedColumnChart(
                        suspectValues = trend.map { it.suspectCount.toFloat() },
                        clearValues = trend.map { it.clearCount.toFloat() },
                        xLabels = trend.map { it.label },
                        yAxisLabel = stringResource(R.string.suspect_clear_trend_y),
                        modifier = Modifier.padding(top = 8.dp),
                        emptyLabel = stringResource(R.string.no_trend_data)
                    )
                    Text(
                        stringResource(R.string.suspect_clear_trend_legend),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
