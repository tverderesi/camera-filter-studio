package dev.thomas.camerafilter

import kotlin.test.*

class ProfileEngineTest {
    @Test fun proNeutralShape() {
        val result = ProfileEngine.generate(CameraModel.D53, FilterParameters.PRO_DEFAULT)
        assertEquals("0, 1.00, 1.00, 0, 1.00, 1.00, 1.00", result.contents.lineSequence().first())
        assertEquals(listOf(1024,0,0,0,1024,0,0,0,1024), result.matrix)
        assertEquals((0..255).toList(), result.redLut)
        assertEquals(7, result.contents.trimEnd().lines().size)
    }
    @Test fun airNeutralShape() {
        val result = ProfileEngine.generate(CameraModel.D72, FilterParameters.AIR_DEFAULT)
        assertEquals("128, 128, 1.00, 0, 1.00, 1.00, 1.00", result.contents.lineSequence().first())
        assertEquals(listOf(256,0,0,0,256,0,0,0,256), result.matrix)
        assertEquals(1024, result.redLut.size)
        assertEquals(28, result.contents.trimEnd().lines().size)
    }
    @Test fun roundTripBothFormats() = listOf(CameraModel.D53, CameraModel.D72).forEach { camera ->
        val generated = ProfileEngine.generate(camera, ProfileEngine.defaults(camera))
        val parsed = assertIs<ParseResult.Success>(ProfileParser.parse(generated.filename, generated.contents)).profile
        assertEquals(generated.format, parsed.format); assertEquals(generated.matrix, parsed.matrix); assertEquals(generated.redLut, parsed.redLut)
    }
    @Test fun malformedIsError() { assertIs<ParseResult.Error>(ProfileParser.parse("bad.pro", "nope")) }
    @Test fun rejectsMalformedValues() {
        val valid = ProfileEngine.generate(CameraModel.D53, FilterParameters.PRO_DEFAULT).contents
        assertIs<ParseResult.Error>(ProfileParser.parse("bad.pro", valid.replaceFirst("1.00", "NaN")))
        assertIs<ParseResult.Error>(ProfileParser.parse("bad.pro", valid.replaceFirst("1024", "9999")))
        assertIs<ParseResult.Error>(ProfileParser.parse("bad.pro", valid.replaceFirst("1024", "1024.5")))
    }

    @Test fun importSupportsCrLfAndBom() {
        val valid = ProfileEngine.generate(CameraModel.D72, FilterParameters.AIR_DEFAULT).contents
        assertIs<ParseResult.Success>(ProfileParser.parse("camera.AIR", "\uFEFF" + valid.replace("\n", "\r\n")))
    }

    @Test fun cameraMappings() { assertTrue(CameraModel.entries.take(4).all { it.format == ProfileFormat.PRO }); assertTrue(CameraModel.entries.takeLast(2).all { it.format == ProfileFormat.AIR }) }
}
