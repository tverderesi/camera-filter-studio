package dev.thomas.camerafilter

import java.awt.image.BufferedImage
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardOpenOption
import javax.imageio.ImageIO

internal fun PhotoPixels.bufferedImage() = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB).also {
    it.setRGB(0, 0, width, height, argb, 0, width)
}

internal data class DesktopPhoto(val pixels: PhotoPixels, val format: PhotoFileFormat?)

private fun PhotoFileFormat.desktopEncoding(): String? = when (this) {
    PhotoFileFormat.JPEG -> "jpeg"
    PhotoFileFormat.PNG -> "png"
    PhotoFileFormat.BMP -> "bmp"
    PhotoFileFormat.TIFF -> "tiff"
    PhotoFileFormat.WEBP -> null
}?.takeIf { ImageIO.getImageWritersByFormatName(it).hasNext() }

internal fun readDesktopPhoto(file: File): DesktopPhoto {
    require(file.isFile && file.length() in 1..(64L * 1024 * 1024))
    requireNotNull(ImageIO.createImageInputStream(file)).use { input ->
        val reader = ImageIO.getImageReaders(input).asSequence().firstOrNull()
            ?: error("Unsupported photo")
        try {
            reader.setInput(input, false, true)
            val detected = PhotoFileFormat.fromDecoderName(reader.formatName)
            // A TIFF can contain an image sequence; don't claim to save all its pages.
            val saveFormat = detected?.takeIf {
                it.desktopEncoding() != null && (it != PhotoFileFormat.TIFF || reader.getNumImages(true) == 1)
            }
            val originalWidth = reader.getWidth(0)
            val originalHeight = reader.getHeight(0)
            require(originalWidth > 0 && originalHeight > 0)
            val stride = (1L + (maxOf(originalWidth, originalHeight) - 1L) / maxPhotoEdge).toInt()
            val parameters = reader.defaultReadParam.apply { setSourceSubsampling(stride, stride, 0, 0) }
            val image = reader.read(0, parameters)
            val width = image.width
            val height = image.height
            require(width in 1..maxPhotoEdge && height in 1..maxPhotoEdge)
            return DesktopPhoto(PhotoPixels(width, height, image.getRGB(0, 0, width, height, null, 0, width)), saveFormat)
        } finally {
            reader.dispose()
        }
    }
}

internal fun writeDesktopPhotoCopy(file: File, source: PhotoPixels, edits: PhotoEdits, format: PhotoFileFormat) {
    val encoding = requireNotNull(format.desktopEncoding()) { "Unsupported output format" }
    require(format.acceptsExtension(file.extension)) { "Output extension does not match the input format" }
    val edited = editPhoto(source, edits)
    val bitmap = if (format == PhotoFileFormat.JPEG || format == PhotoFileFormat.BMP) {
        // JPEG and BMP writers accept RGB, not the editor's default ARGB buffer.
        BufferedImage(edited.width, edited.height, BufferedImage.TYPE_INT_RGB).also {
            it.setRGB(0, 0, edited.width, edited.height, edited.argb, 0, edited.width)
        }
    } else edited.bufferedImage()
    // CREATE_NEW is atomic and fails on existing content, hard links, and symlinks.
    Files.newOutputStream(file.toPath(), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE).use {
        check(ImageIO.write(bitmap, encoding, it))
    }
}
