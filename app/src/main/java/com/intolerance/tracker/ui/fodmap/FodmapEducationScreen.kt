package com.intolerance.tracker.ui.fodmap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.intolerance.tracker.R
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.AppTopBarBackButton
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.common.LocalizedLabels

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
    viewModel: FodmapViewModel = hiltViewModel()
) {
    var articles by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        isLoading = true
        articles = viewModel.educationArticles()
        isLoading = false
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.education_title),
                navigationIcon = { AppTopBarBackButton(onClick = onBack) }
            )
        }
    ) { padding ->
        if (isLoading) {
            Text(
                text = stringResource(R.string.loading),
                modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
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

