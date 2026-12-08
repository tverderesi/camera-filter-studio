package dev.thomas.camerafilter

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.thomas.camerafilter.resources.Res
import dev.thomas.camerafilter.resources.preset_bright_editorial
import dev.thomas.camerafilter.resources.preset_cool_fade
import dev.thomas.camerafilter.resources.preset_hard_mono
import dev.thomas.camerafilter.resources.preset_hint
import dev.thomas.camerafilter.resources.preset_mono
import dev.thomas.camerafilter.resources.preset_no_results
import dev.thomas.camerafilter.resources.preset_search
import dev.thomas.camerafilter.resources.preset_original
import dev.thomas.camerafilter.resources.preset_title
import dev.thomas.camerafilter.resources.preset_undo
import dev.thomas.camerafilter.resources.preset_vivid_color
import dev.thomas.camerafilter.resources.preset_warm_film
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PresetPicker(
    query: String,
    onQueryChange: (String) -> Unit,
    selected: FilterPreset?,
    canUndo: Boolean,
    enabled: Boolean = true,
    shakeEnabled: Boolean,
    onShakeEnabledChange: (Boolean) -> Unit,
    onSelect: (FilterPreset) -> Unit,
    onUndo: () -> Unit,
) {
    Text(stringResource(Res.string.preset_title), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(Res.string.preset_hint), style = MaterialTheme.typography.bodySmall)
    selected?.let { active ->
        // Keep the selected look visible even when the search hides it from the tray.
        val tones = MaterialTheme.colorScheme
        Row(
            modifier = Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(tones.surfaceContainerHigh)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilmArtwork(active, Modifier.size(width = 90.dp, height = 106.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(presetName(active)), color = tones.onSurface, style = MaterialTheme.typography.titleLarge)
                active.filmReference?.let { stock ->
                    Text(stock, color = tones.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        label = { Text(stringResource(Res.string.preset_search)) },
        singleLine = true,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    )
    val looks = FilterPreset.entries.map { preset -> preset to stringResource(presetName(preset)) }
    val matches = looks.filter { (preset, name) -> matchesFilmPreset(query, name, preset.filmReference) }
    PresetMotionControls(
        candidates = matches.map { it.first },
        selected = selected,
        enabled = enabled,
        shakeEnabled = shakeEnabled,
        onShakeEnabledChange = onShakeEnabledChange,
        onSelect = onSelect,
    )
    if (matches.isEmpty()) {
        Text(stringResource(Res.string.preset_no_results), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        matches.forEach { (preset, name) ->
            key(preset) {
                val active = selected == preset
                val shape = RoundedCornerShape(14.dp)
                var focused by remember { mutableStateOf(false) }
                val c = MaterialTheme.colorScheme
                Column(
                    modifier = Modifier.width(104.dp).clip(shape)
                        .background(if (active) c.secondaryContainer else c.surfaceContainer)
                        .border(
                            if (active || focused) 2.dp else 1.dp,
                            if (active || focused) c.primary else c.outlineVariant,
                            shape,
                        )
                        .onFocusChanged { focused = it.isFocused }
                        .selectable(selected = active, role = Role.RadioButton, enabled = enabled, onClick = { onSelect(preset) })
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    FilmArtwork(preset, Modifier.size(width = 76.dp, height = 66.dp))
                    Text(
                        name,
                        modifier = Modifier.heightIn(min = 32.dp),
                        color = if (active) c.onSecondaryContainer else c.onSurface,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                    )
                    if (preset.filmReference != null) {
                        Text(
                            preset.filmReference,
                            modifier = Modifier.heightIn(min = 28.dp),
                            color = if (active) c.onSecondaryContainer else c.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    } else {
                        Spacer(Modifier.heightIn(min = 28.dp))
                    }
                }
            }
        }
    }
    if (canUndo) TextButton(onClick = onUndo, enabled = enabled) { Text(stringResource(Res.string.preset_undo)) }
}


private fun presetName(preset: FilterPreset) = when (preset) {
    FilterPreset.ORIGINAL -> Res.string.preset_original
    FilterPreset.BRIGHT_EDITORIAL -> Res.string.preset_bright_editorial
    FilterPreset.WARM_FILM -> Res.string.preset_warm_film
    FilterPreset.COOL_FADE -> Res.string.preset_cool_fade
    FilterPreset.VIVID_COLOR -> Res.string.preset_vivid_color
    FilterPreset.MONO -> Res.string.preset_mono
    FilterPreset.HARD_MONO -> Res.string.preset_hard_mono
}
