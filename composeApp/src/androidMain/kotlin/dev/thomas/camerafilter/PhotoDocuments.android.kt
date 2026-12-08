package dev.thomas.camerafilter

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal actual fun photoBitmap(photo: PhotoPixels): ImageBitmap = photo.androidBitmap().asImageBitmap()

private fun PhotoPixels.androidBitmap() =
    Bitmap.createBitmap(argb, width, height, Bitmap.Config.ARGB_8888)

private fun ContentResolver.readPixels(uri: Uri): PhotoPixels {
    val decoded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(this, uri)) { decoder, info, _ ->
            val size = boundedPhotoSize(info.size.width, info.size.height)
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            if (size.width != info.size.width || size.height != info.size.height) {
                decoder.setTargetSize(size.width, size.height)
            }
        }
    } else {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        requireNotNull(openInputStream(uri)).use { BitmapFactory.decodeStream(it, null, options) }
        require(options.outWidth > 0 && options.outHeight > 0)
        options.inJustDecodeBounds = false
        options.inPreferredConfig = Bitmap.Config.ARGB_8888
        options.inSampleSize = 1
        while (maxOf(options.outWidth, options.outHeight).toLong() >
            maxPhotoEdge.toLong() * options.inSampleSize) options.inSampleSize *= 2
        requireNotNull(requireNotNull(openInputStream(uri)).use { BitmapFactory.decodeStream(it, null, options) })
    }
    return try {
        require(decoded.width in 1..maxPhotoEdge && decoded.height in 1..maxPhotoEdge)
        PhotoPixels(decoded.width, decoded.height, IntArray(decoded.width * decoded.height).also {
            decoded.getPixels(it, 0, decoded.width, 0, 0, decoded.width, decoded.height)
        })
    } finally {
        decoded.recycle()
    }
}

private fun sameDocument(from: Uri?, to: Uri): Boolean =
    from == to || (from != null && from.authority == to.authority &&
        runCatching { DocumentsContract.getDocumentId(from) == DocumentsContract.getDocumentId(to) }.getOrDefault(false))

@Composable
internal actual fun rememberPhotoActions(state: PhotoEditorState): PhotoActions {
    val resolver = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    var original by remember { mutableStateOf<Uri?>(null) }
    var pendingSave by remember { mutableStateOf<Pair<PhotoPixels, PhotoEdits>?>(null) }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) {
            state.busy = false
        } else scope.launch {
            try {
                val pixels = withContext(Dispatchers.IO) { resolver.readPixels(uri) }
                original = uri
                state.open(pixels)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                state.notice = PhotoNotice.OPEN_FAILED
            } finally {
                state.busy = false
            }
        }
    }
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        val pending = pendingSave
        pendingSave = null
        if (uri == null || pending == null) {
            state.busy = false
        } else scope.launch {
            try {
                require(!sameDocument(original, uri))
                withContext(Dispatchers.Default) {
                    val bitmap = editPhoto(pending.first, pending.second).androidBitmap()
                    try {
                        withContext(Dispatchers.IO) {
                            requireNotNull(resolver.openOutputStream(uri, "w")).use {
                                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
                            }
                        }
                    } finally {
                        bitmap.recycle()
                    }
                }
                state.notice = PhotoNotice.SAVED
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                state.notice = PhotoNotice.SAVE_FAILED
            } finally {
                state.busy = false
            }
        }
    }
    return PhotoActions(open = {
        if (!state.busy) {
            state.busy = true
            state.notice = null
            try { open.launch(arrayOf("image/*")) }
            catch (_: Exception) { state.busy = false; state.notice = PhotoNotice.OPEN_FAILED }
        }
    }, save = {
        val source = state.source
        if (source != null && !state.busy) {
            state.busy = true
            state.notice = null
            pendingSave = source to state.edits
            try { create.launch("camera-photo-edited.png") }
            catch (_: Exception) {
                pendingSave = null
                state.busy = false
                state.notice = PhotoNotice.SAVE_FAILED
            }
        }
    })
}
