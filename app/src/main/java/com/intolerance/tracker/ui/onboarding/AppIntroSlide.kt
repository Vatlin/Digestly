package com.intolerance.tracker.ui.onboarding

import androidx.annotation.StringRes
import com.intolerance.tracker.R
import com.intolerance.tracker.ui.navigation.TopLevelRoute

internal data class AppIntroSlide(
    val tab: TopLevelRoute,
    @param:StringRes val title: Int,
    @param:StringRes val body: Int
)

/** One slide per main tab, in bottom-bar order. */
internal val appIntroSlides: List<AppIntroSlide>
    get() = listOf(
        AppIntroSlide(TopLevelRoute.Diary, R.string.intro_diary_title, R.string.intro_diary_body),
        AppIntroSlide(TopLevelRoute.Analysis, R.string.intro_analysis_title, R.string.intro_analysis_body),
        AppIntroSlide(TopLevelRoute.Ingredients, R.string.intro_ingredients_title, R.string.intro_ingredients_body),
        AppIntroSlide(TopLevelRoute.Fodmap, R.string.intro_fodmap_title, R.string.intro_fodmap_body)
    )
