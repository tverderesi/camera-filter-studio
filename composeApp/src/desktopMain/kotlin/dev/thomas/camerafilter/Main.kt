package dev.thomas.camerafilter

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import org.jetbrains.skia.Image
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import javax.swing.JFileChooser

private fun chooseFile(title: String, mode: Int, filename: String? = null): File? {
    val dialog = FileDialog(null as Frame?, title, mode)
    return try {
        if (filename != null) dialog.file = filename
        dialog.isVisible = true
        dialog.files.firstOrNull()
    } finally {
        dialog.dispose()
    }
}

fun main(args: Array<String>) {
    if (args.firstOrNull() == "--compile-camera-recipe") {
        kotlin.system.exitProcess(runCameraRecipeCommand(args.drop(1)))
    }
    if (args.contentEquals(arrayOf("--verify-profile-engine"))) {
        check(ProfileEngine.generate(CameraModel.D53, FilterParameters.PRO_DEFAULT).contents.startsWith("0, 1.00"))
        check(ProfileEngine.generate(CameraModel.D72, FilterParameters.AIR_DEFAULT).contents.startsWith("128, 128"))
        return
    }

    application {
        val appIcon = remember {
            BitmapPainter(
                Image.makeFromEncoded(
                    requireNotNull(ProfileEngine::class.java.getResourceAsStream("/camera-filter-studio.png"))
                        .use { it.readBytes() },
                ).toComposeImageBitmap(),
            )
        }
        Window(onCloseRequest = ::exitApplication, title = "Camera Filter Studio", icon = appIcon) {
            var preview by remember { mutableStateOf<ImageBitmap?>(null) }
            var previewName by remember { mutableStateOf<String?>(null) }
            var imported by remember { mutableStateOf<ProfileImport?>(null) }
            var message by remember { mutableStateOf<String?>(null) }
            fun storage(failure: String, operation: () -> Unit) {
                message = null
                runCatching(operation).onFailure { message = failure }
            }
            CameraFilterStudio(
                onExport = { profile ->
                    storage("Could not save the profile.") {
                        chooseFile("Export profile", FileDialog.SAVE, profile.filename)?.let {
                            it.writeText(profile.contents, Charsets.UTF_8)
                            message = "Saved ${it.name}."
                        }
                    }
                },
                onImport = {
                    storage("Could not read the profile. Choose a .pro or .air file under 64 KB.") {
                        chooseFile("Import profile", FileDialog.LOAD)?.let {
                            require(it.length() <= ProfileParser.MAX_PROFILE_BYTES)
                            imported = ProfileImport(it.name, it.readText(Charsets.UTF_8))
                        }
                    }
                },
                importedProfile = imported,
                storageMessage = message,
                previewImage = preview,
                previewName = previewName,
                onChoosePreview = {
                    storage("Could not open that image.") {
                        chooseFile("Preview camera photo", FileDialog.LOAD)?.let {
                            require(it.length() <= 24 * 1024 * 1024)
                            preview = Image.makeFromEncoded(it.readBytes()).toComposeImageBitmap()
                            previewName = it.name
                        }
                    }
                },
                onImportPhotos = {
                    storage("Could not copy the selected photos. Existing files were not overwritten.") {
                        val opener = FileDialog(null as Frame?, "Select camera photos", FileDialog.LOAD)
                        val sources = try {
                            opener.isMultipleMode = true
                            opener.isVisible = true
                            opener.files
                        } finally {
                            opener.dispose()
                        }
                        if (sources.isNotEmpty()) {
                            val chooser = JFileChooser().apply {
                                dialogTitle = "Choose destination folder"
                                fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
                            }
                            if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                                sources.forEach { it.copyTo(File(chooser.selectedFile, it.name), overwrite = false) }
                                message = "Copied ${sources.size} photos."
                            }
                        }
                    }
                },
            )
        }
    }
}
