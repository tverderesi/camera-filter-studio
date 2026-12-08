package dev.thomas.camerafilter

import kotlin.math.roundToInt

internal const val maxPhotoEdge = 3072
private const val previewEdge = 520

internal enum class PhotoCrop(val horizontal: Int = 0, val vertical: Int = 0) {
    ORIGINAL, SQUARE(1, 1), PORTRAIT(4, 5), LANDSCAPE(16, 9),
}

internal data class PhotoEdits(
    val crop: PhotoCrop = PhotoCrop.ORIGINAL,
    val quarterTurns: Int = 0,
    val brightness: Int = 0,
    val saturation: Int = 100,
    val film: FilterPreset = FilterPreset.ORIGINAL,
    val privatePreset: PrivatePreset? = null,
) {
    init {
        require(quarterTurns in 0..3 && brightness in -60..60 && saturation in 0..200)
    }

    fun rotate(offset: Int) = copy(quarterTurns = (quarterTurns + offset).mod(4))
}

internal class PhotoPixels(val width: Int, val height: Int, val argb: IntArray) {
    init { require(width in 1..maxPhotoEdge && height in 1..maxPhotoEdge && argb.size == width * height) }
}

internal data class PhotoSize(val width: Int, val height: Int)

internal fun boundedPhotoSize(width: Int, height: Int, maxEdge: Int = maxPhotoEdge): PhotoSize {
    require(width > 0 && height > 0 && maxEdge in 1..maxPhotoEdge)
    val scale = minOf(1.0, maxEdge.toDouble() / maxOf(width, height))
    return PhotoSize((width * scale).roundToInt().coerceAtLeast(1), (height * scale).roundToInt().coerceAtLeast(1))
}

internal fun editPhoto(source: PhotoPixels, edits: PhotoEdits, preview: Boolean = false): PhotoPixels {
    val turns = edits.quarterTurns
    val rotatedWidth = if (turns % 2 == 0) source.width else source.height
    val rotatedHeight = if (turns % 2 == 0) source.height else source.width
    val crop = edits.crop
    val horizontal = crop.horizontal
    val vertical = crop.vertical
    val cropWidth = if (crop == PhotoCrop.ORIGINAL) rotatedWidth
        else minOf(rotatedWidth, (rotatedHeight * horizontal / vertical).coerceAtLeast(1))
    val cropHeight = if (crop == PhotoCrop.ORIGINAL) rotatedHeight
        else minOf(rotatedHeight, (rotatedWidth * vertical / horizontal).coerceAtLeast(1))
    val left = (rotatedWidth - cropWidth) / 2
    val top = (rotatedHeight - cropHeight) / 2
    val (width, height) = if (preview) boundedPhotoSize(cropWidth, cropHeight, previewEdge) else PhotoSize(cropWidth, cropHeight)
    val pixels = IntArray(width * height)
    val s = edits.saturation / 100.0
    val brightness = edits.brightness
    val film = edits.privatePreset?.let { PhotoFilm.build(it.recipe) } ?: PhotoFilm.build(edits.film)
    for (dy in 0 until height) {
        val y = top + dy * cropHeight / height
        for (dx in 0 until width) {
            val x = left + dx * cropWidth / width
            val sourceIndex = when (turns) {
                1 -> (source.height - 1 - x) * source.width + y
                2 -> (source.height - 1 - y) * source.width + (source.width - 1 - x)
                3 -> x * source.width + (source.width - 1 - y)
                else -> y * source.width + x
            }
            val original = source.argb[sourceIndex]
            val pixel = film?.applyTo(original) ?: original
            pixels[dy * width + dx] = if (edits.saturation == 100 && brightness == 0) pixel else {
                val r = (pixel ushr 16) and 255
                val g = (pixel ushr 8) and 255
                val b = pixel and 255
                val luminance = r * 0.2126 + g * 0.7152 + b * 0.0722
                fun channel(value: Int) = (luminance + (value - luminance) * s + brightness).roundToInt().coerceIn(0, 255)
                (pixel and -0x1000000) or (channel(r) shl 16) or (channel(g) shl 8) or channel(b)
            }
        }
    }
    return PhotoPixels(width, height, pixels)
}
