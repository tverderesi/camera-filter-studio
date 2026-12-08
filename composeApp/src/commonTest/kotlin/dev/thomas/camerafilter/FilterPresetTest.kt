package dev.thomas.camerafilter

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FilterPresetTest {
    @Test
    fun originalUsesEachCameraNeutralAndLooksStayInSliderRanges() {
        CameraModel.entries.forEach { camera ->
            assertEquals(ProfileEngine.defaults(camera), FilterPreset.ORIGINAL.parameters(camera))
            val looks = FilterPreset.entries.map { it.parameters(camera) }
            assertEquals(looks.size, looks.distinct().size)
            assertTrue(looks.none { it.hue > 360 })
            for (parameters in looks) {
                val values = mapOf(
                    "brightness" to parameters.brightness.toDouble(), "contrast" to parameters.contrast,
                    "saturation" to parameters.saturation, "hue" to parameters.hue.toDouble(),
                    "gammaR" to parameters.gammaR, "gammaG" to parameters.gammaG, "gammaB" to parameters.gammaB,
                )
                for ((name, range) in ProfileEngine.ranges(camera)) {
                    val value = values.getValue(name)
                    assertTrue(value in range.min..range.max, "$camera: $name=$value")
                    val stepCount = (value - range.min) / range.step
                    assertTrue(abs(stepCount - stepCount.roundToInt()) < 0.00001, "$camera: $name has the wrong step")
                }
            }
        }
    }

    @Test
    fun generatedPresetsRoundTripThroughTheNormalImportPath() {
        for (camera in listOf(CameraModel.D53, CameraModel.D72)) {
            for (preset in FilterPreset.entries) {
                val parameters = preset.parameters(camera)
                val export = ProfileEngine.generate(camera, parameters)
                val parsed = assertIs<ParseResult.Success>(ProfileParser.parse(export.filename, export.contents))
                assertEquals(parameters, parsed.profile.parameters)
            }
        }
    }

    @Test
    fun monoHasIdenticalMatrixRowsAndWarmAndCoolChangeVisibleColor() {
        for (camera in listOf(CameraModel.D53, CameraModel.D72)) {
            fun matrix(preset: FilterPreset) = ProfileEngine.generate(camera, preset.parameters(camera)).matrix
            assertEquals(1, matrix(FilterPreset.MONO).chunked(3).distinct().size)
            assertTrue(matrix(FilterPreset.WARM_FILM) != matrix(FilterPreset.COOL_FADE))
            assertTrue(matrix(FilterPreset.WARM_FILM) != matrix(FilterPreset.ORIGINAL))
            assertTrue(matrix(FilterPreset.COOL_FADE) != matrix(FilterPreset.ORIGINAL))
        }
    }

    @Test
    fun selectingALookCanBeUndoneWithoutDroppingAnExistingCustomEdit() {
        val camera = CameraModel.D53
        val custom = PresetEditState(ProfileEngine.defaults(camera).copy(saturation = 1.7))
        assertNull(custom.selected(camera))
        val warmed = custom.select(camera, FilterPreset.WARM_FILM)
        assertEquals(FilterPreset.WARM_FILM, warmed.selected(camera))
        assertEquals(custom, warmed.select(camera, FilterPreset.WARM_FILM).undo())
        val tuned = warmed.adjust(warmed.parameters.copy(saturation = 1.4))
        assertNull(tuned.selected(camera))
        assertEquals(tuned, tuned.undo())
    }
}
