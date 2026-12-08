package dev.thomas.camerafilter

/** Starting looks expressed in the existing profile format, never separate camera LUTs. */
internal enum class FilterPreset(val filmReference: String? = null) {
    ORIGINAL,
    BRIGHT_EDITORIAL,
    WARM_FILM("Kodak Portra 400"),
    COOL_FADE,
    VIVID_COLOR("Fujichrome Velvia 50"),
    MONO,
    HARD_MONO("Kodak Tri-X 400");

    fun parameters(camera: CameraModel): FilterParameters {
        val neutral = ProfileEngine.defaults(camera)
        val air = camera.family == ProfileFamily.AIR
        return when (this) {
            ORIGINAL -> neutral
            BRIGHT_EDITORIAL -> neutral.copy(
                brightness = neutral.brightness + 24,
                contrast = if (air) 154.0 else 1.2,
                saturation = 0.9,
            )
            WARM_FILM -> neutral.copy(
                brightness = neutral.brightness + 8,
                contrast = if (air) 141.0 else 1.1,
                saturation = 1.0,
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
            VIVID_COLOR -> neutral.copy(
                brightness = neutral.brightness - 5,
                contrast = if (air) 166.0 else 1.3,
                saturation = 1.6,
            )
            MONO -> neutral.copy(saturation = 0.0)
            HARD_MONO -> neutral.copy(
                brightness = neutral.brightness - 7,
                contrast = if (air) 179.0 else 1.4,
                saturation = 0.0,
            )
        }
    }
}

/** Undo restores exactly the values before the latest preset, not the preceding preset by name. */
internal data class PresetEditState(
    val parameters: FilterParameters,
    val beforePreset: FilterParameters? = null,
    val privatePreset: PrivatePreset? = null,
    val beforePrivatePreset: PrivatePreset? = null,
) {
    fun select(camera: CameraModel, preset: FilterPreset): PresetEditState {
        val next = preset.parameters(camera)
        return if (next == parameters && privatePreset == null) this else PresetEditState(next, parameters, beforePrivatePreset = privatePreset)
    }

    fun select(camera: CameraModel, preset: PrivatePreset) =
        if (preset == privatePreset) this
        else PresetEditState(preset.recipe.compile(camera).parameters, parameters, preset, privatePreset)

    fun undo() = beforePreset?.let { PresetEditState(it, privatePreset = beforePrivatePreset) } ?: this

    // A manual edit starts a new custom look; Undo preset cannot discard those later edits.
    fun adjust(next: FilterParameters) = if (next == parameters) this else PresetEditState(next)

    fun selected(camera: CameraModel) = if (privatePreset != null) null else FilterPreset.entries.firstOrNull { it.parameters(camera) == parameters }
}

internal enum class EditorTab { EDITOR, PHOTO }

internal data class ProfileEditorState(
    val camera: CameraModel = CameraModel.D53,
    val tab: EditorTab = EditorTab.EDITOR,
    val edit: PresetEditState = PresetEditState(ProfileEngine.defaults(camera)),
) {
    fun show(next: EditorTab) = copy(tab = next)
    fun chooseCamera(next: CameraModel) = copy(camera = next, edit = PresetEditState(ProfileEngine.defaults(next)))
    fun load(next: CameraModel, parameters: FilterParameters) = copy(camera = next, edit = PresetEditState(parameters))
}
