package dev.thomas.camerafilter

import java.awt.image.BufferedImage
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class PhotoFileCodecTest {
    @Test
    fun opensLocalPngAndWritesAnIndependentCroppedCopy() {
        val scratch = Files.createTempDirectory("camera-photo-fixture").toFile()
        try {
            val original = scratch.resolve("fixture.png")
            val source = PhotoPixels(4, 2, IntArray(8) { 0x82224466.toInt() + it })
            assertTrue(ImageIO.write(source.bufferedImage(), "png", original))
            val before = original.readBytes()
            val read = readDesktopPhoto(original)
            assertEquals(PhotoFileFormat.PNG, read.format)
            assertContentEquals(source.argb, read.pixels.argb)
            val copy = scratch.resolve("fixture-edited.png")
            val edits = PhotoEdits(crop = PhotoCrop.SQUARE, quarterTurns = 1, saturation = 0)
            writeDesktopPhotoCopy(copy, read.pixels, edits, PhotoFileFormat.PNG)
            val exported = readDesktopPhoto(copy).pixels
            assertEquals(2, exported.width)
            assertEquals(2, exported.height)
            assertTrue(exported.argb.all { (it and 255) == ((it shr 16) and 255) && (it ushr 24) == 0x82 })
            assertContentEquals(before, original.readBytes())
            assertFailsWith<FileAlreadyExistsException> { writeDesktopPhotoCopy(original, read.pixels, edits, PhotoFileFormat.PNG) }
            assertContentEquals(before, original.readBytes())
        } finally {
            scratch.deleteRecursively()
        }
    }

    @Test
    fun jpegDetectedByBytesIsNeverWrittenAsPngOrOverwritten() {
        val scratch = Files.createTempDirectory("camera-photo-jpeg").toFile()
        try {
            val mislabeled = scratch.resolve("fixture.png")
            val image = BufferedImage(8, 4, BufferedImage.TYPE_INT_RGB)
            repeat(image.width) { x -> repeat(image.height) { y -> image.setRGB(x, y, 0x882244) } }
            assertTrue(ImageIO.write(image, "jpeg", mislabeled))
            val before = mislabeled.readBytes()
            val opened = readDesktopPhoto(mislabeled)
            assertEquals(PhotoFileFormat.JPEG, opened.format)
            val wrong = scratch.resolve("wrong.png")
            assertFailsWith<IllegalArgumentException> {
                writeDesktopPhotoCopy(wrong, opened.pixels, PhotoEdits(), PhotoFileFormat.JPEG)
            }
            assertTrue(!wrong.exists())
            val copy = scratch.resolve(PhotoFileFormat.JPEG.editedFilename(mislabeled.name))
            val edits = PhotoEdits(quarterTurns = 1)
            writeDesktopPhotoCopy(copy, opened.pixels, edits, PhotoFileFormat.JPEG)
            assertContentEquals(byteArrayOf(0xFF.toByte(), 0xD8.toByte()), copy.readBytes().take(2).toByteArray())
            val saved = readDesktopPhoto(copy)
            assertEquals(PhotoFileFormat.JPEG, saved.format)
            assertEquals(4, saved.pixels.width)
            assertEquals(8, saved.pixels.height)
            assertContentEquals(before, mislabeled.readBytes())
            assertFailsWith<FileAlreadyExistsException> {
                writeDesktopPhotoCopy(copy, opened.pixels, edits, PhotoFileFormat.JPEG)
            }
        } finally {
            scratch.deleteRecursively()
        }
    }

    @Test
    fun bmpAndSinglePageTiffKeepTheirOwnEncodings() {
        val scratch = Files.createTempDirectory("camera-photo-codecs").toFile()
        try {
            for (format in listOf(PhotoFileFormat.BMP, PhotoFileFormat.TIFF)) {
                val input = scratch.resolve("original.${format.extension}")
                val image = BufferedImage(3, 2, BufferedImage.TYPE_INT_RGB)
                assertTrue(ImageIO.write(image, format.extension, input))
                val opened = readDesktopPhoto(input)
                assertEquals(format, opened.format)
                val copy = scratch.resolve(format.editedFilename(input.name))
                writeDesktopPhotoCopy(copy, opened.pixels, PhotoEdits(quarterTurns = 1), format)
                assertEquals(format, readDesktopPhoto(copy).format)
                assertEquals(2, readDesktopPhoto(copy).pixels.width)
            }
        } finally {
            scratch.deleteRecursively()
        }
    }

    @Test
    fun unsupportedDecodedGifHasNoSaveFormat() {
        val scratch = Files.createTempDirectory("camera-photo-gif").toFile()
        try {
            val file = scratch.resolve("sprite.gif")
            assertTrue(ImageIO.write(BufferedImage(2, 2, BufferedImage.TYPE_BYTE_INDEXED), "gif", file))
            assertEquals(null, readDesktopPhoto(file).format)
        } finally {
            scratch.deleteRecursively()
        }
    }

}
