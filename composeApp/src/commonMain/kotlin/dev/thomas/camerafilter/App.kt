package dev.thomas.camerafilter

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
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
    var camera by remember { mutableStateOf(CameraModel.D53) }
    var edit by remember { mutableStateOf(PresetEditState(ProfileEngine.defaults(camera))) }
    val p = edit.parameters
    var advanced by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showAfter by remember { mutableStateOf(true) }
    LaunchedEffect(importedProfile) {
        if (importedProfile != null) {
            when (val result = ProfileParser.parse(importedProfile.filename, importedProfile.contents)) {
                is ParseResult.Success -> {
                    camera = if (result.profile.format == ProfileFormat.AIR) CameraModel.D72 else CameraModel.D53
                    edit = PresetEditState(result.profile.parameters)
                    error = null
                }
                is ParseResult.Error -> error = result.message
            }
        }
    }
    val generated = remember(camera, p) { ProfileEngine.generate(camera, p) }

    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
        Scaffold(topBar = { TopAppBar(title = { Text("Camera Filter Studio") }) }) { padding ->
            Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Camera", style = MaterialTheme.typography.titleMedium)
                var menu by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { menu = true }) { Text("${camera.displayName} — .${camera.format.extension}") }
                    DropdownMenu(menu, { menu = false }) { CameraModel.entries.forEach { model -> DropdownMenuItem({ Text("${model.displayName} — .${model.format.extension}") }, { camera = model; edit = PresetEditState(ProfileEngine.defaults(model)); menu = false }) } }
                }
                HorizontalDivider()
                Text("Preview", style = MaterialTheme.typography.titleMedium)
                if (previewImage != null) Image(previewImage, previewName ?: "Camera photo", Modifier.fillMaxWidth().heightIn(max = 360.dp), contentScale = ContentScale.Fit, colorFilter = if (showAfter) generated.previewFilter(p) else null)
                else Text("Choose a camera photo for an approximate preview.", style = MaterialTheme.typography.bodySmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    onChoosePreview?.let { OutlinedButton(it) { Text("Preview photo") } }
                    if (previewImage != null) FilterChip(showAfter, { showAfter = !showAfter }, { Text(if (showAfter) "After" else "Before") })
                    onImportPhotos?.let { OutlinedButton(it) { Text("Import from camera") } }
                }
                Text("Approximation only: the camera's sensor ISP and exact LUT pipeline are undocumented.", style = MaterialTheme.typography.bodySmall)
                HorizontalDivider()
                PresetPicker(
                    selected = edit.selected(camera),
                    canUndo = edit.beforePreset != null,
                    onSelect = { preset ->
                        edit = edit.select(camera, preset)
                        showAfter = true
                    },
                    onUndo = { edit = edit.undo() },
                )
                HorizontalDivider()
                Text("Filter", style = MaterialTheme.typography.titleMedium)
                ParamSlider("Brightness", p.brightness.toDouble(), ProfileEngine.ranges(camera).getValue("brightness")) { edit = edit.adjust(p.copy(brightness = it.roundToInt())) }
                ParamSlider("Contrast", p.contrast, ProfileEngine.ranges(camera).getValue("contrast")) { edit = edit.adjust(p.copy(contrast = it)) }
                ParamSlider("Saturation", p.saturation, ProfileEngine.ranges(camera).getValue("saturation")) { edit = edit.adjust(p.copy(saturation = it)) }
                ParamSlider("Hue", p.hue.toDouble(), ProfileEngine.ranges(camera).getValue("hue")) { edit = edit.adjust(p.copy(hue = it.roundToInt())) }
                Text("RGB Gamma", style = MaterialTheme.typography.titleMedium)
                ParamSlider("Red", p.gammaR, ProfileEngine.ranges(camera).getValue("gammaR")) { edit = edit.adjust(p.copy(gammaR = it)) }
                ParamSlider("Green", p.gammaG, ProfileEngine.ranges(camera).getValue("gammaG")) { edit = edit.adjust(p.copy(gammaG = it)) }
                ParamSlider("Blue", p.gammaB, ProfileEngine.ranges(camera).getValue("gammaB")) { edit = edit.adjust(p.copy(gammaB = it)) }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ edit = PresetEditState(ProfileEngine.defaults(camera)) }) { Text("Reset") }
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
