package dev.thomas.camerafilter

import android.app.Activity
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContract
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

private data class AndroidPhoto(val pixels: PhotoPixels, val format: PhotoFileFormat?)

@Suppress("DEPRECATION")
private fun PhotoFileFormat.androidEncoding(): Bitmap.CompressFormat? = when (this) {
    PhotoFileFormat.JPEG -> Bitmap.CompressFormat.JPEG
    PhotoFileFormat.PNG -> Bitmap.CompressFormat.PNG
    PhotoFileFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Bitmap.CompressFormat.WEBP_LOSSLESS
    } else Bitmap.CompressFormat.WEBP
    else -> null
}

private fun ContentResolver.documentName(uri: Uri): String? =
    query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { if (it.moveToFirst()) it.getString(0) else null }

private fun ContentResolver.readPixels(uri: Uri): AndroidPhoto {
    var format: PhotoFileFormat? = null
    val decoded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(this, uri)) { decoder, info, _ ->
            val size = boundedPhotoSize(info.size.width, info.size.height)
            format = if (info.isAnimated) null else PhotoFileFormat.fromMime(info.mimeType)
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            if (size.width != info.size.width || size.height != info.size.height) {
                decoder.setTargetSize(size.width, size.height)
            }
        }
    } else {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        requireNotNull(openInputStream(uri)).use { BitmapFactory.decodeStream(it, null, options) }
        require(options.outWidth > 0 && options.outHeight > 0)
        format = PhotoFileFormat.fromMime(options.outMimeType)
        // API 26–27 does not expose an animation flag in its decoder. Don't
        // silently flatten a WebP source without that check on these devices.
        if (format == PhotoFileFormat.WEBP) format = null
        options.inJustDecodeBounds = false
        options.inPreferredConfig = Bitmap.Config.ARGB_8888
        options.inSampleSize = 1
        while (maxOf(options.outWidth, options.outHeight).toLong() >
            maxPhotoEdge.toLong() * options.inSampleSize) options.inSampleSize *= 2
        requireNotNull(requireNotNull(openInputStream(uri)).use { BitmapFactory.decodeStream(it, null, options) })
    }
    return try {
        require(decoded.width in 1..maxPhotoEdge && decoded.height in 1..maxPhotoEdge)
        AndroidPhoto(
            PhotoPixels(decoded.width, decoded.height, IntArray(decoded.width * decoded.height).also {
                decoded.getPixels(it, 0, decoded.width, 0, 0, decoded.width, decoded.height)
            }),
            format?.takeIf { it.androidEncoding() != null },
        )
    } finally {
        decoded.recycle()
    }
}

private fun sameDocument(from: Uri?, to: Uri): Boolean =
    from == to || (from != null && from.authority == to.authority &&
        runCatching { DocumentsContract.getDocumentId(from) == DocumentsContract.getDocumentId(to) }.getOrDefault(false))

private data class PhotoCopyDestination(val format: PhotoFileFormat, val filename: String)

private object CreatePhotoCopy : ActivityResultContract<PhotoCopyDestination, Uri?>() {
    override fun createIntent(context: Context, input: PhotoCopyDestination) =
        Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = input.format.mime
            putExtra(Intent.EXTRA_TITLE, input.filename)
        }
    override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
        intent?.data?.takeIf { resultCode == Activity.RESULT_OK }
}

private data class PendingPhotoCopy(
    val pixels: PhotoPixels,
    val edits: PhotoEdits,
    val format: PhotoFileFormat,
    val original: Uri?,
)

@Composable
internal actual fun rememberPhotoActions(state: PhotoEditorState): PhotoActions {
    val resolver = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    var original by remember { mutableStateOf<Uri?>(null) }
    var openedFormat by remember { mutableStateOf<PhotoFileFormat?>(null) }
    var openedName by remember { mutableStateOf<String?>(null) }
    var pendingSave by remember { mutableStateOf<PendingPhotoCopy?>(null) }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) {
            state.busy = false
        } else scope.launch {
            try {
                val (photo, name) = withContext(Dispatchers.IO) {
                    resolver.readPixels(uri) to runCatching { resolver.documentName(uri) }.getOrNull()
                }
                original = uri
                openedFormat = photo.format
                openedName = name
                state.open(photo.pixels)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                state.notice = PhotoNotice.OPEN_FAILED
            } finally {
                state.busy = false
            }
        }
    }
    val create = rememberLauncherForActivityResult(CreatePhotoCopy) { uri ->
        val pending = pendingSave
        pendingSave = null
        if (uri == null || pending == null) {
            state.busy = false
        } else scope.launch {
            try {
                require(!sameDocument(pending.original, uri))
                val encoding = requireNotNull(pending.format.androidEncoding())
                withContext(Dispatchers.Default) {
                    val bitmap = editPhoto(pending.pixels, pending.edits).androidBitmap()
                    try {
                        withContext(Dispatchers.IO) {
                            val extension = resolver.documentName(uri)?.substringAfterLast('.', "")
                            require(extension.isNullOrBlank() || pending.format.acceptsExtension(extension))
                            requireNotNull(resolver.openOutputStream(uri, "w")).use {
                                check(bitmap.compress(encoding, 100, it))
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
        val format = openedFormat
        if (source != null && !state.busy && format == null) {
            state.notice = PhotoNotice.SAVE_FORMAT_UNSUPPORTED
        } else if (source != null && !state.busy && format != null) {
            state.busy = true
            state.notice = null
            pendingSave = PendingPhotoCopy(source, state.edits, format, original)
            try { create.launch(PhotoCopyDestination(format, format.editedFilename(openedName))) }
            catch (_: Exception) {
                pendingSave = null
                state.busy = false
                state.notice = PhotoNotice.SAVE_FAILED
            }
        }
    })
}
