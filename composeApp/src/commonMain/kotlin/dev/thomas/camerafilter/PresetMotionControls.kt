package dev.thomas.camerafilter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.thomas.camerafilter.resources.Res
import dev.thomas.camerafilter.resources.preset_shake_toggle
import dev.thomas.camerafilter.resources.preset_shuffle
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PresetMotionControls(
    candidates: List<FilterPreset>,
    selected: FilterPreset?,
    enabled: Boolean,
    shakeEnabled: Boolean,
    onShakeEnabledChange: (Boolean) -> Unit,
    onSelect: (FilterPreset) -> Unit,
) {
    val canShuffle = enabled && candidates.any { it != selected }
    var visible by remember { mutableStateOf(false) }
    val shuffle = {
        if (canShuffle) chooseDifferentPreset(candidates, selected)?.let(onSelect)
        Unit
    }
    val sensorAvailable = presetShakeEffect(shakeEnabled && visible && canShuffle, shuffle)

    FlowRow(
        modifier = Modifier.onGloballyPositioned { coordinates ->
            val bounds = coordinates.boundsInWindow()
            visible = coordinates.size.height > 0 && bounds.width > 0f &&
                bounds.height >= coordinates.size.height * .5f
        },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TextButton(onClick = shuffle, enabled = canShuffle) {
            Text(stringResource(Res.string.preset_shuffle))
        }
        if (sensorAvailable) {
            Row(
                Modifier.heightIn(min = 48.dp).toggleable(
                    value = shakeEnabled,
                    role = Role.Switch,
                    onValueChange = onShakeEnabledChange,
                ).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(Res.string.preset_shake_toggle))
                Switch(checked = shakeEnabled, onCheckedChange = null)
            }
        }
    }
}
