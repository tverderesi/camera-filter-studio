package dev.thomas.camerafilter

import android.util.AtomicFile
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import java.io.File
import java.io.InputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal actual fun rememberPrivatePresetLibrary(): PrivatePresetLibrary {
    val context = LocalContext.current.applicationContext
    val file = remember(context) { AtomicFile(File(context.noBackupFilesDir, "private-presets.cfpack")) }
    val scope = rememberCoroutineScope()
    var presets by remember { mutableStateOf(emptyList<PrivatePreset>()) }
    var notice by remember { mutableStateOf<PrivatePresetNotice?>(null) }
    var busy by remember { mutableStateOf(true) }
    LaunchedEffect(file) {
        try {
            presets = withContext(Dispatchers.IO) {
                try { file.openRead().use { PrivatePresetPack.parse(it.readPack()) } }
                catch (_: java.io.FileNotFoundException) { emptyList() }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            notice = PrivatePresetNotice.ERROR
        } finally {
            busy = false
        }
    }
    val chooser = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && !busy) {
            busy = true
            val prior = presets
            scope.launch {
                try {
                    presets = withContext(Dispatchers.IO) {
                        val text = requireNotNull(context.contentResolver.openInputStream(uri)).use { it.readPack() }
                        val merged = PrivatePresetPack.merge(prior, PrivatePresetPack.parse(text))
                        val stream = file.startWrite()
                        try {
                            stream.write(PrivatePresetPack.encode(merged).encodeToByteArray())
                            file.finishWrite(stream)
                        } catch (error: Exception) {
                            file.failWrite(stream)
                            throw error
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
    return PrivatePresetLibrary(presets, notice, busy) { chooser.launch(arrayOf("*/*")) }
}

private fun InputStream.readPack(): String {
    val bytes = ByteArray(PrivatePresetPack.MAX_BYTES + 1)
    var count = 0
    while (count < bytes.size) {
        val read = read(bytes, count, bytes.size - count)
        if (read <= 0) break
        count += read
    }
    require(count <= PrivatePresetPack.MAX_BYTES)
    return bytes.decodeToString(endIndex = count, throwOnInvalidSequence = true)
}
