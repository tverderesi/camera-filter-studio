package dev.thomas.camerafilter

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import dev.thomas.camerafilter.resources.Res
import dev.thomas.camerafilter.resources.film_portra_400
import dev.thomas.camerafilter.resources.film_trix_400
import dev.thomas.camerafilter.resources.film_velvia_50
import org.jetbrains.compose.resources.painterResource

/** Film-reference photos, credited in docs/film-artwork.md; original looks use an unbranded tonal strip. */
@Composable
internal fun FilmArtwork(preset: FilterPreset, modifier: Modifier = Modifier) {
    val photo = when (preset) {
        FilterPreset.WARM_FILM -> Res.drawable.film_portra_400
        FilterPreset.VIVID_COLOR -> Res.drawable.film_velvia_50
        FilterPreset.HARD_MONO -> Res.drawable.film_trix_400
        else -> null
    }
    val frame = modifier.clip(RoundedCornerShape(7.dp))
    if (photo != null) {
        Image(painterResource(photo), null, frame, contentScale = ContentScale.Fit)
    } else {
        val colors = when (preset) {
            FilterPreset.BRIGHT_EDITORIAL -> listOf(Color(0xFF7C9B79), Color(0xFFE5E7C8), Color(0xFFF6E2BE))
            FilterPreset.COOL_FADE -> listOf(Color(0xFF506B7B), Color(0xFF789BA8), Color(0xFFC8DADE))
            FilterPreset.MONO -> listOf(Color(0xFF302D32), Color(0xFF827A79), Color(0xFFD8D2CE))
            else -> listOf(Color(0xFF625952), Color(0xFF998577), Color(0xFFD3C0AE))
        }
        val outline = MaterialTheme.colorScheme.outlineVariant
        Canvas(frame) {
            drawRect(Brush.verticalGradient(colors))
            val edge = size.height * .13f
            for (i in 0..6) {
                val x = size.width * (.065f + i * .13f)
                for (y in listOf(edge * .4f, size.height - edge * .8f)) {
                    drawRoundRect(outline.copy(alpha = .6f), Offset(x, y), Size(size.width * .065f, edge * .42f),
                        CornerRadius(size.width * .007f))
                }
            }
        }
    }
}
