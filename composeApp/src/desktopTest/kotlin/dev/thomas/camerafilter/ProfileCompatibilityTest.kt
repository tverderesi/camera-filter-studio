package dev.thomas.camerafilter

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

class ProfileCompatibilityTest {
    @Test fun matchesOriginalWebsiteByteForByteForBothFamilies() {
        val pro = FilterParameters(-20, 1.3, .85, 15, 1.2, 1.1, .9)
        val air = FilterParameters(110, 140.0, .85, -15, 1.2, 1.1, .9)
        CameraModel.entries.forEach { camera ->
            val format = camera.format.extension
            val combined = if (camera.format == ProfileFormat.PRO) pro else air
            listOf("default" to ProfileEngine.defaults(camera), "combined" to combined).forEach { (fixture, parameters) ->
                val name = "$format-$fixture.$format"
                val bytes = assertNotNull(javaClass.getResourceAsStream("/$name")).use { it.readBytes() }
                val generated = ProfileEngine.generate(camera, parameters)
                assertContentEquals(bytes, generated.contents.encodeToByteArray(), "${camera.displayName} $fixture")
                assertIs<ParseResult.Success>(ProfileParser.parse(generated.filename, generated.contents))
            }
        }
    }
}
