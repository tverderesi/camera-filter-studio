package dev.thomas.camerafilter

import androidx.compose.runtime.*
import dev.thomas.camerafilter.resources.Res
import dev.thomas.camerafilter.resources.private_preset_import
import org.jetbrains.compose.resources.stringResource
import java.awt.FileDialog
import java.awt.Frame
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal actual fun rememberPrivatePresetLibrary(): PrivatePresetLibrary {
    val file = remember { Path.of(System.getProperty("user.home"), ".camera-filter-studio", "private-presets.cfpack") }
    val scope = rememberCoroutineScope()
    val dialogTitle = stringResource(Res.string.private_preset_import)
    var presets by remember { mutableStateOf(emptyList<PrivatePreset>()) }
    var notice by remember { mutableStateOf<PrivatePresetNotice?>(null) }
    var busy by remember { mutableStateOf(true) }
    LaunchedEffect(file) {
        try {
            presets = withContext(Dispatchers.IO) {
                if (Files.exists(file)) readPack(file) else emptyList()
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            notice = PrivatePresetNotice.ERROR
        } finally {
            busy = false
        }
    }
    return PrivatePresetLibrary(presets, notice, busy) {
        val dialog = FileDialog(null as Frame?, dialogTitle, FileDialog.LOAD)
        val source = try {
            dialog.isVisible = true
            dialog.files.firstOrNull()?.toPath()
        } finally {
            dialog.dispose()
        }
        if (source != null && !busy) {
            busy = true
            val prior = presets
            scope.launch {
                try {
                    presets = withContext(Dispatchers.IO) {
                        val merged = PrivatePresetPack.merge(prior, readPack(source))
                        Files.createDirectories(file.parent)
                        val staging = Files.createTempFile(file.parent, "presets-", ".tmp")
                        try {
                            Files.writeString(staging, PrivatePresetPack.encode(merged))
                            Files.move(staging, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
                        } finally {
                            Files.deleteIfExists(staging)
                        }
                        merged
                    }
                    notice = PrivatePresetNotice.IMPORTED
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    notice = PrivatePresetNotice.ERROR
                } finally {
                    busy = false
                }
            }
        }
    }
}

private fun readPack(path: Path): List<PrivatePreset> {
    val bytes = Files.newInputStream(path).use { it.readNBytes(PrivatePresetPack.MAX_BYTES + 1) }
    require(bytes.size <= PrivatePresetPack.MAX_BYTES)
    return PrivatePresetPack.parse(bytes.decodeToString(throwOnInvalidSequence = true))
}
