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

private fun popBackStackToFodmapHub(navController: NavHostController) {
    if (!navController.popBackStack(Routes.FODMAP, inclusive = false)) {
        navController.navigate(Routes.FODMAP) {
            launchSingleTop = true
        }
    }
}

private const val NAV_ANIM_MS = 260
private val TopLevelRoutes = setOf(
    Routes.DIARY, Routes.ANALYSIS, Routes.INGREDIENTS, Routes.FODMAP, Routes.MORE
)

private fun isTabSwitch(from: String?, to: String?) = from in TopLevelRoutes && to in TopLevelRoutes

/** Tab switches cross-fade; drill-down screens slide in the direction of travel. */
private fun enterFor(from: String?, to: String?, forward: Boolean): EnterTransition =
    if (isTabSwitch(from, to)) {
        fadeIn(tween(NAV_ANIM_MS, delayMillis = 60))
    } else {
        slideInHorizontally(tween(NAV_ANIM_MS)) { full -> if (forward) full / 4 else -full / 4 } +
            fadeIn(tween(NAV_ANIM_MS))
    }

private fun exitFor(from: String?, to: String?, forward: Boolean): ExitTransition =
    if (isTabSwitch(from, to)) {
        fadeOut(tween(90))
    } else {
        slideOutHorizontally(tween(NAV_ANIM_MS)) { full -> if (forward) -full / 4 else full / 4 } +
            fadeOut(tween(NAV_ANIM_MS))
    }

@Composable
fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier,
    onAddClick: (String) -> Unit,
    step2DeepLinkChallengeId: Long?,
) {
    NavHost(
        navController = navController,
        startDestination = Routes.DIARY,
        modifier = modifier,
        enterTransition = { enterFor(initialState.destination.route, targetState.destination.route, forward = true) },
        exitTransition = { exitFor(initialState.destination.route, targetState.destination.route, forward = true) },
        popEnterTransition = { enterFor(initialState.destination.route, targetState.destination.route, forward = false) },
        popExitTransition = { exitFor(initialState.destination.route, targetState.destination.route, forward = false) },
        predictivePopEnterTransition = { _ -> enterFor(initialState.destination.route, targetState.destination.route, forward = false) },
        predictivePopExitTransition = { _ -> exitFor(initialState.destination.route, targetState.destination.route, forward = false) }
    ) {
        composable(Routes.DIARY) {
            DiaryScreen(
                onLogMeal = { onAddClick(Routes.LOG_MEAL) },
                onLogOutcome = { onAddClick(Routes.LOG_OUTCOME) },
                onEditMeal = { mealId -> navController.navigate(Routes.editMeal(mealId)) },
                onEditDuplicatedMeal = { mealId ->
                    navController.navigate(Routes.editMeal(mealId, duplicate = true))
                },
                onEditOutcome = { outcomeId -> navController.navigate(Routes.editOutcome(outcomeId)) }
            )
        }
        composable(Routes.ANALYSIS) {
            AnalysisScreen(onSuspectClick = { id, type ->
                navController.navigate(Routes.analysisDetail(id, type))
            })
        }
        composable(
            route = Routes.ANALYSIS_DETAIL,
            arguments = listOf(
                navArgument("ingredientId") { type = NavType.LongType },
                navArgument("outcomeType") { type = NavType.StringType }
            )
        ) { backStack ->
            val ingredientId = backStack.arguments?.getLong("ingredientId") ?: -1L
            val outcomeTypeRaw = backStack.arguments?.getString("outcomeType")
            val outcomeType = parseOutcomeAnalysisTypeOrNull(outcomeTypeRaw)

            if (ingredientId <= 0L || outcomeType == null) {
                val errorRes = if (ingredientId <= 0L) {
                    R.string.analysis_detail_invalid_args
                } else {
                    R.string.analysis_detail_invalid_outcome_type
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Text(stringResource(errorRes))
                    TextButton(
                        onClick = { navController.popBackStack() }
                    ) {
                        Text(stringResource(R.string.ok))
                    }
                }
            } else {
                AnalysisDetailScreen(
                    ingredientId = ingredientId,
                    outcomeType = outcomeType,
                    onBack = { navController.popBackStack() }
                )
            }
        }
        composable(Routes.ADD) {
            AddChooserScreen(
                onLogMeal = { navController.navigate(Routes.LOG_MEAL) },
                onLogOutcome = { navController.navigate(Routes.LOG_OUTCOME) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.LOG_MEAL) {
            LogMealScreen(
                onDone = { navController.popBackStack(Routes.DIARY, false) },
                onAddCustom = { navController.navigate(Routes.ADD_CUSTOM_INGREDIENT) }
            )
        }
        composable(
            route = Routes.EDIT_MEAL,
            arguments = listOf(
                navArgument("mealId") { type = NavType.LongType },
                navArgument("duplicate") {
                    type = NavType.BoolType
                    defaultValue = false
                }
            )
        ) { backStack ->
            val isDuplicate = backStack.arguments?.getBoolean("duplicate") == true
            LogMealScreen(
                onDone = { navController.popBackStack() },
                isDuplicate = isDuplicate,
                onAddCustom = { navController.navigate(Routes.ADD_CUSTOM_INGREDIENT) }
            )
        }
        composable(Routes.LOG_OUTCOME) {
            LogOutcomeScreen(onDone = { navController.popBackStack(Routes.DIARY, false) })
        }
        composable(
            route = Routes.EDIT_OUTCOME,
            arguments = listOf(navArgument("outcomeId") { type = NavType.LongType })
        ) {
            LogOutcomeScreen(onDone = { navController.popBackStack() })
        }
        composable(Routes.INGREDIENTS) {
            IngredientBrowserScreen(
                isTopLevel = true,
                onIngredientClick = { externalId ->
                    navController.navigate(Routes.ingredientDetail(externalId))
                },
                onAddCustomClick = { navController.navigate(Routes.ADD_CUSTOM_INGREDIENT) }
            )
        }
        composable(Routes.ADD_CUSTOM_INGREDIENT) {
            AddCustomIngredientScreen(
                onDone = { navController.popBackStack() },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = Routes.INGREDIENT_DETAIL,
            arguments = listOf(navArgument("externalId") { type = NavType.StringType })
        ) { backStack ->
            IngredientDetailScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.FODMAP) {
            FodmapHubScreen(
                isTopLevel = true,
                onOnboarding = { navController.navigate(Routes.FODMAP_ONBOARDING) },
                onEducation = { navController.navigate(Routes.FODMAP_EDUCATION) },
                onStep1 = { navController.navigate(Routes.FODMAP_STEP1) },
                onStep2 = { navController.navigate(Routes.FODMAP_STEP2) },
                onStep3 = { navController.navigate(Routes.FODMAP_STEP3) },
                onFoodChart = { navController.navigate(Routes.FODMAP_FOOD_CHART) }
            )
        }
        composable(Routes.FODMAP_ONBOARDING) {
            FodmapOnboardingScreen(
                onComplete = { navController.popBackStack() },
                onEducation = { navController.navigate(Routes.FODMAP_EDUCATION) }
            )
        }
        composable(Routes.FODMAP_EDUCATION) {
            FodmapEducationScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.FODMAP_FOOD_CHART) {
            FodmapFoodChartScreen(
                onBack = { navController.popBackStack() },
                onIngredientClick = { externalId ->
                    navController.navigate(Routes.ingredientDetail(externalId))
                }
            )
        }
        composable(Routes.FODMAP_STEP1) {
            FodmapStep1Screen(
                onProceedStep2 = { navController.navigate(Routes.FODMAP_STEP2) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.FODMAP_STEP2) {
            FodmapStep2Screen(
                onProceedStep3 = { navController.navigate(Routes.FODMAP_STEP3) },
                onBack = { popBackStackToFodmapHub(navController) },
                deepLinkChallengeId = step2DeepLinkChallengeId
            )
        }
        composable(Routes.FODMAP_STEP3) {
            FodmapStep3Screen(
                onBack = { popBackStackToFodmapHub(navController) },
                onIngredientClick = { externalId ->
                    navController.navigate(Routes.ingredientDetail(externalId))
                }
            )
        }
        composable(Routes.MORE) {
            MoreScreen(
                onSettings = { navController.navigate(Routes.SETTINGS) },
                onExport = { navController.navigate(Routes.EXPORT) }
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.EXPORT) {
            ExportScreen(onBack = { navController.popBackStack() })
        }
    }
}
