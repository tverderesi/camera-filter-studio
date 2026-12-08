package dev.thomas.camerafilter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class CameraRecipeTest {
    @Test
    fun neutralMatchesExistingFormatsByteForByte() {
        val recipe = parseRecipe(SYNTHETIC_NEUTRAL_RECIPE)
        for (camera in CameraModel.entries) {
            val compiled = recipe.compile(camera)
            assertEquals(ProfileEngine.generate(camera, ProfileEngine.defaults(camera)), compiled.profile)
            assertTrue(compiled.adjustments.isEmpty())
        }
    }

    @Test
    fun retainedFieldsRoundTripWithoutChangingNativeFiles() {
        val base = parseRecipe(SYNTHETIC_NEUTRAL_RECIPE)
        val look = CameraRecipeLook(
            curves = RecipeCurveChannel.entries.associateWith { channel ->
                RecipeCurve(listOf(RecipePoint(0, channel.ordinal), RecipePoint(32_767, 40_000), RecipePoint(65_535, 65_535)))
            },
            bands = RecipeColorBand.entries.associateWith { band -> RecipeHsl(-band.ordinal, 20, 0) },
            splitTone = RecipeSplitTone(210, 25, 45, 12, -5),
            grain = RecipeGrain(38, 50, 62),
            source = RecipeSource("Synthetic DCP label = café", "version 3"),
        )
        val richer = base.copy(look = look, unsupported = setOf(RecipeOmission.GRAIN, RecipeOmission.LOCAL_MASKS))
        assertEquals(richer, parseRecipe(richer.serialize()))
        assertEquals(richer.serialize(), parseRecipe(richer.serialize()).serialize())
        for (camera in CameraModel.entries) {
            val compiled = richer.compile(camera)
            assertEquals(base.compile(camera).profile, compiled.profile)
            assertEquals(16, compiled.retainedOnlyFields.size)
            assertTrue("curve.blue" in compiled.retainedOnlyFields)
            assertTrue("hsl.magenta" in compiled.retainedOnlyFields)
            assertTrue("source.profile" in compiled.retainedOnlyFields)
            assertEquals(richer.unsupported, compiled.unsupported)
        }
    }

    @Test
    fun appliesDocumentedFamilyQuantizationAndExportsThroughNativeParser() {
        val base = parseRecipe(SYNTHETIC_NEUTRAL_RECIPE)
        val recipe = base.copy(brightness = -.47, contrast = 2.0, hue = -8.0, saturation = 1.37, gammaR = 1.36)
        val pro = recipe.compile(CameraModel.D53)
        val air = recipe.compile(CameraModel.D72)
        assertEquals(-120, pro.parameters.brightness)
        assertEquals(352, pro.parameters.hue)
        assertEquals(1.4, pro.parameters.saturation)
        assertEquals(68, air.parameters.brightness)
        assertEquals(-10, air.parameters.hue)
        assertEquals(1.37, air.parameters.saturation)
        assertEquals(255.0, air.parameters.contrast)
        assertEquals(1.4, pro.parameters.gammaR)
        assertEquals(pro.parameters.gammaR, air.parameters.gammaR)
        assertEquals(setOf("brightness", "saturation", "gamma-r"), pro.adjustments.map { it.field }.toSet())
        assertEquals(setOf("brightness", "contrast", "hue", "gamma-r"), air.adjustments.map { it.field }.toSet())
        for (compiled in listOf(pro, air)) {
            val parsed = assertIs<ParseResult.Success>(ProfileParser.parse(compiled.profile.filename, compiled.profile.contents))
            assertEquals(compiled.parameters, parsed.profile.parameters)
        }
    }

    @Test
    fun extremeSharedValuesAreInBoundsAndNoHiddenColorTransformsAreApplied() {
        val recipe = parseRecipe(SYNTHETIC_NEUTRAL_RECIPE)
        assertEquals(-255, recipe.copy(brightness = -1.0).compile(CameraModel.D53).parameters.brightness)
        assertEquals(255, recipe.copy(brightness = 1.0).compile(CameraModel.D53).parameters.brightness)
        assertEquals(0, recipe.copy(brightness = -1.0).compile(CameraModel.D72).parameters.brightness)
        assertEquals(255, recipe.copy(brightness = 1.0).compile(CameraModel.D72).parameters.brightness)
        assertEquals(180, recipe.copy(hue = -180.0).compile(CameraModel.D53).parameters.hue)
        assertEquals(-180, recipe.copy(hue = -180.0).compile(CameraModel.D72).parameters.hue)
        val accents = recipe.copy(brightness = Double.MIN_VALUE, hue = -0.0)
        assertEquals(accents, parseRecipe(accents.serialize()))
        assertNotEquals(recipe, accents)
    }

    @Test
    fun rejectsInvalidVersionsDuplicateFieldsAndOutOfRangeData() {
        val v1 = SYNTHETIC_NEUTRAL_RECIPE
        val invalid = listOf(
            v1.replace("v1", "v2"), v1.replace("gamma-g = 1\n", ""), v1 + "gamma-g = 0.5\n",
            v1.replace("saturation = 1", "saturation = 2.0001"), v1.replace("hue = 0", "hue = -181"),
            v1.replace("hue = 0", "hue = NaN"), v1.replace("hue = 0", "hue = 1e999"),
            v1.replace("hue = 0", "hue = 1e-999"), v1 + "unsupported = grain, grain\n",
            v1 + "unsupported = arbitrary-engine-instruction\n", v1 + "run = now\n",
            v1 + "curve.master = 0,0; 0,400; 65535,65535\n",
            v1 + "curve.blue = 0,0; 65535,65536\n",
            v1 + "curve.unknown = 0,0; 65535,65535\n",
            v1 + "hsl.aqua = 0,101,0\n", v1 + "hsl.indigo = 0,0,0\n",
            v1 + "split-tone = 361,0,0,0,0\n", v1 + "grain = 20,10\n",
            v1 + "source.profile = ${"é".repeat(129)}\n", v1 + "source.profile = x\u0000y\n",
            v1 + "source.process = copy\nsource.process = duplicate\n", v1 + " ".repeat(8192),
        )
        invalid.forEach { assertIs<CameraRecipeParseResult.Invalid>(CameraRecipeParser.parse(it), it.take(150)) }
        assertEquals(parseRecipe(v1), parseRecipe("\uFEFF" + v1.replace("\n", "\r\n")))
    }
}

internal val SYNTHETIC_NEUTRAL_RECIPE = """
    camera-recipe/v1
    brightness = 0
    contrast = 1
    saturation = 1
    hue = 0
    gamma-r = 1
    gamma-g = 1
    gamma-b = 1
""".trimIndent() + "\n"

private fun parseRecipe(input: String) = assertIs<CameraRecipeParseResult.Valid>(CameraRecipeParser.parse(input)).recipe
