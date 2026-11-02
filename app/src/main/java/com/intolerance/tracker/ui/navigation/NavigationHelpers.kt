package com.intolerance.tracker.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.intolerance.tracker.R
import com.intolerance.tracker.ui.add.AddChooserScreen
import com.intolerance.tracker.ui.analysis.AnalysisDetailScreen
import com.intolerance.tracker.ui.analysis.AnalysisScreen
import com.intolerance.tracker.ui.diary.DiaryScreen
import com.intolerance.tracker.ui.diary.LogMealScreen
import com.intolerance.tracker.ui.diary.LogOutcomeScreen
import com.intolerance.tracker.ui.export.ExportScreen
import com.intolerance.tracker.ui.fodmap.FodmapEducationScreen
import com.intolerance.tracker.ui.fodmap.FodmapFoodChartScreen
import com.intolerance.tracker.ui.fodmap.FodmapHubScreen
import com.intolerance.tracker.ui.fodmap.FodmapOnboardingScreen
import com.intolerance.tracker.ui.fodmap.FodmapStep1Screen
import com.intolerance.tracker.ui.fodmap.FodmapStep2Screen
import com.intolerance.tracker.ui.fodmap.FodmapStep3Screen
import com.intolerance.tracker.ui.more.MoreScreen
import com.intolerance.tracker.ui.more.SettingsScreen
import com.intolerance.tracker.ui.organizer.AddCustomIngredientScreen
import com.intolerance.tracker.ui.organizer.IngredientBrowserScreen
import com.intolerance.tracker.ui.organizer.IngredientDetailScreen

internal fun popBackStackToFodmapHub(navController: NavHostController) {
    if (!navController.popBackStack(Routes.FODMAP, inclusive = false)) {
        navController.navigate(Routes.FODMAP) {
            launchSingleTop = true
        }
    }
}

internal const val NAV_ANIM_MS = 260
internal val TopLevelRoutes = setOf(
    Routes.DIARY, Routes.ANALYSIS, Routes.INGREDIENTS, Routes.FODMAP, Routes.MORE
)

internal fun isTabSwitch(from: String?, to: String?) = from in TopLevelRoutes && to in TopLevelRoutes

/** Tab switches cross-fade; drill-down screens slide in the direction of travel. */
internal fun enterFor(from: String?, to: String?, forward: Boolean): EnterTransition =
    if (isTabSwitch(from, to)) {
        fadeIn(tween(NAV_ANIM_MS, delayMillis = 60))
    } else {
        slideInHorizontally(tween(NAV_ANIM_MS)) { full -> if (forward) full / 4 else -full / 4 } +
            fadeIn(tween(NAV_ANIM_MS))
    }

internal fun exitFor(from: String?, to: String?, forward: Boolean): ExitTransition =
    if (isTabSwitch(from, to)) {
        fadeOut(tween(90))
    } else {
        slideOutHorizontally(tween(NAV_ANIM_MS)) { full -> if (forward) -full / 4 else full / 4 } +
            fadeOut(tween(NAV_ANIM_MS))
    }
