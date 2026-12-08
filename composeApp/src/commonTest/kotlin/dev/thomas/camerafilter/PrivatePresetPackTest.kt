package dev.thomas.camerafilter

import kotlin.test.*

class PrivatePresetPackTest {
    private val base = CameraRecipe(0.2, 1.1, 0.8, 0.0, 1.2, 1.0, 0.9)
    private val first = PrivatePreset("Dusk ++", "Night", base)
    private val other = PrivatePreset("Dusk --", "Night", base.copy(brightness = -0.1))

    @Test fun roundTripsUnicodeAndKeepsVariantsDistinctAfterRepeatedImport() {
        val third = first.copy(name = "São João")
        val presets = listOf(first, other, third)
        val decoded = PrivatePresetPack.parse(PrivatePresetPack.encode(presets))
        assertEquals(presets, decoded)
        assertEquals(presets, PrivatePresetPack.merge(presets, decoded))
    }

    @Test fun rejectsInvalidPacksBeforeReturningAnyPreset() {
        val valid = PrivatePresetPack.encode(listOf(first))
        assertFails { PrivatePresetPack.parse(valid.replace("brightness = 0.2", "brightness = NaN")) }
        assertFails { PrivatePresetPack.parse(valid.removeSuffix("---\n")) }
        assertFails { PrivatePresetPack.parse(valid.replace("Night", "\u0000")) }
        assertFails { PrivatePresetPack.parse("x".repeat(PrivatePresetPack.MAX_BYTES + 1)) }
    }

    @Test fun cameraAndPhotoUseTheSameImportedRecipeWithoutEditingOriginal() {
        val camera = CameraModel.D72
        val initial = PresetEditState(ProfileEngine.defaults(camera))
        val applied = initial.select(camera, first)
        assertEquals(first.recipe.compile(camera).parameters, applied.parameters)
        assertEquals(first, applied.privatePreset)
        assertEquals(initial, applied.undo())

        val original = intArrayOf(0xff503d15.toInt())
        val source = PhotoPixels(1, 1, original.copyOf())
        val edited = editPhoto(source, PhotoEdits(privatePreset = first))
        assertNotEquals(original[0], edited.argb[0])
        assertContentEquals(original, source.argb)
        assertEquals(PhotoFilm.build(first.recipe).applyTo(original[0]), edited.argb[0])
    }
    @Test fun collectionAccordionsKeepVariantsTogetherAndOpenMatches() {
        val neutral = first.copy(name = "Dusk")
        val canon = first.copy(name = "Blue hour ++", collection = "Night-Tungsten Canon")
        val stock = listOf(first, other, neutral, canon)
        val groups = groupPrivatePresets(stock, "")
        assertEquals(listOf("Night", "Night-Tungsten Canon"), groups.map { it.collection })
        assertEquals(listOf(first, other, neutral), groups.first().presets)
        assertFalse(groups.first().defaultOpen("", null))
        assertTrue(groups.first().defaultOpen("", other))
        assertEquals(listOf(first), groupPrivatePresets(stock, "Dusk ++").single().presets)
        val match = groupPrivatePresets(stock, "night-tungsten").single()
        assertEquals(listOf(canon), match.presets)
        assertTrue(match.defaultOpen("night-tungsten", null))
        assertTrue(groupPrivatePresets(stock, "Dusk +").isEmpty())
    }
}
