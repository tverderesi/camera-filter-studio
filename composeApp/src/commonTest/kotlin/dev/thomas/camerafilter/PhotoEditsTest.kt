package dev.thomas.camerafilter

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PhotoEditsTest {
    @Test
    fun sharedFilmLookChangesExportPixelsWithoutChangingSourceOrProfile() {
        val pixels = intArrayOf(0x88724429.toInt(), 0xff386ca7.toInt())
        val source = PhotoPixels(2, 1, pixels.copyOf())
        val photo = PhotoEdits(quarterTurns = 1, brightness = 5, film = FilterPreset.WARM_FILM)
        val camera = ProfileEditorState().chooseCamera(CameraModel.D72)
        val originalProfile = camera.edit
        val rendered = editPhoto(source, photo)
        val preview = editPhoto(source, photo, preview = true)
        assertTrue(rendered.argb.contentEquals(preview.argb))
        assertTrue(!rendered.argb.contentEquals(editPhoto(source, photo.copy(film = FilterPreset.ORIGINAL)).argb))
        assertTrue(source.argb.contentEquals(pixels))
        assertEquals(pixels.map { it ushr 24 }, rendered.argb.map { it ushr 24 })
        assertEquals(originalProfile, camera.show(EditorTab.PHOTO).show(EditorTab.EDITOR).edit)
    }

    @Test
    fun quarterTurnMapsEveryPixelAndDoesNotMutateSource() {
        val source = PhotoPixels(3, 2, intArrayOf(0, 1, 2, 3, 4, 5))
        val clockwise = editPhoto(source, PhotoEdits().rotate(1))
        val counterclockwise = editPhoto(source, PhotoEdits().rotate(-1))
        assertEquals(2, clockwise.width)
        assertEquals(3, clockwise.height)
        assertContentEquals(intArrayOf(3, 0, 4, 1, 5, 2), clockwise.argb)
        assertContentEquals(intArrayOf(2, 5, 1, 4, 0, 3), counterclockwise.argb)
        assertContentEquals(intArrayOf(0, 1, 2, 3, 4, 5), source.argb)
    }

    @Test
    fun squareCropIsCenteredAndKeepsPreviewGeometry() {
        val source = PhotoPixels(4, 2, IntArray(8) { it })
        val settings = PhotoEdits(crop = PhotoCrop.SQUARE)
        val cropped = editPhoto(source, settings)
        assertEquals(2, cropped.width)
        assertEquals(2, cropped.height)
        assertContentEquals(intArrayOf(1, 2, 5, 6), cropped.argb)
        assertContentEquals(cropped.argb, editPhoto(source, settings, preview = true).argb)
        assertEquals(PhotoSize(3072, 1536), boundedPhotoSize(6000, 3000))
    }

    @Test
    fun brightnessAndMonochromeClampWithoutChangingAlpha() {
        val photo = PhotoPixels(1, 1, intArrayOf(0x882020FF.toInt()))
        val mono = editPhoto(photo, PhotoEdits(saturation = 0)).argb.single()
        assertEquals(0x88, mono ushr 24)
        assertEquals(mono and 255, mono ushr 16 and 255)
        val bright = editPhoto(photo, PhotoEdits(brightness = 60)).argb.single()
        assertEquals(255, bright and 255)
        assertTrue((bright ushr 16 and 255) > (photo.argb.single() ushr 16 and 255))
    }
}
