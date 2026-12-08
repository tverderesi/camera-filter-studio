package dev.thomas.camerafilter

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import dev.thomas.camerafilter.resources.*
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

internal enum class PhotoNotice { OPEN_FAILED, SAVED, SAVE_FAILED, SAVE_FORMAT_UNSUPPORTED }

internal class PhotoEditorState {
    var source by mutableStateOf<PhotoPixels?>(null)
        private set
    var edits by mutableStateOf(PhotoEdits())
    var previousFilm by mutableStateOf<Pair<FilterPreset, PrivatePreset?>?>(null)
        private set
    var busy by mutableStateOf(false)
    var notice by mutableStateOf<PhotoNotice?>(null)

    fun open(pixels: PhotoPixels) {
        source = pixels
        reset()
    }

    fun reset() {
        previousFilm = null
        edits = PhotoEdits()
    }

    fun pickFilm(film: FilterPreset) {
        if (edits.film == film && edits.privatePreset == null) return
        previousFilm = edits.film to edits.privatePreset
        edits = edits.copy(film = film, privatePreset = null)
    }

    fun pickFilm(preset: PrivatePreset) {
        if (edits.privatePreset == preset) return
        previousFilm = edits.film to edits.privatePreset
        edits = edits.copy(film = FilterPreset.ORIGINAL, privatePreset = preset)
    }

    fun undoFilm() {
        val prior = previousFilm ?: return
        edits = edits.copy(film = prior.first, privatePreset = prior.second)
        previousFilm = null
    }
}

internal data class PhotoActions(val open: () -> Unit, val save: () -> Unit)
internal data class PhotoEditor(val state: PhotoEditorState, val actions: PhotoActions)

@Composable internal expect fun rememberPhotoActions(state: PhotoEditorState): PhotoActions
internal expect fun photoBitmap(photo: PhotoPixels): ImageBitmap

@Composable
internal fun rememberPhotoEditor(): PhotoEditor {
    val state = remember { PhotoEditorState() }
    return PhotoEditor(state, rememberPhotoActions(state))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PhotoEditorTab(
    editor: PhotoEditor,
    privatePresets: PrivatePresetLibrary,
    presetQuery: String,
    onPresetQueryChange: (String) -> Unit,
    shakeEnabled: Boolean,
    onShakeEnabledChange: (Boolean) -> Unit,
) {
    val (state, actions) = editor
    val source = state.source
    val edits = state.edits
    // The document and its controls survive switching to the other tabs; previews may be discarded.
    val rendered by produceState<Pair<PhotoPixels, ImageBitmap>?>(null, source, edits) {
        if (source != null) value = source to withContext(Dispatchers.Default) {
            photoBitmap(editPhoto(source, edits, preview = true))
        }
    }
    PreviewControls {
        Text(stringResource(Res.string.photo_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(Res.string.photo_non_destructive), style = MaterialTheme.typography.bodySmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = actions.open, enabled = !state.busy) { Text(stringResource(Res.string.photo_open)) }
            Button(onClick = actions.save, enabled = source != null && !state.busy) { Text(stringResource(Res.string.photo_save)) }
        }
        if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.notice?.let { notice ->
            Text(
                stringResource(when (notice) {
                    PhotoNotice.OPEN_FAILED -> Res.string.photo_open_error
                    PhotoNotice.SAVE_FAILED -> Res.string.photo_save_error
                    PhotoNotice.SAVE_FORMAT_UNSUPPORTED -> Res.string.photo_save_format_unsupported
                    PhotoNotice.SAVED -> Res.string.photo_saved
                }),
                color = if (notice == PhotoNotice.SAVED) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
        }
    }
    if (source == null) {
        PreviewControls {
            PrivatePresetControls(privatePresets, presetQuery, null, enabled = !state.busy, showLooks = false) {}
        }
        return
    }
    rendered?.takeIf { it.first === source }?.second?.let {
        FullWidthPhotoPreview(it, stringResource(Res.string.photo_preview))
    }
    PreviewControls {
        PresetPicker(
            query = presetQuery,
            onQueryChange = onPresetQueryChange,
            selected = edits.film.takeIf { edits.privatePreset == null },
            canUndo = state.previousFilm != null,
            enabled = !state.busy,
            shakeEnabled = shakeEnabled,
            onShakeEnabledChange = onShakeEnabledChange,
            onSelect = { if (!state.busy) state.pickFilm(it) },
            onUndo = { if (!state.busy) state.undoFilm() },
        )
        PrivatePresetControls(privatePresets, presetQuery, edits.privatePreset, enabled = !state.busy) { preset ->
            if (!state.busy) state.pickFilm(preset)
        }
        HorizontalDivider()
        Text(stringResource(Res.string.photo_center_crop), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PhotoCrop.entries.forEach { crop ->
                FilterChip(
                    selected = edits.crop == crop,
                    onClick = { state.edits = state.edits.copy(crop = crop) },
                    enabled = !state.busy,
                    label = {
                        Text(stringResource(when (crop) {
                            PhotoCrop.ORIGINAL -> Res.string.photo_crop_original
                            PhotoCrop.SQUARE -> Res.string.photo_crop_square
                            PhotoCrop.PORTRAIT -> Res.string.photo_crop_portrait
                            PhotoCrop.LANDSCAPE -> Res.string.photo_crop_landscape
                        }))
                    },
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { state.edits = state.edits.rotate(-1) }, enabled = !state.busy) {
                Text(stringResource(Res.string.photo_rotate_left))
            }
            OutlinedButton(onClick = { state.edits = state.edits.rotate(1) }, enabled = !state.busy) {
                Text(stringResource(Res.string.photo_rotate_right))
            }
            TextButton(onClick = state::reset, enabled = !state.busy) {
                Text(stringResource(Res.string.photo_reset))
            }
        }
        Text(stringResource(Res.string.photo_brightness, edits.brightness))
        Slider(edits.brightness.toFloat(), { state.edits = state.edits.copy(brightness = it.roundToInt()) },
            enabled = !state.busy, valueRange = -60f..60f)
        Text(stringResource(Res.string.photo_saturation, edits.saturation))
        Slider(edits.saturation.toFloat(), { state.edits = state.edits.copy(saturation = it.roundToInt()) },
            enabled = !state.busy, valueRange = 0f..200f)
    }
}
