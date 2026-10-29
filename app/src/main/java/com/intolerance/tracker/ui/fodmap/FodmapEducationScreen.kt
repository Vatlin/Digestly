package com.intolerance.tracker.ui.fodmap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.AppTopBarBackButton
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.common.UiStateContent

private val educationArticleIds = listOf(
    "first_line_advice",
    "what_are_fodmaps",
    "why_three_steps",
    "substitution_vs_elimination",
    "portion_size",
    "when_to_stop"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FodmapEducationScreen(
    onBack: () -> Unit,
    viewModel: FodmapEducationViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.education_title),
                navigationIcon = { AppTopBarBackButton(onClick = onBack) }
            )
        }
    ) { padding ->
        UiStateContent(
            state = state,
            modifier = Modifier.fillMaxSize().padding(padding),
            onRetry = viewModel::retry
        ) { articles, contentModifier ->
            LazyColumn(
                modifier = contentModifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(articles.size) { index ->
                    val article = articles[index]
                    InfoCard(title = LocalizedLabels.educationTitle(educationArticleIds[index])) {
                        Text(article.second)
                    }
                }
            }
        }
    }
}
