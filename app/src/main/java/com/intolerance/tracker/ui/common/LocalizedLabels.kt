package com.intolerance.tracker.ui.common

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.intolerance.tracker.R
import com.intolerance.tracker.data.local.entity.FodmapStep
import com.intolerance.tracker.data.local.entity.FodmapTolerance
import com.intolerance.tracker.data.local.entity.MealType
import com.intolerance.tracker.data.local.entity.OutcomeLogMode
import com.intolerance.tracker.domain.analysis.OutcomeAnalysisType
import com.intolerance.tracker.data.preferences.ThemeMode
import com.intolerance.tracker.domain.analysis.EvidenceLevel

object LocalizedLabels {
    @Composable
    fun tabLabel(route: String): String = when (route) {
        "diary" -> stringResource(R.string.tab_diary)
        "analysis" -> stringResource(R.string.tab_analysis)
        "ingredients" -> stringResource(R.string.tab_ingredients)
        "fodmap" -> stringResource(R.string.tab_fodmap)
        "more" -> stringResource(R.string.tab_more)
        else -> route
    }

    @Composable
    fun themeMode(mode: ThemeMode): String = when (mode) {
        ThemeMode.LIGHT -> stringResource(R.string.theme_light)
        ThemeMode.DARK -> stringResource(R.string.theme_dark)
        ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
    }

    @Composable
    fun mealType(type: MealType): String = when (type) {
        MealType.BREAKFAST -> stringResource(R.string.meal_breakfast)
        MealType.LUNCH -> stringResource(R.string.meal_lunch)
        MealType.DINNER -> stringResource(R.string.meal_dinner)
        MealType.OTHER -> stringResource(R.string.meal_other)
    }

    @Composable
    fun outcomeAnalysisType(type: OutcomeAnalysisType): String = when (type) {
        OutcomeAnalysisType.GAS -> stringResource(R.string.outcome_gas)
        OutcomeAnalysisType.BRISTOL -> stringResource(R.string.outcome_bristol)
    }

    @Composable
    fun outcomeLogMode(mode: OutcomeLogMode): String = when (mode) {
        OutcomeLogMode.COMBINED -> stringResource(R.string.log_mode_combined)
        OutcomeLogMode.GAS_ONLY -> stringResource(R.string.log_mode_gas_only)
        OutcomeLogMode.BRISTOL_ONLY -> stringResource(R.string.log_mode_bristol_only)
    }

    @Composable
    fun fodmapLevel(level: String?): String = when (level) {
        "LOW" -> stringResource(R.string.fodmap_low)
        "MODERATE" -> stringResource(R.string.fodmap_moderate)
        "HIGH" -> stringResource(R.string.fodmap_high)
        null -> stringResource(R.string.fodmap_all)
        else -> stringResource(R.string.fodmap_unknown)
    }

    @Composable
    fun fodmapStep(step: FodmapStep): String = when (step) {
        FodmapStep.NOT_STARTED -> stringResource(R.string.fodmap_step_not_started)
        FodmapStep.FIRST_LINE -> stringResource(R.string.fodmap_step_first_line)
        FodmapStep.STEP1_RESTRICTION -> stringResource(R.string.fodmap_step1)
        FodmapStep.STEP2_REINTRODUCTION -> stringResource(R.string.fodmap_step2)
        FodmapStep.STEP3_PERSONALIZATION -> stringResource(R.string.fodmap_step3)
        FodmapStep.EXITED -> stringResource(R.string.fodmap_step_exited)
    }

    @Composable
    fun fodmapSubgroup(subgroup: String): String = when (subgroup.uppercase()) {
        "LACTOSE" -> stringResource(R.string.subgroup_lactose)
        "EXCESS_FRUCTOSE" -> stringResource(R.string.subgroup_excess_fructose)
        "SORBITOL" -> stringResource(R.string.subgroup_sorbitol)
        "MANNITOL" -> stringResource(R.string.subgroup_mannitol)
        "GOS" -> stringResource(R.string.subgroup_gos)
        "FRUCTANS" -> stringResource(R.string.subgroup_fructans)
        "POLYOLS" -> stringResource(R.string.subgroup_polyols)
        else -> subgroup
    }

    @Composable
    fun fodmapSubgroupHint(subgroup: String): String? = when (subgroup.uppercase()) {
        "LACTOSE" -> stringResource(R.string.subgroup_hint_lactose)
        "EXCESS_FRUCTOSE" -> stringResource(R.string.subgroup_hint_excess_fructose)
        "SORBITOL" -> stringResource(R.string.subgroup_hint_sorbitol)
        "MANNITOL" -> stringResource(R.string.subgroup_hint_mannitol)
        "GOS" -> stringResource(R.string.subgroup_hint_gos)
        "FRUCTANS" -> stringResource(R.string.subgroup_hint_fructans)
        "POLYOLS" -> stringResource(R.string.subgroup_hint_polyols)
        else -> null
    }

    @Composable
    fun fodmapTolerance(tolerance: FodmapTolerance): String = when (tolerance) {
        FodmapTolerance.TOLERATED -> stringResource(R.string.tolerance_tolerated)
        FodmapTolerance.LIMIT -> stringResource(R.string.tolerance_limit)
        FodmapTolerance.AVOID -> stringResource(R.string.tolerance_avoid)
        FodmapTolerance.UNKNOWN -> stringResource(R.string.tolerance_unknown)
    }

    @Composable
    fun evidence(level: EvidenceLevel): String = when (level) {
        EvidenceLevel.STRONG -> stringResource(R.string.evidence_strong)
        EvidenceLevel.EMERGING -> stringResource(R.string.evidence_emerging)
        EvidenceLevel.EARLY -> stringResource(R.string.evidence_early)
        EvidenceLevel.INSUFFICIENT -> stringResource(R.string.evidence_insufficient)
        EvidenceLevel.NO_LINK -> stringResource(R.string.evidence_no_link)
    }

    @Composable
    fun categoryLabel(categoryId: String): String {
        @StringRes val resId = when (categoryId) {
            "vegetable" -> R.string.category_vegetable
            "fruit" -> R.string.category_fruit
            "legume" -> R.string.category_legume
            "grain" -> R.string.category_grain
            "nut_seed" -> R.string.category_nut_seed
            "condiment" -> R.string.category_condiment
            "animal" -> R.string.category_animal
            "dairy" -> R.string.category_dairy
            "beverage" -> R.string.category_beverage
            else -> return categoryId.replaceFirstChar { it.uppercase() }
        }
        return stringResource(resId)
    }

    @Composable
    fun gasLevelLabel(level: Int): String = when (level.coerceIn(1, 3)) {
        1 -> stringResource(R.string.gas_minimum)
        2 -> stringResource(R.string.gas_average)
        else -> stringResource(R.string.gas_excessive)
    }

    @Composable
    fun gasLevelHint(level: Int): String = when (level.coerceIn(1, 3)) {
        1 -> stringResource(R.string.gas_minimum_hint)
        2 -> stringResource(R.string.gas_average_hint)
        else -> stringResource(R.string.gas_excessive_hint)
    }

    @Composable
    fun bristolLabel(type: Int): String = when (type.coerceIn(1, 7)) {
        1 -> stringResource(R.string.bristol_1_label)
        2 -> stringResource(R.string.bristol_2_label)
        3 -> stringResource(R.string.bristol_3_label)
        4 -> stringResource(R.string.bristol_4_label)
        5 -> stringResource(R.string.bristol_5_label)
        6 -> stringResource(R.string.bristol_6_label)
        else -> stringResource(R.string.bristol_7_label)
    }

    @Composable
    fun bristolHint(type: Int): String = when (type.coerceIn(1, 7)) {
        1 -> stringResource(R.string.bristol_1_hint)
        2 -> stringResource(R.string.bristol_2_hint)
        3 -> stringResource(R.string.bristol_3_hint)
        4 -> stringResource(R.string.bristol_4_hint)
        5 -> stringResource(R.string.bristol_5_hint)
        6 -> stringResource(R.string.bristol_6_hint)
        else -> stringResource(R.string.bristol_7_hint)
    }

    @Composable
    fun educationTitle(articleId: String): String = when (articleId) {
        "first_line_advice" -> stringResource(R.string.edu_first_line_advice)
        "what_are_fodmaps" -> stringResource(R.string.edu_what_are_fodmaps)
        "why_three_steps" -> stringResource(R.string.edu_why_three_steps)
        "substitution_vs_elimination" -> stringResource(R.string.edu_substitution_vs_elimination)
        "portion_size" -> stringResource(R.string.edu_portion_size)
        "when_to_stop" -> stringResource(R.string.edu_when_to_stop)
        else -> articleId
    }
}
