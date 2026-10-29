package com.intolerance.tracker.ui.fodmap

import com.intolerance.tracker.ui.common.AppButton

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.R
import com.intolerance.tracker.data.local.entity.ChallengeSessionEntity
import com.intolerance.tracker.domain.fodmap.ChallengeStatus
import com.intolerance.tracker.ui.common.LocalizedLabels

@Composable
internal fun ChallengeCard(
    challenge: ChallengeSessionEntity,
    isPending: Boolean,
    isDeepLinked: Boolean,
    onComplete: () -> Unit,
    onStop: () -> Unit,
    onReset: () -> Unit
) {
    val hasResult = challengeHasResult(challenge.status)
    val isSkipped = ChallengeStatus.fromStored(challenge.status) == ChallengeStatus.SKIPPED
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = when {
            isDeepLinked -> CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            isPending -> CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            else -> CardDefaults.cardColors()
        }
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(
                            R.string.challenge_sequence_day,
                            challenge.sequenceDay,
                            LocalizedLabels.fodmapSubgroup(challenge.fodmapSubgroup),
                            challenge.dayNumber
                        ),
                        fontWeight = if (isPending) FontWeight.Bold else FontWeight.Normal
                    )
                    Text(challenge.challengeFood)
                    Text(challenge.portionText, style = MaterialTheme.typography.bodySmall)
                    if (isSkipped) {
                        Text(
                            stringResource(R.string.challenge_skipped),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (hasResult) {
                    TextButton(onClick = onReset) {
                        Text(stringResource(R.string.reset))
                    }
                }
            }
            if (!isSkipped && !hasResult) {
                ChallengeStatusButtons(
                    challenge = challenge,
                    onComplete = onComplete,
                    onStop = onStop
                )
            }
        }
    }
}

@Composable
private fun ChallengeStatusButtons(
    challenge: ChallengeSessionEntity,
    onComplete: () -> Unit,
    onStop: () -> Unit
) {
    val toleratedSelected = ChallengeStatus.fromStored(challenge.status) == ChallengeStatus.COMPLETED
    val notToleratedSelected = ChallengeStatus.fromStored(challenge.status) == ChallengeStatus.STOPPED
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CompactOutcomeButton(
            label = stringResource(R.string.tolerated),
            selected = toleratedSelected,
            onClick = onComplete,
            modifier = Modifier.weight(1f)
        )
        CompactOutcomeButton(
            label = stringResource(R.string.not_tolerated),
            selected = notToleratedSelected,
            onClick = onStop,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CompactOutcomeButton(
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

private fun challengeHasResult(status: String): Boolean =
    when (ChallengeStatus.fromStored(status)) {
        ChallengeStatus.COMPLETED, ChallengeStatus.STOPPED -> true
        else -> false
    }
