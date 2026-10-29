package com.intolerance.tracker.ui.analysis

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.domain.analysis.EvidenceLevel
import com.intolerance.tracker.domain.analysis.OnsetHistogramBinner
import com.intolerance.tracker.domain.analysis.OutcomeAnalysisType
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.AppTopBarBackButton
import com.intolerance.tracker.ui.common.ChartLegendItem
import com.intolerance.tracker.ui.common.CountBarChart
import com.intolerance.tracker.ui.common.EvidenceChip
import com.intolerance.tracker.ui.common.ExpandToggleButton
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.common.StackedCountBarChart
import com.intolerance.tracker.ui.common.UiState
import com.intolerance.tracker.ui.common.UiStateContent
import com.intolerance.tracker.ui.theme.chartColors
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

    LaunchedEffect(ingredientId, outcomeType) {
        viewModel.load(ingredientId, outcomeType)
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = (state as? UiState.Content)?.value?.ingredientName?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.summary_title),
                navigationIcon = { AppTopBarBackButton(onClick = onBack) }
            )
        }
    ) { padding ->
        UiStateContent(
            state = state,
            modifier = Modifier.fillMaxSize().padding(padding),
            onRetry = viewModel::retry
        ) { content, contentModifier ->
            LazyColumn(
                modifier = contentModifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { VerdictCard(content) }
                item { OnsetCard(content) }
                item { ExposureTrendCard(content, onRangeChange = viewModel::setTrendRange) }
                item { DetailsCard(content) }
            }
        }
    }
}
