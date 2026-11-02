package com.intolerance.tracker.domain.analysis

import com.intolerance.tracker.domain.model.GasSeverity

data class TimeBand(
    val minHours: Int,
    val maxHours: Int
)

data class AnalysisSettingsSnapshot(
    val gasBand: TimeBand,
    val gasThreshold: Int,
    val bristolThreshold: Int,
    val bristolBands: Array<TimeBand>
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as AnalysisSettingsSnapshot
        return gasBand == other.gasBand &&
            gasThreshold == other.gasThreshold &&
            bristolThreshold == other.bristolThreshold &&
            bristolBands.contentEquals(other.bristolBands)
    }

    override fun hashCode(): Int {
        var result = gasBand.hashCode()
        result = 31 * result + gasThreshold
        result = 31 * result + bristolThreshold
        result = 31 * result + bristolBands.contentHashCode()
        return result
    }
}

object AnalysisWindowDefaults {
    const val BRISTOL_TYPE_MIN = 1
    const val BRISTOL_TYPE_MAX = 7

    val DEFAULT_GAS_BAND = TimeBand(minHours = 3, maxHours = 12)
    const val DEFAULT_GAS_THRESHOLD = GasSeverity.DEFAULT_THRESHOLD
    const val DEFAULT_BRISTOL_THRESHOLD = 5

    val GAS_MIN_HOURS_RANGE = 1..12
    val GAS_MAX_HOURS_RANGE = 4..24
    val BRISTOL_MIN_HOURS_RANGE = 1..72
    val BRISTOL_MAX_HOURS_RANGE = 4..72

    private val DEFAULT_BRISTOL_MIN_MAX: List<Pair<Int, Int>> = listOf(
        40 to 72,
        32 to 62,
        24 to 52,
        16 to 42,
        8 to 32,
        4 to 22,
        1 to 12
    )

    fun defaultBristolBands(): Array<TimeBand> {
        val bands = Array(BRISTOL_TYPE_MAX + 1) { TimeBand(0, 0) }
        DEFAULT_BRISTOL_MIN_MAX.forEachIndexed { index, (min, max) ->
            bands[index + 1] = TimeBand(min, max)
        }
        return bands
    }

    fun defaultAnalysisSettings(): AnalysisSettingsSnapshot = AnalysisSettingsSnapshot(
        gasBand = DEFAULT_GAS_BAND,
        gasThreshold = DEFAULT_GAS_THRESHOLD,
        bristolThreshold = DEFAULT_BRISTOL_THRESHOLD,
        bristolBands = defaultBristolBands()
    )

    fun validateTimeBand(
        band: TimeBand,
        minAllowed: IntRange,
        maxAllowed: IntRange
    ): TimeBand {
        val min = band.minHours.coerceIn(minAllowed)
        var max = band.maxHours.coerceIn(maxAllowed)
        if (max <= min) {
            // min is already at the top of its allowed range: move min down instead of building a zero-width band.
            if (min >= maxAllowed.last) {
                return TimeBand(maxAllowed.last - 1, maxAllowed.last)
            }
            max = min + 1
        }
        return TimeBand(min, max)
    }

    fun validateGasBand(band: TimeBand): TimeBand =
        validateTimeBand(band, GAS_MIN_HOURS_RANGE, GAS_MAX_HOURS_RANGE)

    fun validateBristolBands(bands: Array<TimeBand>): Array<TimeBand> {
        val validated = Array(BRISTOL_TYPE_MAX + 1) { index ->
            if (index in BRISTOL_TYPE_MIN..BRISTOL_TYPE_MAX) {
                val source = bands.getOrNull(index) ?: defaultBristolBands()[index]
                validateTimeBand(source, BRISTOL_MIN_HOURS_RANGE, BRISTOL_MAX_HOURS_RANGE)
            } else {
                TimeBand(0, 0)
            }
        }
        enforceMonotonicBristolBands(validated)
        return validated
    }

    fun bandForBristolType(type: Int, bands: Array<TimeBand>): TimeBand {
        val index = type.coerceIn(BRISTOL_TYPE_MIN, BRISTOL_TYPE_MAX)
        return bands.getOrElse(index) { defaultBristolBands()[index] }
    }

    fun bandMidpointHours(band: TimeBand): Double =
        (band.minHours + band.maxHours) / 2.0

    private fun enforceMonotonicBristolBands(bands: Array<TimeBand>) {
        var prevMin = Int.MAX_VALUE
        var prevMax = Int.MAX_VALUE
        for (type in BRISTOL_TYPE_MIN..BRISTOL_TYPE_MAX) {
            val band = bands[type]
            val min = band.minHours.coerceAtMost(prevMin)
            var max = band.maxHours.coerceAtMost(prevMax)
            if (max <= min) {
                max = (min + 1).coerceAtMost(prevMax)
            }
            bands[type] = TimeBand(min, max)
            prevMin = min
            prevMax = max
        }
    }
}
