package dev.thomas.camerafilter

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PresetSearchTest {
    @Test
    fun findsLocalizedLookNamesAndReferenceTokens() {
        assertTrue(matchesFilmPreset("editorial limpido", "Editorial límpido", null))
        assertTrue(matchesFilmPreset(" 400 PORTRA ", "Warm Film", "Kodak Portra 400"))
        assertTrue(matchesFilmPreset("tri x 400", "Hard Mono", "Kodak Tri-X 400"))
        assertFalse(matchesFilmPreset("portra 800", "Warm Film", "Kodak Portra 400"))
        assertFalse(matchesFilmPreset("velvia", "Warm Film", "Kodak Portra 400"))
        assertTrue(matchesFilmPreset("  ", "Original", null))
    }
}
