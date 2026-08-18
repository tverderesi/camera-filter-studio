package dev.thomas.camerafilter

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.Image
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

fun main() = application {
    Window(onCloseRequest = ::exitApplication, title = "Camera Filter Studio") {
        var preview by remember { mutableStateOf<ImageBitmap?>(null) }
        var previewName by remember { mutableStateOf<String?>(null) }
        CameraFilterStudio(
            onExport = { profile -> FileDialog(null as Frame?, "Export profile", FileDialog.SAVE).apply { file = profile.filename; isVisible = true }.let { dialog -> dialog.file?.let { File(dialog.directory, it).writeText(profile.contents) } } },
            onImport = { FileDialog(null as Frame?, "Import profile", FileDialog.LOAD).apply { isVisible = true }.let { dialog -> dialog.file?.let { File(dialog.directory, it) }?.let { it.name to it.readText() } } },
            previewImage = preview,
            previewName = previewName,
            onChoosePreview = { FileDialog(null as Frame?, "Preview camera photo", FileDialog.LOAD).apply { isVisible = true }.let { d -> d.file?.let { File(d.directory, it) } }?.let { file -> runCatching { Image.makeFromEncoded(file.readBytes()).toComposeImageBitmap() }.onSuccess { preview = it; previewName = file.name } } },
            onImportPhotos = {
                val sources = FileDialog(null as Frame?, "Select camera photos", FileDialog.LOAD).apply { isMultipleMode = true; isVisible = true }.files
                if (sources.isNotEmpty()) FileDialog(null as Frame?, "Choose destination folder", FileDialog.SAVE).apply { file = "Camera Photos"; isVisible = true }.directory?.let { dir -> sources.forEach { it.copyTo(File(dir, it.name), overwrite = false) } }
            }
        )
    }
}
