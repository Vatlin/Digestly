package com.intolerance.tracker.ui.fodmap

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.data.local.entity.ChallengeSessionEntity
import com.intolerance.tracker.data.local.entity.FodmapTolerance
import com.intolerance.tracker.domain.fodmap.ChallengeBoard
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.AppTopBarBackButton
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.common.InfoTooltipButton
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.theme.Spacing
import com.intolerance.tracker.ui.theme.appSemanticColors

/** Step 3 is a read-only summary: each subgroup's tolerance is derived from the Step 2 results. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FodmapStep3Screen(
    onBack: () -> Unit,
    onIngredientClick: (String) -> Unit = {},
    viewModel: FodmapViewModel = hiltViewModel()
) {
    val subgroups = viewModel.allSubgroups()
    // null until the first database emission, so "loading" is not mistaken for "no challenges".
    val loadedChallenges by viewModel.challenges.collectAsStateWithLifecycle<List<ChallengeSessionEntity>?>(
        initialValue = null
    )
    val challenges = loadedChallenges.orEmpty()
    val isStep2Complete = remember(challenges) { ChallengeBoard.from(challenges).isComplete }

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.step3_title),
                navigationIcon = { AppTopBarBackButton(onClick = onBack) },
                actions = {
                    InfoTooltipButton(
                        text = stringResource(R.string.step3_intro),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.s)
        ) {
            if (loadedChallenges == null) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else {
                if (!isStep2Complete) {
                    item {
                        InfoCard(title = stringResource(R.string.step3_preview_title)) {
                            Text(
                                stringResource(R.string.step3_preview_body),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
                items(subgroups) { subgroup ->
                    SubgroupResultCard(
                        subgroup = subgroup,
                        tolerance = viewModel.derivedTolerance(subgroup, challenges),
                        onIngredientClick = onIngredientClick,
                        loadGuidance = { tolerance ->
                            viewModel.loadSubgroupIngredientGuidance(subgroup, tolerance)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SubgroupResultCard(
    subgroup: String,
    tolerance: FodmapTolerance,
    onIngredientClick: (String) -> Unit,
    loadGuidance: suspend (FodmapTolerance) -> SubgroupIngredientGuidance
) {
    var guidance by remember { mutableStateOf<SubgroupIngredientGuidance?>(null) }
    val semantic = appSemanticColors()
    val outline = when (tolerance) {
        FodmapTolerance.TOLERATED -> semantic.success
        FodmapTolerance.LIMIT -> semantic.warning
        FodmapTolerance.AVOID -> semantic.danger
        FodmapTolerance.UNKNOWN -> null
    }

    LaunchedEffect(tolerance, subgroup) {
        guidance = loadGuidance(tolerance)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (tolerance == FodmapTolerance.UNKNOWN) {
                MaterialTheme.colorScheme.surfaceContainer
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = outline?.let { BorderStroke(2.dp, it) }
    ) {
        Column(modifier = Modifier.padding(Spacing.m)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = LocalizedLabels.fodmapSubgroup(subgroup),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                TolerancePill(tolerance)
            }
            val currentGuidance = guidance
            if (currentGuidance != null &&
                (currentGuidance.avoid.isNotEmpty() || currentGuidance.limit.isNotEmpty())
            ) {
                HorizontalDivider(modifier = Modifier.padding(vertical = Spacing.s))
                if (currentGuidance.avoid.isNotEmpty()) {
                    Text(
                        stringResource(R.string.step3_ingredients_avoid),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = semantic.danger
                    )
                    currentGuidance.avoid.forEach { ingredient ->
                        IngredientRow(ingredient.name, ingredient.externalId, onIngredientClick)
                    }
                }
                if (currentGuidance.limit.isNotEmpty()) {
                    Text(
                        stringResource(R.string.step3_ingredients_limit),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = Spacing.s)
                    )
                    currentGuidance.limit.forEach { ingredient ->
                        IngredientRow(ingredient.name, ingredient.externalId, onIngredientClick)
                    }
                }
            }
        }
    }
}

@Composable
private fun IngredientRow(name: String, externalId: String, onIngredientClick: (String) -> Unit) {
    Text(
        text = name,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onIngredientClick(externalId) }
            .padding(vertical = 2.dp),
        style = MaterialTheme.typography.bodySmall
    )
}

/** Same pill style as the Step 2 dose cards; each result has its own icon and text, never color alone. */
@Composable
private fun TolerancePill(tolerance: FodmapTolerance) {
    val semantic = appSemanticColors()
    val (icon, label, color) = when (tolerance) {
        FodmapTolerance.TOLERATED -> Triple<ImageVector, String, Color>(
            Icons.Default.CheckCircle, stringResource(R.string.tolerance_tolerated), semantic.success
        )
        FodmapTolerance.LIMIT -> Triple(
            Icons.Default.Warning, stringResource(R.string.tolerance_limit), semantic.warning
        )
        FodmapTolerance.AVOID -> Triple(
            Icons.Default.Cancel, stringResource(R.string.tolerance_avoid), semantic.danger
        )
        FodmapTolerance.UNKNOWN -> Triple(
            Icons.Default.RadioButtonUnchecked, stringResource(R.string.step3_not_tested), semantic.neutral
        )
    }
    PillRow(icon = icon, label = label, color = color)
}
