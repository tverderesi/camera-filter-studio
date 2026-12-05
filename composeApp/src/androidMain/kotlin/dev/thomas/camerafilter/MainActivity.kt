package dev.thomas.camerafilter

import android.content.ContentValues
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.InputStream

class MainActivity : ComponentActivity() {
    private var pendingContents: String? = null
    private var preview by mutableStateOf<ImageBitmap?>(null)
    private var previewName by mutableStateOf<String?>(null)
    private var imported by mutableStateOf<ProfileImport?>(null)
    private var message by mutableStateOf<String?>(null)

    private val createDocument = registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val contents = pendingContents
        pendingContents = null
        if (uri == null) return@registerForActivityResult
        storage("Could not save the profile. Try exporting again.") {
            requireNotNull(contents)
            requireNotNull(contentResolver.openOutputStream(uri, "wt")).use { it.write(contents.encodeToByteArray()) }
            message = "Profile saved."
        }
    }
    private val chooseProfile = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        storage("Could not read the profile. Choose a .pro or .air file under 64 KB.") {
            val text = requireNotNull(contentResolver.openInputStream(uri)).use { it.readProfile() }
            imported = ProfileImport(uri.displayName() ?: "profile", text)
        }
    }
    private val choosePreview = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        storage("Could not open that image.") {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            require(options.outWidth > 0 && options.outHeight > 0)
            options.inJustDecodeBounds = false
            options.inSampleSize = 1
            while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize > 2048) options.inSampleSize *= 2
            preview = requireNotNull(contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }).asImageBitmap()
            previewName = uri.displayName()
        }
    }
    private val importPhotos = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { sources ->
        if (sources.isEmpty() || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@registerForActivityResult
        storage("Could not copy all the selected photos.") {
            sources.forEachIndexed { i, source ->
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, source.displayName() ?: "camera-$i.jpg")
                    put(MediaStore.Images.Media.MIME_TYPE, contentResolver.getType(source) ?: "image/jpeg")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Camera Filter Studio")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val target = requireNotNull(contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values))
                try {
                    requireNotNull(contentResolver.openInputStream(source)).use { input ->
                        requireNotNull(contentResolver.openOutputStream(target)).use { input.copyTo(it) }
                    }
                    contentResolver.update(target, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
                } catch (error: Exception) {
                    contentResolver.delete(target, null, null)
                    throw error
                }
            }
            message = "Copied ${sources.size} photos."
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingContents = savedInstanceState?.getString("pendingProfile")
        setContent {
            CameraFilterStudio(
                onExport = { pendingContents = it.contents; createDocument.launch(it.filename) },
                onImport = { chooseProfile.launch(arrayOf("*/*")) },
                importedProfile = imported,
                storageMessage = message,
                previewImage = preview,
                previewName = previewName,
                onChoosePreview = { choosePreview.launch(arrayOf("image/*")) },
                onImportPhotos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ({ importPhotos.launch(arrayOf("image/*")) }) else null,
            )
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("pendingProfile", pendingContents)
        super.onSaveInstanceState(outState)
    }

    private fun storage(failure: String, operation: () -> Unit) {
        message = null
        runCatching(operation).onFailure { message = failure }
    }

    private fun Uri.displayName() = contentResolver.query(this, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { if (it.moveToFirst()) it.getString(0) else null }

    private fun InputStream.readProfile(): String {
        val bytes = ByteArray(ProfileParser.MAX_PROFILE_BYTES + 1)
        var count = 0
        while (count < bytes.size) {
            val read = read(bytes, count, bytes.size - count)
            if (read < 0) break
            count += read
        }
        require(count < bytes.size)
        return bytes.decodeToString(endIndex = count, throwOnInvalidSequence = true)
    }
}
