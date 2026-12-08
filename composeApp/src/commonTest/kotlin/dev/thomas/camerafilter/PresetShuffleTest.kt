package dev.thomas.camerafilter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PresetShuffleTest {
    @Test
    fun choosesOnlyFromFilteredAlternatives() {
        val visible = listOf(FilterPreset.COOL_FADE, FilterPreset.MONO, FilterPreset.HARD_MONO)
        assertEquals(FilterPreset.HARD_MONO, chooseDifferentPreset(visible, FilterPreset.COOL_FADE) {
            assertEquals(2, it)
            1
        })
        assertEquals(FilterPreset.MONO, chooseDifferentPreset(visible, FilterPreset.WARM_FILM) { 1 })
        assertNull(chooseDifferentPreset(emptyList(), null) { error("No candidate") })
        assertNull(chooseDifferentPreset(listOf(FilterPreset.MONO), FilterPreset.MONO) { error("No alternative") })
    }

    @Test
    fun normalMovementAndOneLongImpactDoNotShake() {
        val detector = PresetShakeDetector()
        listOf(1.0, 1.2, 1.6, 2.0, 1.15, 2.42, 2.6, 2.5, 2.7, 0.95).forEachIndexed { index, g ->
            assertFalse(detector.sample(index * 100L, g))
        }
    }

    @Test
    fun twoPeaksShakeOnceAndCooldownBlocksFollowups() {
        val detector = PresetShakeDetector()
        assertFalse(detector.sample(0, 2.6))
        assertFalse(detector.sample(90, 1.2))
        assertTrue(detector.sample(220, 2.7))
        for (time in listOf(350L, 500L, 700L, 900L, 1_100L)) {
            assertFalse(detector.sample(time, 1.08))
            assertFalse(detector.sample(time + 40, 2.8))
        }
        assertFalse(detector.sample(1_450, 1.1))
        assertFalse(detector.sample(1_500, 2.5))
        assertFalse(detector.sample(1_590, 1.0))
        assertTrue(detector.sample(1_680, 2.7))
    }

    @Test
    fun ignoresMalformedSamplesAndExpiredPeakPairs() {
        val detector = PresetShakeDetector()
        assertFalse(detector.sample(100, 2.45))
        assertFalse(detector.sample(140, 1.0))
        assertFalse(detector.sample(120, 3.0))
        assertFalse(detector.sample(400, Double.NaN))
        assertFalse(detector.sample(800, 2.8))
        assertFalse(detector.sample(850, 1.0))
        assertTrue(detector.sample(990, 3.0))
    }
}
