package dev.thomas.camerafilter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import dev.thomas.camerafilter.resources.Res
import dev.thomas.camerafilter.resources.preset_cool_fade
import dev.thomas.camerafilter.resources.preset_hint
import dev.thomas.camerafilter.resources.preset_mono
import dev.thomas.camerafilter.resources.preset_original
import dev.thomas.camerafilter.resources.preset_title
import dev.thomas.camerafilter.resources.preset_undo
import dev.thomas.camerafilter.resources.preset_warm_film
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PresetPicker(
    selected: FilterPreset?,
    canUndo: Boolean,
    onSelect: (FilterPreset) -> Unit,
    onUndo: () -> Unit,
) {
    Text(stringResource(Res.string.preset_title), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(Res.string.preset_hint), style = MaterialTheme.typography.bodySmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterPreset.entries.forEach { preset ->
            val name = when (preset) {
                FilterPreset.ORIGINAL -> Res.string.preset_original
                FilterPreset.WARM_FILM -> Res.string.preset_warm_film
                FilterPreset.COOL_FADE -> Res.string.preset_cool_fade
                FilterPreset.MONO -> Res.string.preset_mono
            }
            FilterChip(
                selected = selected == preset,
                onClick = { onSelect(preset) },
                label = { Text(stringResource(name)) },
            )
        }
        if (canUndo) TextButton(onClick = onUndo) { Text(stringResource(Res.string.preset_undo)) }
    }
}
