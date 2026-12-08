package dev.thomas.camerafilter

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.dp
import dev.thomas.camerafilter.resources.Res
import dev.thomas.camerafilter.resources.editor_tab_editor
import dev.thomas.camerafilter.resources.photo_tab
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CameraFilterStudio(
    onExport: (GeneratedProfile) -> Unit,
    onImport: (() -> Unit)? = null,
    importedProfile: ProfileImport? = null,
    storageMessage: String? = null,
    previewImage: ImageBitmap? = null,
    previewName: String? = null,
    onChoosePreview: (() -> Unit)? = null,
    onImportPhotos: (() -> Unit)? = null,
) {
    var editor by remember { mutableStateOf(ProfileEditorState()) }
    val (camera, tab, edit) = editor
    val editorScroll = rememberScrollState()
    val photoScroll = rememberScrollState()
    val photoEditor = rememberPhotoEditor()
    val privatePresets = rememberPrivatePresetLibrary()
    var profilePresetQuery by remember { mutableStateOf("") }
    var photoPresetQuery by remember { mutableStateOf("") }
    var shakeEnabled by remember { mutableStateOf(false) }
    val p = edit.parameters
    var advanced by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showAfter by remember { mutableStateOf(true) }
    LaunchedEffect(importedProfile) {
        if (importedProfile != null) {
            when (val result = ProfileParser.parse(importedProfile.filename, importedProfile.contents)) {
                is ParseResult.Success -> {
                    val importedCamera = if (result.profile.format == ProfileFormat.AIR) CameraModel.D72 else CameraModel.D53
                    editor = editor.load(importedCamera, result.profile.parameters)
                    error = null
                }
                is ParseResult.Error -> error = result.message
            }
        }
    }
    val ranges = remember(camera) { ProfileEngine.ranges(camera) }
    val generated = remember(camera, p) { ProfileEngine.generate(camera, p) }

    fun adjust(update: (FilterParameters) -> FilterParameters) {
        val current = editor.edit
        editor = editor.copy(edit = current.adjust(update(current.parameters)))
    }

    MaterialTheme(colorScheme = cameraColorScheme()) {
        Scaffold(topBar = {
            Column {
                TopAppBar(title = { Text("Camera Filter Studio") })
                TabRow(selectedTabIndex = tab.ordinal) {
                    EditorTab.entries.forEach { candidate ->
                        val label = when (candidate) {
                            EditorTab.EDITOR -> Res.string.editor_tab_editor
                            EditorTab.PHOTO -> Res.string.photo_tab
                        }
                        Tab(selected = tab == candidate, onClick = { editor = editor.show(candidate) }, text = { Text(stringResource(label)) })
                    }
                }
            }
        }) { padding ->
            val scroll = when (tab) {
                EditorTab.EDITOR -> editorScroll
                EditorTab.PHOTO -> photoScroll
            }
            Column(
                Modifier.padding(padding).fillMaxWidth().verticalScroll(scroll).padding(vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (tab == EditorTab.PHOTO) {
                    PhotoEditorTab(
                        editor = photoEditor,
                        privatePresets = privatePresets,
                        presetQuery = photoPresetQuery,
                        onPresetQueryChange = { photoPresetQuery = it },
                        shakeEnabled = shakeEnabled,
                        onShakeEnabledChange = { shakeEnabled = it },
                    )
                    return@Column
                }
                PreviewControls {
                    Text("Camera", style = MaterialTheme.typography.titleMedium)
                    var menu by remember { mutableStateOf(false) }
                    Box {
                        OutlinedButton(onClick = { menu = true }) { Text("${camera.displayName} — .${camera.format.extension}") }
                        DropdownMenu(menu, { menu = false }) { CameraModel.entries.forEach { model -> DropdownMenuItem({ Text("${model.displayName} — .${model.format.extension}") }, { editor = editor.chooseCamera(model); menu = false }) } }
                    }
                    HorizontalDivider()
                    Text("Preview", style = MaterialTheme.typography.titleMedium)
                }
                if (previewImage != null) {
                    FullWidthPhotoPreview(
                        image = previewImage,
                        description = previewName ?: "Camera photo",
                        colorFilter = if (showAfter) generated.previewFilter(p) else null,
                    )
                }
                PreviewControls {
                    if (previewImage == null) {
                        Text("Choose a camera photo for an approximate preview.", style = MaterialTheme.typography.bodySmall)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        onChoosePreview?.let { OutlinedButton(it) { Text("Preview photo") } }
                        if (previewImage != null) FilterChip(showAfter, { showAfter = !showAfter }, { Text(if (showAfter) "After" else "Before") })
                        onImportPhotos?.let { OutlinedButton(it) { Text("Import from camera") } }
                    }
                    Text("Approximation only: the camera's sensor ISP and exact LUT pipeline are undocumented.", style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider()
                    PresetPicker(
                        query = profilePresetQuery,
                        onQueryChange = { profilePresetQuery = it },
                        selected = edit.selected(camera),
                        canUndo = edit.beforePreset != null,
                        shakeEnabled = shakeEnabled,
                        onShakeEnabledChange = { shakeEnabled = it },
                        onSelect = { preset ->
                            editor = editor.copy(edit = editor.edit.select(editor.camera, preset))
                            showAfter = true
                        },
                        onUndo = { editor = editor.copy(edit = editor.edit.undo()) },
                    )
                    HorizontalDivider()
                    PrivatePresetControls(privatePresets, profilePresetQuery, edit.privatePreset, enabled = true) { preset ->
                        editor = editor.copy(edit = editor.edit.select(editor.camera, preset))
                        showAfter = true
                    }
                    HorizontalDivider()
                    Text("Filter", style = MaterialTheme.typography.titleMedium)
                    ParamSlider("Brightness", p.brightness.toDouble(), ranges.getValue("brightness")) { value -> adjust { it.copy(brightness = value.roundToInt()) } }
                    ParamSlider("Contrast", p.contrast, ranges.getValue("contrast")) { value -> adjust { it.copy(contrast = value) } }
                    ParamSlider("Saturation", p.saturation, ranges.getValue("saturation")) { value -> adjust { it.copy(saturation = value) } }
                    ParamSlider("Hue", p.hue.toDouble(), ranges.getValue("hue")) { value -> adjust { it.copy(hue = value.roundToInt()) } }
                    Text("RGB Gamma", style = MaterialTheme.typography.titleMedium)
                    ParamSlider("Red", p.gammaR, ranges.getValue("gammaR")) { value -> adjust { it.copy(gammaR = value) } }
                    ParamSlider("Green", p.gammaG, ranges.getValue("gammaG")) { value -> adjust { it.copy(gammaG = value) } }
                    ParamSlider("Blue", p.gammaB, ranges.getValue("gammaB")) { value -> adjust { it.copy(gammaB = value) } }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton({ editor = editor.chooseCamera(editor.camera) }) { Text("Reset") }
                        onImport?.let { OutlinedButton(it) { Text("Import profile") } }
                        Button({ onExport(generated) }) { Text("Export ${generated.filename}") }
                    }
                    storageMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    TextButton({ advanced = !advanced }) { Text(if (advanced) "Advanced ▾" else "Advanced ▸") }
                    if (advanced) {
                        Text("CCM: ${generated.matrix.chunked(3).joinToString("\n") { it.joinToString(", ") }}", style = MaterialTheme.typography.bodySmall)
                        Text("R LUT (${generated.redLut.size}): ${generated.redLut.take(24).joinToString()} …", style = MaterialTheme.typography.bodySmall)
                        Text("G LUT (${generated.greenLut.size}): ${generated.greenLut.take(24).joinToString()} …", style = MaterialTheme.typography.bodySmall)
                        Text("B LUT (${generated.blueLut.size}): ${generated.blueLut.take(24).joinToString()} …", style = MaterialTheme.typography.bodySmall)
                        Text("Generated text", style = MaterialTheme.typography.titleSmall)
                        SelectionContainer { Text(generated.contents, style = MaterialTheme.typography.bodySmall, maxLines = 18) }
                    }
                }
            }
        }
    }
}

private fun GeneratedProfile.previewFilter(p: FilterParameters): ColorFilter {
    val unit = if (format == ProfileFormat.AIR) 256f else 1024f
    val contrast = if (format == ProfileFormat.AIR) (p.contrast / 128).toFloat() else p.contrast.toFloat()
    val brightness = if (format == ProfileFormat.AIR) (p.brightness - 128).toFloat() else p.brightness.toFloat()
    val m = matrix.map { it / unit }; val bias = 128f * (1f - contrast) + brightness
    return ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(m[0]*contrast,m[1]*contrast,m[2]*contrast,0f,bias,m[3]*contrast,m[4]*contrast,m[5]*contrast,0f,bias,m[6]*contrast,m[7]*contrast,m[8]*contrast,0f,bias,0f,0f,0f,1f,0f)))
}

@Composable private fun ParamSlider(label: String, value: Double, range: ParameterRange, set: (Double) -> Unit) {
    val snapped = { raw: Float -> (range.min + ((raw - range.min) / range.step).roundToInt() * range.step).coerceIn(range.min, range.max) }
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(label); Text(if (range.step < 1) formatProfileDecimal(value) else value.roundToInt().toString()) }
        Slider(value.toFloat(), { set(snapped(it)) }, valueRange = range.min.toFloat()..range.max.toFloat())
    }
}
