package com.intolerance.tracker.ui.diary

import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.domain.model.DatePatterns
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.BottomFade
import com.intolerance.tracker.ui.common.EmptyState
import com.intolerance.tracker.ui.common.FodmapBadge
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.common.SectionHeader
import com.intolerance.tracker.ui.common.worstFodmapLevel
import com.intolerance.tracker.ui.theme.Spacing
import java.text.SimpleDateFormat
import java.util.Date
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryScreen(
    onLogMeal: () -> Unit,
    onLogOutcome: () -> Unit,
    onEditMeal: (Long) -> Unit,
    onEditDuplicatedMeal: (Long) -> Unit,
    onEditOutcome: (Long) -> Unit,
    viewModel: DiaryViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) { SimpleDateFormat(DatePatterns.weekdayMonthDay(locale), locale) }
    val timeFormat = remember(context) { android.text.format.DateFormat.getTimeFormat(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val deletedMessage = stringResource(R.string.entry_deleted)
    val undoLabel = stringResource(R.string.undo)
    val todayLabel = stringResource(R.string.today)
    val yesterdayLabel = stringResource(R.string.yesterday)
    val dayLabel: (Long) -> String = { timestamp ->
        when {
            DateUtils.isToday(timestamp) -> todayLabel
            DateUtils.isToday(timestamp + DateUtils.DAY_IN_MILLIS) -> yesterdayLabel
            else -> dateFormat.format(Date(timestamp))
        }
    }
    val summaries = remember(state.items, todayLabel, yesterdayLabel, dateFormat) {
        state.items.groupBy { dayLabel(it.timestamp) }.mapValues { daySummary(it.value) }
    }
    val onDelete: (TimelineItem) -> Unit = { item ->
        viewModel.deleteItem(item)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = deletedMessage,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.undoDelete(item)
        }
    }

    var addMenuExpanded by remember { mutableStateOf(false) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButtonPosition = FabPosition.Center,
        floatingActionButton = {
            AddEntryMenu(
                modifier = Modifier.offset(y = 12.dp),
                expanded = addMenuExpanded,
                onToggle = { addMenuExpanded = !addMenuExpanded },
                onLogMeal = {
                    addMenuExpanded = false
                    onLogMeal()
                },
                onLogOutcome = {
                    addMenuExpanded = false
                    onLogOutcome()
                }
            )
        },
        topBar = {
            AppTopBar(title = stringResource(R.string.diary_title), primaryStyle = true)
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = Spacing.l,
                    end = Spacing.l,
                    top = Spacing.l,
                    bottom = 120.dp
                ),
                verticalArrangement = Arrangement.spacedBy(Spacing.m)
            ) {
                if (!state.loaded) {
                    // Show nothing until the first load, so the empty state does not flash.
                } else if (state.items.isEmpty()) {
                    item {
                        EmptyState(
                            icon = Icons.Default.Restaurant,
                            title = stringResource(R.string.diary_empty_title),
                            body = stringResource(R.string.diary_empty_body),
                            actionLabel = stringResource(R.string.diary_empty_action),
                            onAction = { addMenuExpanded = true }
                        )
                    }
                } else {
                    var lastDay = ""
                    items(state.items, key = { "${it.isMeal}_${it.id}" }) { item ->
                        val day = dayLabel(item.timestamp)
                        if (day != lastDay) {
                            lastDay = day
                            Column {
                                SectionHeader(text = day)
                                summaries[day]?.let { DaySummaryText(it) }
                            }
                        }
                        val time = timeFormat.format(Date(item.timestamp))
                        if (item.isMeal) {
                            MealCard(
                                item = item,
                                time = time,
                                modifier = Modifier.animateItem(),
                                onCopy = {
                                    viewModel.copyMeal(item.id) { newMealId -> onEditDuplicatedMeal(newMealId) }
                                },
                                onEdit = { onEditMeal(item.id) },
                                onDelete = { onDelete(item) }
                            )
                        } else {
                            OutcomeCard(
                                item = item,
                                time = time,
                                gasThreshold = state.gasThreshold,
                                bristolThreshold = state.bristolThreshold,
                                modifier = Modifier.animateItem(),
                                onEdit = { onEditOutcome(item.id) },
                                onDelete = { onDelete(item) }
                            )
                        }
                    }
                }
            }
            BottomFade(modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}
