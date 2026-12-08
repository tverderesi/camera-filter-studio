package dev.thomas.camerafilter

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import dev.thomas.camerafilter.resources.Res
import dev.thomas.camerafilter.resources.photo_open
import dev.thomas.camerafilter.resources.photo_save
import java.awt.FileDialog
import java.awt.Frame
import java.io.ByteArrayOutputStream
import java.io.File
import javax.imageio.ImageIO
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.skia.Image

internal actual fun photoBitmap(photo: PhotoPixels): ImageBitmap {
    val png = ByteArrayOutputStream().use {
        check(ImageIO.write(photo.bufferedImage(), "png", it))
        it.toByteArray()
    }
    return Image.makeFromEncoded(png).toComposeImageBitmap()
}

private fun choosePhotoDocument(title: String, mode: Int, defaultName: String? = null): File? {
    val dialog = FileDialog(null as Frame?, title, mode)
    return try {
        if (defaultName != null) dialog.file = defaultName
        dialog.isVisible = true
        dialog.files.firstOrNull()
    } finally {
        dialog.dispose()
    }
}

@Composable
internal actual fun rememberPhotoActions(state: PhotoEditorState): PhotoActions {
    val scope = rememberCoroutineScope()
    val openTitle = stringResource(Res.string.photo_open)
    val saveTitle = stringResource(Res.string.photo_save)
    var openedName by remember { mutableStateOf<String?>(null) }
    var openedFormat by remember { mutableStateOf<PhotoFileFormat?>(null) }
    return PhotoActions(open = {
        if (!state.busy) {
            state.notice = null
            state.busy = true
            scope.launch {
                try {
                    val file = choosePhotoDocument(openTitle, FileDialog.LOAD)
                    if (file != null) {
                        val decoded = withContext(Dispatchers.IO) { readDesktopPhoto(file) }
                        openedName = file.name
                        openedFormat = decoded.format
                        state.open(decoded.pixels)
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    state.notice = PhotoNotice.OPEN_FAILED
                } finally {
                    state.busy = false
                }
            }
        }
    }, save = {
        val source = state.source
        val edits = state.edits
        val format = openedFormat
        if (source != null && !state.busy && format == null) {
            state.notice = PhotoNotice.SAVE_FORMAT_UNSUPPORTED
        } else if (source != null && !state.busy && format != null) {
            state.notice = null
            state.busy = true
            scope.launch {
                try {
                    val file = choosePhotoDocument(saveTitle, FileDialog.SAVE, format.editedFilename(openedName))
                    if (file != null) {
                        val copy = if (file.extension.isBlank()) File(file.parentFile, file.name + "." + format.extension) else file
                        withContext(Dispatchers.IO) { writeDesktopPhotoCopy(copy, source, edits, format) }
                        state.notice = PhotoNotice.SAVED
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    state.notice = PhotoNotice.SAVE_FAILED
                } finally {
                    state.busy = false
                }
            }
        }
    })
}
