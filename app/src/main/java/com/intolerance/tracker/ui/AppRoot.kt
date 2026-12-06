package com.intolerance.tracker.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.intolerance.tracker.R
import com.intolerance.tracker.ui.common.AppBottomBar
import com.intolerance.tracker.ui.locale.LocaleViewModel
import com.intolerance.tracker.ui.navigation.AppNavHost
import com.intolerance.tracker.ui.navigation.DeepLink
import com.intolerance.tracker.ui.navigation.Routes
import com.intolerance.tracker.ui.onboarding.AppIntroScreen
import com.intolerance.tracker.ui.onboarding.LanguageSelectScreen
import com.intolerance.tracker.ui.startup.StartupViewModel
import com.intolerance.tracker.ui.startup.shouldShowAppIntro

private val MaxContentWidth = 840.dp

@Composable
fun FodmapGuideAppRoot(
    deepLink: DeepLink? = null,
    onDeepLinkConsumed: () -> Unit = {},
    startupViewModel: StartupViewModel = hiltViewModel(),
    navigationViewModel: AppNavigationViewModel = hiltViewModel(),
    localeViewModel: LocaleViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showLoggingTip by navigationViewModel.showLoggingTip.collectAsStateWithLifecycle()
    var step2DeepLinkChallengeId by remember { mutableStateOf<Long?>(null) }

    val startup by startupViewModel.state.collectAsStateWithLifecycle()
    val languagePromptPending by startupViewModel.languagePromptPending
        .collectAsStateWithLifecycle(initialValue = false)

    val appIntroPending by startupViewModel.appIntroPending
        .collectAsStateWithLifecycle(initialValue = false)

    LaunchedEffect(Unit) {
        startupViewModel.initialize()
    }

    LaunchedEffect(currentRoute) {
        if (currentRoute != Routes.FODMAP_STEP2) {
            step2DeepLinkChallengeId = null
        }
    }

    LaunchedEffect(deepLink) {
        val parsed = deepLink ?: return@LaunchedEffect

        // Clear first so Step2 state doesn't leak across deep-link types.
        step2DeepLinkChallengeId = null

        when (parsed) {
            DeepLink.FodmapHub -> navController.navigate(Routes.FODMAP) { launchSingleTop = true }
            DeepLink.FodmapStep1 -> navController.navigate(Routes.FODMAP_STEP1) { launchSingleTop = true }
            is DeepLink.FodmapStep2 -> {
                step2DeepLinkChallengeId = parsed.challengeId
                navController.navigate(Routes.FODMAP_STEP2) { launchSingleTop = true }
            }

            DeepLink.FodmapStep3 -> navController.navigate(Routes.FODMAP_STEP3) { launchSingleTop = true }
            DeepLink.FodmapOnboarding -> navController.navigate(Routes.FODMAP_ONBOARDING) { launchSingleTop = true }
            DeepLink.FodmapEducation -> navController.navigate(Routes.FODMAP_EDUCATION) { launchSingleTop = true }
            DeepLink.FodmapFoodChart -> navController.navigate(Routes.FODMAP_FOOD_CHART) { launchSingleTop = true }
        }

        // Consume typed deep-link extras so we don't navigate repeatedly.
        onDeepLinkConsumed()
    }

    if (showLoggingTip) {
        AlertDialog(
            onDismissRequest = { navigationViewModel.dismissLoggingTipOnly() },
            title = { Text(stringResource(R.string.logging_tip_title)) },
            text = { Text(stringResource(R.string.logging_tip_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        navigationViewModel.dismissLoggingTip {
                            navController.navigate(Routes.ADD)
                        }
                    }
                ) {
                    Text(stringResource(R.string.got_it))
                }
            }
        )
    }

    val onAddClick: (String) -> Unit = { route ->
        navigationViewModel.onAddClick { navController.navigate(route) }
    }

    val topLevelRoutes = setOf(
        Routes.DIARY, Routes.ANALYSIS, Routes.INGREDIENTS, Routes.FODMAP, Routes.MORE
    )
    val showBottomBar = currentRoute in topLevelRoutes

    // Both first-launch steps replace the whole shell, so neither the tabs nor the bottom bar show behind them.
    if (startup.isReady && languagePromptPending) {
        LanguageSelectScreen(
            onSelect = { language ->
                startupViewModel.dismissLanguagePrompt()
                localeViewModel.setLanguage(language)
            }
        )
        return
    }
    if (shouldShowAppIntro(startup.isReady, languagePromptPending, appIntroPending)) {
        AppIntroScreen(onFinish = startupViewModel::finishAppIntro)
        return
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                AppBottomBar(
                    currentRoute = currentRoute,
                    onNavigate = { route ->
                        navController.navigate(route) {
                            popUpTo(Routes.DIARY) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { padding ->
        // Keep content readable on tablets/foldables: cap width and centre.
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            AppNavHost(
                navController = navController,
                modifier = Modifier.widthIn(max = MaxContentWidth).fillMaxSize(),
                onAddClick = onAddClick,
                step2DeepLinkChallengeId = step2DeepLinkChallengeId
            )
        }
    }
}
