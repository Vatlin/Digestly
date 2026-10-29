package com.intolerance.tracker.ui.fodmap

import com.intolerance.tracker.ui.common.AppButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.R
import com.intolerance.tracker.data.local.entity.FodmapProgressEntity
import com.intolerance.tracker.data.local.entity.FodmapTolerance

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
