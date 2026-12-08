package dev.thomas.camerafilter

/** A photo interpretation of the same look, with fixed RGB coefficients regardless of camera selection. */
internal class PhotoFilm private constructor(
    private val matrix: IntArray,
    private val red: IntArray,
    private val green: IntArray,
    private val blue: IntArray,
) {
    fun applyTo(argb: Int): Int {
        val r = argb ushr 16 and 255
        val g = argb ushr 8 and 255
        val b = argb and 255
        val transformedRed = red[channel(0, r, g, b)]
        val transformedGreen = green[channel(3, r, g, b)]
        val transformedBlue = blue[channel(6, r, g, b)]
        return (argb and -0x1000000) or (transformedRed shl 16) or (transformedGreen shl 8) or transformedBlue
    }

    private fun channel(row: Int, r: Int, g: Int, b: Int): Int =
        ((matrix[row] * r + matrix[row + 1] * g + matrix[row + 2] * b + 512) shr 10).coerceIn(0, 255)

    companion object {
        fun build(preset: FilterPreset): PhotoFilm? {
            if (preset == FilterPreset.ORIGINAL) return null
            return fromProfile(ProfileEngine.generate(CameraModel.D53, preset.parameters(CameraModel.D53)))
        }

        fun build(recipe: CameraRecipe): PhotoFilm = fromProfile(recipe.compile(CameraModel.D53).profile)

        private fun fromProfile(profile: GeneratedProfile) =
            PhotoFilm(profile.matrix.toIntArray(), profile.redLut.toIntArray(), profile.greenLut.toIntArray(), profile.blueLut.toIntArray())
    }
}
