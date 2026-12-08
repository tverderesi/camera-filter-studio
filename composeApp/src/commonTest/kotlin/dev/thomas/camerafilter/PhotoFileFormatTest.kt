package dev.thomas.camerafilter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PhotoFileFormatTest {
    @Test
    fun recognizedDecoderNamesAndMimeTypesDoNotConfuseEncodings() {
        assertEquals(PhotoFileFormat.JPEG, PhotoFileFormat.fromDecoderName("JPEG"))
        assertEquals(PhotoFileFormat.WEBP, PhotoFileFormat.fromMime("image/webp"))
        assertNull(PhotoFileFormat.fromMime("image/heic"))
        assertTrue(PhotoFileFormat.JPEG.acceptsExtension("JpEg"))
        assertFalse(PhotoFileFormat.JPEG.acceptsExtension("png"))
    }

    @Test
    fun proposedCopyNameKeepsDetectedFormatAndDoesNotUsePathSeparators() {
        assertEquals("my.photo-edited.jpg", PhotoFileFormat.JPEG.editedFilename("my.photo.PNG"))
        assertEquals("sub_bad-edited.png", PhotoFileFormat.PNG.editedFilename("sub/bad.jpg"))
        assertEquals("camera-photo-edited.webp", PhotoFileFormat.WEBP.editedFilename(null))
    }
}
