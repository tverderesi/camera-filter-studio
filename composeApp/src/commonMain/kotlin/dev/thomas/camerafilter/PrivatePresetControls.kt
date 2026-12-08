package dev.thomas.camerafilter

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.thomas.camerafilter.resources.*
import org.jetbrains.compose.resources.stringResource

internal enum class PrivatePresetNotice { IMPORTED, ERROR }
internal data class PrivatePresetLibrary(
    val presets: List<PrivatePreset>,
    val notice: PrivatePresetNotice?,
    val busy: Boolean,
    val open: () -> Unit,
)

@Composable internal expect fun rememberPrivatePresetLibrary(): PrivatePresetLibrary

@Composable
internal fun PrivatePresetControls(
    library: PrivatePresetLibrary,
    query: String,
    selected: PrivatePreset?,
    enabled: Boolean,
    showLooks: Boolean = true,
    select: (PrivatePreset) -> Unit,
) {
    OutlinedButton(library.open, enabled = enabled && !library.busy) {
        Text(stringResource(Res.string.private_preset_import))
    }
    if (library.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    when (library.notice) {
        PrivatePresetNotice.IMPORTED -> Text(stringResource(Res.string.private_preset_loaded, library.presets.size))
        PrivatePresetNotice.ERROR -> Text(
            stringResource(Res.string.private_preset_error), color = MaterialTheme.colorScheme.error,
        )
        null -> Unit
    }
    if (library.presets.isEmpty() || !showLooks) return
    Text(stringResource(Res.string.private_preset_title), style = MaterialTheme.typography.titleSmall)
    selected?.let { Text(it.name, style = MaterialTheme.typography.titleMedium) }
    val groups = remember(library.presets, query) { groupPrivatePresets(library.presets, query) }
    if (groups.isEmpty()) Text(stringResource(Res.string.private_preset_no_match))
    for (group in groups) key(group.collection) {
        var override by remember(query.trim()) { mutableStateOf<Boolean?>(null) }
        val expanded = override ?: group.defaultOpen(query, selected)
        val stateLabel = stringResource(
            if (expanded) Res.string.private_preset_expanded else Res.string.private_preset_collapsed,
        )
        Surface(
            onClick = { override = !expanded },
            modifier = Modifier.fillMaxWidth().semantics { stateDescription = stateLabel },
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Row(
                Modifier.heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(group.collection, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                Text(group.presets.size.toString(), style = MaterialTheme.typography.labelMedium)
                Text(if (expanded) "▴" else "▾", Modifier.clearAndSetSemantics {})
            }
        }
        if (expanded) {
            LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(group.presets) { preset ->
                    FilterChip(
                        selected = preset == selected,
                        onClick = { select(preset) },
                        enabled = enabled,
                        label = {
                            Column(Modifier.width(136.dp).padding(vertical = 8.dp)) {
                                FilmArtwork(FilterPreset.ORIGINAL, Modifier.size(60.dp))
                                Text(preset.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(preset.collection, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelSmall)
                            }
                        },
                    )
                }
            }
        }
    }
}
