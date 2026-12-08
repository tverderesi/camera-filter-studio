package dev.thomas.camerafilter

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption

/** Runs before starting Compose, keeping the intermediate conversion available offline and headless. */
internal fun runCameraRecipeCommand(
    arguments: List<String>,
    report: (String) -> Unit = ::println,
    warn: (String) -> Unit = { System.err.println(it) },
): Int {
    if (arguments.size != 2) {
        warn("Usage: --compile-camera-recipe <recipe-file> <new-output-directory>")
        return 2
    }
    return try {
        val contents = Files.newInputStream(Path.of(arguments[0])).use { it.readNBytes(CameraRecipeParser.MAX_BYTES + 1) }
        if (contents.size > CameraRecipeParser.MAX_BYTES) {
            warn("Recipe exceeds ${CameraRecipeParser.MAX_BYTES} bytes")
            return 2
        }
        val parsed = CameraRecipeParser.parse(contents.decodeToString(throwOnInvalidSequence = true))
        if (parsed is CameraRecipeParseResult.Invalid) {
            warn(listOfNotNull(parsed.line?.let { "Line $it" }, parsed.reason).joinToString(": "))
            return 2
        }
        val recipe = (parsed as CameraRecipeParseResult.Valid).recipe
        val outputs = listOf(CameraModel.D53, CameraModel.D72).map(recipe::compile)
        val folder = Path.of(arguments[1])
        Files.createDirectory(folder)
        for (output in outputs) {
            Files.writeString(folder.resolve(output.profile.filename), output.profile.contents, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)
        }
        for (omission in recipe.unsupported.sortedBy { it.key }) warn("Not exported: ${omission.key}")
        for (field in outputs.first().retainedOnlyFields) warn("Retained in recipe only (not exported to PRO/AIR): $field")
        for (output in outputs) {
            for ((field, requested, represented) in output.adjustments) {
                warn("${output.profile.filename}: $field represents $represented (requested $requested)")
            }
            report("Wrote ${output.profile.filename}")
        }
        0
    } catch (_: java.nio.charset.CharacterCodingException) {
        warn("Recipe must be valid UTF-8")
        2
    } catch (error: java.io.IOException) {
        warn("Could not read the recipe or create new outputs: ${error.message}")
        1
    } catch (_: java.nio.file.InvalidPathException) {
        warn("Invalid recipe or output path")
        2
    }
}
