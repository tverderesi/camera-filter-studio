package dev.thomas.camerafilter

import android.os.Bundle
import android.content.ContentValues
import android.graphics.BitmapFactory
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

class MainActivity : ComponentActivity() {
    private var pendingProfile: GeneratedProfile? = null
    private var previewState: MutableState<ImageBitmap?>? = null
    private var previewNameState: MutableState<String?>? = null
    private val createDocument = registerForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        uri?.let { contentResolver.openOutputStream(it)?.use { output -> output.write(requireNotNull(pendingProfile).contents.encodeToByteArray()) } }
    }
    private val choosePreview = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { source -> contentResolver.openInputStream(source)?.use(BitmapFactory::decodeStream)?.let { previewState?.value = it.asImageBitmap(); previewNameState?.value = source.lastPathSegment } } }
    private val importPhotos = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { sources -> sources.forEachIndexed { i, source ->
        val values = ContentValues().apply { put(MediaStore.Images.Media.DISPLAY_NAME, source.lastPathSegment?.substringAfterLast('/') ?: "camera-$i.jpg"); put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Camera Filter Studio") }
        contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)?.let { target -> contentResolver.openInputStream(source)?.use { input -> contentResolver.openOutputStream(target)?.use(input::copyTo) } }
    } }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val preview = remember { mutableStateOf<ImageBitmap?>(null) }; val name = remember { mutableStateOf<String?>(null) }; previewState = preview; previewNameState = name
            CameraFilterStudio(onExport = { pendingProfile = it; createDocument.launch(it.filename) }, previewImage = preview.value, previewName = name.value, onChoosePreview = { choosePreview.launch(arrayOf("image/*")) }, onImportPhotos = { importPhotos.launch(arrayOf("image/*")) })
        }
    }
}
