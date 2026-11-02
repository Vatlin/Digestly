package com.intolerance.tracker.ui.fodmap

import com.intolerance.tracker.ui.common.AppButton

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.ui.theme.Spacing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.data.local.entity.ChallengeSessionEntity
import com.intolerance.tracker.data.local.entity.FodmapProgressEntity
import com.intolerance.tracker.domain.fodmap.ChallengeBoard
import com.intolerance.tracker.domain.fodmap.ChallengeReminderPlanner
import com.intolerance.tracker.domain.model.DatePatterns
import com.intolerance.tracker.domain.fodmap.ChallengeResult
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.AppTopBarBackButton
import com.intolerance.tracker.ui.common.EmptyState
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.common.InfoTooltipButton
import com.intolerance.tracker.ui.common.LocalizedLabels
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Number of list items above the challenge timeline (the next-challenge card). */
private const val STEP2_TIMELINE_HEADER_COUNT = 1

/** A rest period is a time gap, not a dose, so it is a centred divider rather than a card. */
@Composable
private fun RestPeriodRow(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = Spacing.s),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        HorizontalDivider(modifier = Modifier.weight(1f))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FodmapStep2Screen(
    onProceedStep3: () -> Unit,
    onBack: () -> Unit,
    deepLinkChallengeId: Long? = null,
    viewModel: FodmapViewModel = hiltViewModel()
) {
    // null until the first database emission, so "loading" is not mistaken for "no challenges".
    val loadedChallenges by viewModel.challenges.collectAsStateWithLifecycle<List<ChallengeSessionEntity>?>(
        initialValue = null
    )
    val progress by viewModel.progress.collectAsStateWithLifecycle<FodmapProgressEntity?>(initialValue = null)
    val remindersEnabled by viewModel.remindersEnabled.collectAsStateWithLifecycle(initialValue = true)
    val challenges = loadedChallenges.orEmpty()
    val listState = rememberLazyListState()
    NotificationPermissionPrompt()

    val sortedChallenges = remember(challenges) {
        challenges.sortedBy { it.sequenceDay }
    }
    val board = remember(sortedChallenges) { ChallengeBoard.from(sortedChallenges) }
    val nextDue = board.dueDose
    val reminder = remember(board, progress?.stepStartedAt) {
        ChallengeReminderPlanner.plan(board, progress?.stepStartedAt, System.currentTimeMillis())
    }
    val locale = LocalConfiguration.current.locales[0]
    val reminderFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(DatePatterns.fullWeekdayMonthDay(locale), locale)
    }
    val timelineItems = remember(sortedChallenges) {
        buildStep2Timeline(sortedChallenges)
    }
    val finishStep3: () -> Unit = {
        viewModel.startStep3 { started -> if (started) onProceedStep3() }
    }

    LaunchedEffect(deepLinkChallengeId, timelineItems) {
        val challengeId = deepLinkChallengeId ?: return@LaunchedEffect
        val scrollIndex = step2TimelineScrollIndex(timelineItems, challengeId, STEP2_TIMELINE_HEADER_COUNT)
            ?: return@LaunchedEffect
        listState.animateScrollToItem(scrollIndex)
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.step2_title),
                navigationIcon = { AppTopBarBackButton(onClick = onBack) },
                actions = {
                    IconButton(onClick = { viewModel.setRemindersEnabled(!remindersEnabled) }) {
                        Icon(
                            imageVector = if (remindersEnabled) {
                                Icons.Default.NotificationsActive
                            } else {
                                Icons.Default.NotificationsOff
                            },
                            contentDescription = stringResource(
                                if (remindersEnabled) R.string.step2_reminders_turn_off
                                else R.string.step2_reminders_turn_on
                            ),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    InfoTooltipButton(
                        text = stringResource(R.string.step2_intro),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            )
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (loadedChallenges == null) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else if (challenges.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Default.Event,
                        title = stringResource(R.string.fodmap_no_challenges_title),
                        body = stringResource(R.string.fodmap_no_challenges_body)
                    )
                }
            }
            if (loadedChallenges != null) item {
                InfoCard(title = stringResource(R.string.step2_reminder_card_title)) {
                    if (nextDue != null) {
                        Text(
                            stringResource(
                                R.string.challenge_sequence_day,
                                nextDue.sequenceDay,
                                LocalizedLabels.fodmapSubgroup(nextDue.fodmapSubgroup),
                                nextDue.dayNumber
                            )
                        )
                        Text(nextDue.challengeFood)
                        reminder?.takeIf { remindersEnabled }?.let {
                            Text(
                                stringResource(
                                    R.string.step2_reminder_at,
                                    reminderFormatter.format(
                                        Instant.ofEpochMilli(it.triggerAt).atZone(ZoneId.systemDefault()).toLocalDate()
                                    )
                                ),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    } else {
                        Text(stringResource(R.string.step2_no_pending_challenge))
                    }
                }
            }
            items(timelineItems, key = { it.key }) { item ->
                when (item) {
                    is Step2TimelineItem.Washout -> RestPeriodRow(stringResource(R.string.step2_washout))
                    is Step2TimelineItem.Challenge -> {
                        val challenge = item.challenge
                        ChallengeCard(
                            challenge = challenge,
                            state = board.stateOf(challenge.id),
                            canReset = board.canReset(challenge.id),
                            isBlocked = board.isBlocked(challenge.id),
                            isLastAnswered = challenge.id == board.lastAnsweredId,
                            isDeepLinked = deepLinkChallengeId != null && challenge.id == deepLinkChallengeId,
                            onTolerated = { viewModel.answerChallenge(challenge.id, ChallengeResult.TOLERATED) },
                            onNotTolerated = {
                                viewModel.answerChallenge(challenge.id, ChallengeResult.NOT_TOLERATED)
                            },
                            onReset = { viewModel.resetChallenge(challenge.id) }
                        )
                    }
                }
            }
            item {
                AppButton(
                    onClick = finishStep3,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = loadedChallenges != null && board.isComplete
                ) {
                    Text(stringResource(R.string.all_challenges_done))
                }
            }
        }
    }
}
