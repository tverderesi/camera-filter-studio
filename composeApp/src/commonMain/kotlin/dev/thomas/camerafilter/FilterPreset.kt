package dev.thomas.camerafilter

/** Starting looks expressed in the existing profile format, never separate camera LUTs. */
internal enum class FilterPreset {
    ORIGINAL, WARM_FILM, COOL_FADE, MONO;

    fun parameters(camera: CameraModel): FilterParameters {
        val neutral = ProfileEngine.defaults(camera)
        val air = camera.family == ProfileFamily.AIR
        return when (this) {
            ORIGINAL -> neutral
            WARM_FILM -> neutral.copy(
                brightness = neutral.brightness + 8,
                contrast = if (air) 141.0 else 1.1,
                saturation = 1.2,
                hue = 5,
                gammaR = 1.1,
                gammaB = 0.9,
            )
            COOL_FADE -> neutral.copy(
                brightness = neutral.brightness + 14,
                contrast = if (air) 115.0 else 0.9,
                saturation = 0.7,
                hue = if (air) -10 else 350,
                gammaR = 0.9,
                gammaB = 1.1,
            )
            MONO -> neutral.copy(saturation = 0.0)
        }
    }
}

/** Undo restores exactly the values before the latest preset, not the preceding preset by name. */
internal data class PresetEditState(
    val parameters: FilterParameters,
    val beforePreset: FilterParameters? = null,
) {
    fun select(camera: CameraModel, preset: FilterPreset): PresetEditState {
        val next = preset.parameters(camera)
        return if (next == parameters) this else PresetEditState(next, parameters)
    }

    fun undo() = beforePreset?.let { PresetEditState(it) } ?: this

    // A manual edit starts a new custom look; Undo preset cannot discard those later edits.
    fun adjust(next: FilterParameters) = if (next == parameters) this else PresetEditState(next)

    fun selected(camera: CameraModel) = FilterPreset.entries.firstOrNull { it.parameters(camera) == parameters }
}
