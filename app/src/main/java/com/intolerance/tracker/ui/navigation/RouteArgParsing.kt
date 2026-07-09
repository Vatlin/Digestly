package com.intolerance.tracker.ui.navigation

import com.intolerance.tracker.domain.analysis.OutcomeAnalysisType

internal fun parseOutcomeAnalysisTypeOrNull(raw: String?): OutcomeAnalysisType? =
    OutcomeAnalysisType.parseOrNull(raw?.trim()?.uppercase())

