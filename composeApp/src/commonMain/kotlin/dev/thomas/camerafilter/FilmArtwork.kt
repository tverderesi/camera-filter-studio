package dev.thomas.camerafilter

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import dev.thomas.camerafilter.resources.Res
import dev.thomas.camerafilter.resources.roll_bright
import dev.thomas.camerafilter.resources.roll_cool
import dev.thomas.camerafilter.resources.roll_hard
import dev.thomas.camerafilter.resources.roll_mono
import dev.thomas.camerafilter.resources.roll_original
import dev.thomas.camerafilter.resources.roll_vivid
import dev.thomas.camerafilter.resources.roll_warm
import org.jetbrains.compose.resources.painterResource

/** Original text-free drawings. Preset and stock names are displayed separately. */
@Composable
internal fun FilmArtwork(preset: FilterPreset, modifier: Modifier = Modifier) {
    val drawing = when (preset) {
        FilterPreset.ORIGINAL -> Res.drawable.roll_original
        FilterPreset.BRIGHT_EDITORIAL -> Res.drawable.roll_bright
        FilterPreset.WARM_FILM -> Res.drawable.roll_warm
        FilterPreset.COOL_FADE -> Res.drawable.roll_cool
        FilterPreset.VIVID_COLOR -> Res.drawable.roll_vivid
        FilterPreset.MONO -> Res.drawable.roll_mono
        FilterPreset.HARD_MONO -> Res.drawable.roll_hard
    }
    Image(painterResource(drawing), contentDescription = null, modifier = modifier, contentScale = ContentScale.Fit)
}
