package dev.thomas.camerafilter

internal data class PrivatePreset(val name: String, val collection: String, val recipe: CameraRecipe)

internal object PrivatePresetPack {
    const val MAX_BYTES = 2 * 1024 * 1024
    private const val MAX_PRESETS = 1000
    private const val HEADER = "camera-preset-pack/v1"

    fun parse(content: String): List<PrivatePreset> {
        require(content.length <= MAX_BYTES && content.encodeToByteArray().size <= MAX_BYTES)
        val lines = content.removePrefix("\uFEFF").lineSequence().iterator()
        require(lines.hasNext() && lines.next() == HEADER)
        val presets = linkedSetOf<PrivatePreset>()
        var count = 0
        while (lines.hasNext()) {
            val line = lines.next()
            if (line.isEmpty()) continue
            require(++count <= MAX_PRESETS)
            val fields = line.split('\t')
            require(fields.size == 2 && fields.all { it.length in 1..160 && it == it.trim() && it.none { ch -> ch.code in 0..31 || ch.code in 127..159 } })
            val recipe = buildString {
                while (lines.hasNext()) {
                    val part = lines.next()
                    if (part == "---") return@buildString
                    appendLine(part)
                    require(length <= CameraRecipeParser.MAX_BYTES)
                }
                error("Unterminated preset")
            }
            val parsed = CameraRecipeParser.parse(recipe) as? CameraRecipeParseResult.Valid ?: error("Invalid camera recipe")
            presets += PrivatePreset(fields[0], fields[1], parsed.recipe)
        }
        require(presets.isNotEmpty())
        return presets.toList()
    }

    fun merge(existing: List<PrivatePreset>, imported: List<PrivatePreset>): List<PrivatePreset> {
        val result = (existing + imported).distinct()
        require(result.size <= MAX_PRESETS && encode(result).encodeToByteArray().size <= MAX_BYTES)
        return result
    }

    fun encode(presets: List<PrivatePreset>): String = buildString {
        appendLine(HEADER)
        for (preset in presets) {
            append(preset.name)
            append('\t')
            appendLine(preset.collection)
            append(preset.recipe.serialize())
            appendLine("---")
        }
    }
}
