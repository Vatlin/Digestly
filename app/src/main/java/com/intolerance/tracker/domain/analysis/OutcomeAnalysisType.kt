package com.intolerance.tracker.domain.analysis

enum class OutcomeAnalysisType {
    GAS,
    BRISTOL;

    companion object {
        fun parseOrNull(value: String?): OutcomeAnalysisType? =
            entries.firstOrNull { it.name == value }
    }
}
