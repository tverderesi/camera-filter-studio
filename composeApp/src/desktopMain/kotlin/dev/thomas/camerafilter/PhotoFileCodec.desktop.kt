package dev.thomas.camerafilter

import java.awt.image.BufferedImage
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardOpenOption
import javax.imageio.ImageIO

internal fun PhotoPixels.bufferedImage() = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB).also {
    it.setRGB(0, 0, width, height, argb, 0, width)
}

internal fun readDesktopPhoto(file: File): PhotoPixels {
    require(file.isFile && file.length() in 1..(64L * 1024 * 1024))
    requireNotNull(ImageIO.createImageInputStream(file)).use { input ->
        val reader = ImageIO.getImageReaders(input).asSequence().firstOrNull()
            ?: error("Unsupported photo")
        try {
            reader.setInput(input, true, true)
            val originalWidth = reader.getWidth(0)
            val originalHeight = reader.getHeight(0)
            require(originalWidth > 0 && originalHeight > 0)
            val stride = (1L + (maxOf(originalWidth, originalHeight) - 1L) / maxPhotoEdge).toInt()
            val parameters = reader.defaultReadParam.apply { setSourceSubsampling(stride, stride, 0, 0) }
            val image = reader.read(0, parameters)
            val width = image.width
            val height = image.height
            require(width in 1..maxPhotoEdge && height in 1..maxPhotoEdge)
            return PhotoPixels(width, height, image.getRGB(0, 0, width, height, null, 0, width))
        } finally {
            reader.dispose()
        }
    }
}

internal fun writeDesktopPhotoCopy(file: File, source: PhotoPixels, edits: PhotoEdits) {
    val bitmap = editPhoto(source, edits).bufferedImage()
    // CREATE_NEW is atomic and fails on existing content, hard links, and symlinks.
    Files.newOutputStream(file.toPath(), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE).use {
        check(ImageIO.write(bitmap, "png", it))
    }
}
