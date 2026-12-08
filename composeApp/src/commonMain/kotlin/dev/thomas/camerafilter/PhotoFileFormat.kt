package dev.thomas.camerafilter

/** Detected by the decoder, never by the source filename or the document provider's MIME hint. */
internal enum class PhotoFileFormat(
    val mime: String,
    val extension: String,
    private vararg val aliases: String,
) {
    JPEG("image/jpeg", "jpg", "jpeg", "jpe"),
    PNG("image/png", "png"),
    WEBP("image/webp", "webp"),
    BMP("image/bmp", "bmp"),
    TIFF("image/tiff", "tiff", "tif");

    fun acceptsExtension(value: String) = value.equals(extension, ignoreCase = true) ||
        aliases.any { it.equals(value, ignoreCase = true) }

    fun editedFilename(sourceName: String?): String {
        val name = sourceName.orEmpty().substringBeforeLast('.', sourceName.orEmpty()).map { char ->
            if (char.isISOControl() || char in "/\\:*?\"<>|") '_' else char
        }.joinToString("").trim().trim('.').take(100).ifBlank { "camera-photo" }
        return "$name-edited.$extension"
    }

    companion object {
        fun fromMime(mime: String?) = entries.firstOrNull { it.mime == mime?.lowercase() }
        fun fromDecoderName(name: String) = entries.firstOrNull { it.acceptsExtension(name) }
    }
}
