package dev.thomas.camerafilter

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class CameraRecipeCommandTest {
    @Test
    fun writesBothOutputsWarnsAndWillNotOverwrite() {
        val root = Files.createTempDirectory("camera-recipe-test").toFile()
        try {
            val input = root.resolve("synthetic.recipe")
            input.writeText(SYNTHETIC_NEUTRAL_RECIPE.replace("hue = 0", "hue = -8") +
                "curve.master = 0,0; 65535,65535\nunsupported = local-masks\n")
            val output = root.resolve("compiled")
            val reports = mutableListOf<String>()
            val warnings = mutableListOf<String>()
            assertEquals(0, runCameraRecipeCommand(listOf(input.path, output.path), reports::add, warnings::add))
            for (name in listOf("camera.pro", "camera.air")) {
                assertIs<ParseResult.Success>(ProfileParser.parse(name, output.resolve(name).readText()))
            }
            assertEquals(listOf("Wrote camera.pro", "Wrote camera.air"), reports)
            assertTrue(warnings.any { "curve.master" in it && "not exported" in it })
            assertTrue(warnings.any { "local-masks" in it && "Not exported" in it })
            assertTrue(warnings.any { "camera.air" in it && "hue" in it })
            val existing = output.resolve("camera.pro")
            val saved = existing.readText()
            input.writeText(SYNTHETIC_NEUTRAL_RECIPE)
            assertEquals(1, runCameraRecipeCommand(listOf(input.path, output.path), {}, {}))
            assertEquals(saved, existing.readText())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun rejectsBadInputBeforeCreatingTheOutputDirectory() {
        val root = Files.createTempDirectory("camera-recipe-invalid").toFile()
        try {
            val input = root.resolve("invalid.recipe")
            val output = root.resolve("do-not-create")
            for (data in listOf(byteArrayOf(-1, -2), ByteArray(8200), "bad version".encodeToByteArray())) {
                input.writeBytes(data)
                assertEquals(2, runCameraRecipeCommand(listOf(input.path, output.path), {}, {}))
                assertFalse(output.exists())
            }
        } finally {
            root.deleteRecursively()
        }
    }
}
