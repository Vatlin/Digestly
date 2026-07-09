package com.intolerance.tracker.ui.navigation

/**
 * Typed representation of an app deep-link, derived from `MainActivity` intent extras.
 *
 * The parser is intentionally pure Kotlin so it can be unit-tested on the JVM.
 */
sealed class DeepLink {
    data object FodmapHub : DeepLink()
    data object FodmapStep1 : DeepLink()
    data class FodmapStep2(val challengeId: Long) : DeepLink()
    data object FodmapStep3 : DeepLink()
    data object FodmapOnboarding : DeepLink()
    data object FodmapEducation : DeepLink()
    data object FodmapFoodChart : DeepLink()

    companion object {
        /**
         * Parses and validates intent extras into a typed deep-link.
         *
         * @param navRoute The raw `MainActivity.EXTRA_NAV_ROUTE` value.
         * @param challengeId The raw `MainActivity.EXTRA_CHALLENGE_ID` value.
         */
        fun parse(navRoute: String?, challengeId: Long): DeepLink? {
            val route = navRoute?.trim().orEmpty()
            if (route.isEmpty()) return null

            return when (route) {
                Routes.FODMAP -> FodmapHub
                Routes.FODMAP_STEP1 -> FodmapStep1
                Routes.FODMAP_STEP2 -> if (challengeId > 0L) FodmapStep2(challengeId) else null
                Routes.FODMAP_STEP3 -> FodmapStep3
                Routes.FODMAP_ONBOARDING -> FodmapOnboarding
                Routes.FODMAP_EDUCATION -> FodmapEducation
                Routes.FODMAP_FOOD_CHART -> FodmapFoodChart
                else -> null
            }
        }
    }
}

