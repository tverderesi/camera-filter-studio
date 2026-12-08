package dev.thomas.camerafilter

import kotlin.random.Random

/** Shuffle never repeats the active look or chooses a look excluded by the current search. */
internal fun chooseDifferentPreset(
    candidates: List<FilterPreset>,
    current: FilterPreset?,
    nextIndex: (Int) -> Int = { Random.nextInt(it) },
): FilterPreset? {
    val alternatives = candidates.filterNot { it == current }
    return if (alternatives.isEmpty()) null else alternatives[nextIndex(alternatives.size)]
}

/** Two distinct acceleration peaks trigger at most one choice within the cooldown window. */
internal class PresetShakeDetector {
    private var lastSampleMs: Long? = null
    private var firstPeakMs: Long? = null
    private var lastShakeMs: Long? = null
    private var armed = true

    fun sample(timestampMs: Long, magnitudeG: Double): Boolean {
        if (!magnitudeG.isFinite() || magnitudeG < 0.0 || timestampMs < 0) return false
        if (lastSampleMs?.let { timestampMs <= it } == true) return false
        lastSampleMs = timestampMs

        if (magnitudeG <= 1.45) {
            armed = true
            return false
        }
        if (!armed || magnitudeG < 2.35) return false
        armed = false
        if (lastShakeMs?.let { timestampMs - it < 1_200 } == true) return false
        val first = firstPeakMs
        if (first == null || timestampMs - first > 550) {
            firstPeakMs = timestampMs
            return false
        }
        if (timestampMs - first < 100) return false

        lastShakeMs = timestampMs
        firstPeakMs = null
        return true
    }
}
