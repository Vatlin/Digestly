package com.intolerance.tracker.ui.fodmap

import com.intolerance.tracker.ui.common.AppButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import com.intolerance.tracker.R
import com.intolerance.tracker.data.local.entity.FodmapProgressEntity
import com.intolerance.tracker.data.local.entity.FodmapTolerance
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.AppTopBarBackButton
import com.intolerance.tracker.ui.common.ExpandToggleButton
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.theme.appSemanticColors

@Composable
internal fun SubgroupToleranceRow(
    currentTolerance: FodmapTolerance,
    onSelect: (FodmapTolerance) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ToleranceButton(
            label = stringResource(R.string.tolerance_tolerated),
            selected = currentTolerance == FodmapTolerance.TOLERATED,
            onClick = { onSelect(FodmapTolerance.TOLERATED) },
            modifier = Modifier.weight(1f)
        )
        ToleranceButton(
            label = stringResource(R.string.tolerance_limit),
            selected = currentTolerance == FodmapTolerance.LIMIT,
            onClick = { onSelect(FodmapTolerance.LIMIT) },
            modifier = Modifier.weight(1f)
        )
        ToleranceButton(
            label = stringResource(R.string.tolerance_avoid),
            selected = currentTolerance == FodmapTolerance.AVOID,
            onClick = { onSelect(FodmapTolerance.AVOID) },
            modifier = Modifier.weight(1f)
        )
    }
}

internal fun toleranceForSubgroup(
    progress: FodmapProgressEntity,
    subgroup: String
): FodmapTolerance {
    val value = when (subgroup.uppercase()) {
        "LACTOSE" -> progress.lactoseTolerance
        "EXCESS_FRUCTOSE" -> progress.excessFructoseTolerance
        "SORBITOL" -> progress.sorbitolTolerance
        "MANNITOL" -> progress.mannitolTolerance
        "GOS" -> progress.gosTolerance
        "FRUCTANS" -> progress.fructansTolerance
        else -> FodmapTolerance.UNKNOWN.name
    }
    return runCatching { FodmapTolerance.valueOf(value) }.getOrDefault(FodmapTolerance.UNKNOWN)
}


@Composable
private fun ToleranceButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (selected) {
        AppButton(onClick = onClick, modifier = modifier.fillMaxWidth()) {
            Text(label)
        }
    } else {
        OutlinedButton(onClick = onClick, modifier = modifier.fillMaxWidth()) {
            Text(label)
        }
    }
}
