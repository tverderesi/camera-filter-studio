package dev.thomas.camerafilter

internal data class PrivatePresetGroup(val collection: String, val presets: List<PrivatePreset>)

private val variantSuffix = Regex("[+-]+$")

internal fun groupPrivatePresets(presets: List<PrivatePreset>, query: String): List<PrivatePresetGroup> {
    val text = query.trim()
    val variant = variantSuffix.find(text)
    val nameQuery = variant?.let { text.substring(0, it.range.first).trimEnd() } ?: text
    return presets.asSequence()
        .filter { preset ->
            matchesFilmPreset(nameQuery, preset.name, preset.collection) &&
                (variant == null || variantSuffix.find(preset.name)?.value == variant.value)
        }
        .groupBy(PrivatePreset::collection)
        .map { (label, matches) -> PrivatePresetGroup(label, matches) }
        .sortedBy { it.collection.lowercase() }
}

internal fun PrivatePresetGroup.defaultOpen(query: String, selected: PrivatePreset?): Boolean =
    query.isNotBlank() || (selected != null && selected in presets)
