package dev.thomas.camerafilter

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
            val source = PhotoPixels(4, 2, IntArray(8) { 0xFF224466.toInt() + it })
            assertTrue(ImageIO.write(source.bufferedImage(), "png", original))
            val before = original.readBytes()
            val read = readDesktopPhoto(original)
            assertContentEquals(source.argb, read.argb)
            val copy = scratch.resolve("fixture-edited.png")
            val edits = PhotoEdits(crop = PhotoCrop.SQUARE, quarterTurns = 1, saturation = 0)
            writeDesktopPhotoCopy(copy, read, edits)
            val exported = readDesktopPhoto(copy)
            assertEquals(2, exported.width)
            assertEquals(2, exported.height)
            assertTrue(exported.argb.all { (it and 255) == ((it shr 16) and 255) })
            assertContentEquals(before, original.readBytes())
            assertFailsWith<FileAlreadyExistsException> { writeDesktopPhotoCopy(original, read, edits) }
            assertContentEquals(before, original.readBytes())
        } finally {
            scratch.deleteRecursively()
        }
    }
}
