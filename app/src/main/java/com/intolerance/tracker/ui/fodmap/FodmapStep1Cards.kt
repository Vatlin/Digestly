package com.intolerance.tracker.ui.fodmap

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.domain.fodmap.FodmapPhaseManager
import com.intolerance.tracker.domain.model.DatePatterns
import com.intolerance.tracker.ui.common.AppButton
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.AppTopBarBackButton
import com.intolerance.tracker.ui.common.InfoTooltipButton
import com.intolerance.tracker.ui.common.NotificationSettingsLink
import com.intolerance.tracker.ui.theme.Spacing
import com.intolerance.tracker.ui.theme.appSemanticColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Primary card for the not-started state, the same outlined look as the Step 2 due dose. */
@Composable
internal fun StartCard(onStart: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    ) {
        Column(
            modifier = Modifier.padding(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.s)
        ) {
            Text(
                text = stringResource(R.string.step1_card_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.step1_not_started_hint),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = stringResource(R.string.step1_substitution),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AppButton(onClick = onStart, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.step1_start_now))
            }
        }
    }
}

/** Start date, Reset, and day progress toward the recommended minimum; turns green once reached. */
@Composable
internal fun StartedCard(startedDate: String, daysInStep: Int, onReset: () -> Unit) {
    val semantic = appSemanticColors()
    val minDays = FodmapPhaseManager.STEP1_MIN_DAYS
    val reached = daysInStep >= minDays
    val accent = if (reached) semantic.success else MaterialTheme.colorScheme.primary
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(2.dp, accent)
    ) {
        Column(
            modifier = Modifier.padding(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.step1_started_on, startedDate),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onReset) {
                    Text(stringResource(R.string.reset))
                }
            }
            PillRow(
                icon = if (reached) Icons.Default.CheckCircle else Icons.Default.Schedule,
                label = stringResource(R.string.step1_progress_caption, daysInStep, minDays),
                color = accent
            )
            LinearProgressIndicator(
                progress = { (daysInStep.toFloat() / minDays).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.xs),
                color = accent
            )
            Text(
                text = stringResource(R.string.step1_substitution),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Symptoms warning before the 14-day gate, outlined in the semantic warning color. */
@Composable
internal fun WarningCard() {
    val semantic = appSemanticColors()
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(2.dp, semantic.warning)
    ) {
        Text(
            stringResource(R.string.step1_gate_warning),
            color = semantic.warning,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(Spacing.m)
        )
    }
}
