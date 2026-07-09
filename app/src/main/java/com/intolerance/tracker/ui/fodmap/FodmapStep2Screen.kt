package com.intolerance.tracker.ui.fodmap

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.domain.fodmap.ChallengeStatus
import com.intolerance.tracker.notification.FodmapReminderTime
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.AppTopBarBackButton
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.common.LocalizedLabels
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FodmapStep2Screen(
    onProceedStep3: () -> Unit,
    onBack: () -> Unit,
    deepLinkChallengeId: Long? = null,
    viewModel: FodmapViewModel = hiltViewModel()
) {
    val challenges by viewModel.challenges.collectAsStateWithLifecycle(initialValue = emptyList())
    val canProceed by viewModel.canProceedToStep3.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showPermissionRationale by remember { mutableStateOf(false) }
    var permissionRequested by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionRequested = true
        if (!granted) {
            showPermissionRationale = false
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permissionRequested) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!granted) {
                showPermissionRationale = true
            }
        }
    }

    if (showPermissionRationale) {
        AlertDialog(
            onDismissRequest = {
                showPermissionRationale = false
                permissionRequested = true
            },
            title = { Text(stringResource(R.string.permission_notifications_title)) },
            text = { Text(stringResource(R.string.permission_notifications_rationale)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPermissionRationale = false
                        permissionRequested = true
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                ) {
                    Text(stringResource(R.string.permission_notifications_confirm))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPermissionRationale = false
                        permissionRequested = true
                    }
                ) {
                    Text(stringResource(R.string.permission_notifications_dismiss))
                }
            }
        )
    }

    val sortedChallenges = remember(challenges) {
        challenges.sortedBy { it.sequenceDay }
    }
    val nextPending = sortedChallenges.firstOrNull {
        ChallengeStatus.fromStored(it.status) == ChallengeStatus.PENDING
    }
    val reminderFormatter = remember {
        DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault())
    }
    val timelineItems = remember(sortedChallenges) {
        buildStep2Timeline(sortedChallenges)
    }
    val showExactAlarmBanner = !viewModel.canScheduleExactAlarms()
    val timelineHeaderCount = 2 + if (showExactAlarmBanner) 1 else 0

    LaunchedEffect(deepLinkChallengeId, timelineItems) {
        val challengeId = deepLinkChallengeId ?: return@LaunchedEffect
        val scrollIndex = step2TimelineScrollIndex(timelineItems, challengeId, timelineHeaderCount)
            ?: return@LaunchedEffect
        listState.animateScrollToItem(scrollIndex)
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.step2_title),
                navigationIcon = { AppTopBarBackButton(onClick = onBack) }
            )
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Text(stringResource(R.string.step2_intro))
            }
            if (showExactAlarmBanner) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    context.startActivity(
                                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                            data = android.net.Uri.parse("package:${context.packageName}")
                                        }
                                    )
                                }
                            }
                    ) {
                        Text(
                            text = stringResource(R.string.exact_alarm_denied_banner),
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            item {
                InfoCard(title = stringResource(R.string.step2_reminder_card_title)) {
                    if (nextPending != null) {
                        Text(
                            stringResource(
                                R.string.challenge_sequence_day,
                                nextPending.sequenceDay,
                                LocalizedLabels.fodmapSubgroup(nextPending.fodmapSubgroup),
                                nextPending.dayNumber
                            )
                        )
                        Text(nextPending.challengeFood)
                        Text(
                            stringResource(
                                R.string.step2_reminder_at,
                                reminderFormatter.format(
                                    Instant.ofEpochMilli(
                                        FodmapReminderTime.reminderTriggerAt(nextPending.scheduledAt)
                                    ).atZone(ZoneId.systemDefault()).toLocalDate()
                                )
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        Text(stringResource(R.string.step2_no_pending_challenge))
                    }
                }
            }
            items(timelineItems, key = { it.key }) { item ->
                when (item) {
                    is Step2TimelineItem.Washout -> {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = stringResource(R.string.step2_washout, item.fromDay, item.toDay),
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    is Step2TimelineItem.Challenge -> {
                        ChallengeCard(
                            challenge = item.challenge,
                            isPending = ChallengeStatus.fromStored(item.challenge.status) == ChallengeStatus.PENDING,
                            isDeepLinked = deepLinkChallengeId != null && item.challenge.id == deepLinkChallengeId,
                            onComplete = {
                                viewModel.completeChallenge(item.challenge.id, 1, 4, "Tolerated")
                            },
                            onStop = {
                                viewModel.stopChallenge(item.challenge.id, "Symptoms exceeded threshold")
                            },
                            onReset = { viewModel.resetChallenge(item.challenge.id) }
                        )
                    }
                }
            }
            item {
                Button(
                    onClick = { viewModel.startStep3(); onProceedStep3() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = canProceed
                ) {
                    Text(stringResource(R.string.all_challenges_done))
                }
            }
        }
    }
}
