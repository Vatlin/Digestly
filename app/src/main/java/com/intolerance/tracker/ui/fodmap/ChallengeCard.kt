package com.intolerance.tracker.ui.fodmap

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.R
import com.intolerance.tracker.data.local.entity.ChallengeSessionEntity
import com.intolerance.tracker.domain.fodmap.DoseState
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.theme.Spacing
import com.intolerance.tracker.ui.theme.appSemanticColors

/**
 * One dose. [state] and [canReset] come from the board. [isBlocked] explains a locked dose whose
 * subgroup was stopped earlier.
 */
@Composable
internal fun ChallengeCard(
    challenge: ChallengeSessionEntity,
    state: DoseState,
    canReset: Boolean,
    isBlocked: Boolean,
    isLastAnswered: Boolean,
    isDeepLinked: Boolean,
    onTolerated: () -> Unit,
    onNotTolerated: () -> Unit,
    onReset: () -> Unit
) {
    val isDue = state == DoseState.DUE
    val isNotReached = state == DoseState.NOT_REACHED
    val accent = MaterialTheme.colorScheme.primary
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isNotReached) {
                MaterialTheme.colorScheme.surfaceContainer
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        // Tolerated doses and the last answered dose get a green outline; the due dose gets a primary outline.
        border = when {
            state == DoseState.TOLERATED || isLastAnswered -> BorderStroke(2.dp, appSemanticColors().success)
            isDue -> BorderStroke(2.dp, accent)
            else -> null
        }
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            if (isDeepLinked) {
                Box(modifier = Modifier.width(4.dp).fillMaxHeight().background(accent))
            }
            Column(
                modifier = Modifier.weight(1f).padding(Spacing.m),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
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
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            challenge.challengeFood,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (isDue) FontWeight.Bold else FontWeight.SemiBold
                        )
                        Text(
                            challenge.portionText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        StatusPill(state)
                        if (canReset) {
                            TextButton(onClick = onReset) {
                                Text(stringResource(R.string.reset))
                            }
                        }
                    }
                }
                if (isBlocked) {
                    Text(
                        stringResource(R.string.challenge_skipped),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isDue) {
                    OutcomeButtons(
                        onTolerated = onTolerated,
                        onNotTolerated = onNotTolerated
                    )
                }
            }
        }
    }
}

/** Outlined capsule with a label. Due and not-reached pills keep an icon; result pills are text only. */
@Composable
private fun StatusPill(state: DoseState) {
    val semantic = appSemanticColors()
    val (icon, label, color) = when (state) {
        DoseState.TOLERATED -> Triple(Icons.Default.CheckCircle, stringResource(R.string.tolerated), semantic.success)
        DoseState.NOT_TOLERATED -> Triple(Icons.Default.Cancel, stringResource(R.string.not_tolerated), semantic.danger)
        DoseState.DUE -> Triple(Icons.Default.Schedule, stringResource(R.string.step2_status_due), MaterialTheme.colorScheme.primary)
        DoseState.NOT_REACHED -> Triple(Icons.Default.Lock, stringResource(R.string.step2_status_not_reached), semantic.neutral)
    }
    PillRow(icon = icon, label = label, color = color)
}

@Composable
internal fun PillRow(icon: ImageVector?, label: String, color: Color) {
    Row(
        modifier = Modifier
            .border(1.dp, color, CircleShape)
            .padding(horizontal = Spacing.s, vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        }
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

@Composable
private fun OutcomeButtons(
    onTolerated: () -> Unit,
    onNotTolerated: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s)
    ) {
        val semantic = appSemanticColors()
        OutcomeButton(
            label = stringResource(R.string.tolerated),
            color = semantic.success,
            onClick = onTolerated,
            modifier = Modifier.weight(1f)
        )
        OutcomeButton(
            label = stringResource(R.string.not_tolerated),
            color = semantic.danger,
            onClick = onNotTolerated,
            modifier = Modifier.weight(1f)
        )
    }
}

/** Both result buttons are outlined in their own color; they are shown only on the due dose. */
@Composable
private fun OutcomeButton(
    label: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
        border = BorderStroke(1.dp, color)
    ) {
        Text(label)
    }
}
