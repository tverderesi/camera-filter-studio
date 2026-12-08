package dev.thomas.camerafilter

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path

/** An unbranded 35mm cartridge: thin crimped rims, a curved paper label, and a shaped film leader. */
@Composable
internal fun FilmCanister(preset: FilterPreset, modifier: Modifier = Modifier) {
    val paper = when (preset) {
        FilterPreset.ORIGINAL -> Color(0xFFC0C8C8)
        FilterPreset.BRIGHT_EDITORIAL -> Color(0xFFC8DBB5)
        FilterPreset.WARM_FILM -> Color(0xFFE3AB74)
        FilterPreset.COOL_FADE -> Color(0xFF9FBBCF)
        FilterPreset.VIVID_COLOR -> Color(0xFFDD99AF)
        FilterPreset.MONO -> Color(0xFFDDD9CE)
        FilterPreset.HARD_MONO -> Color(0xFFA9A3BB)
    }

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val left = w * .15f
        val bodyWidth = w * .58f
        val bodyTop = h * .17f
        val bodyBottom = h * .86f
        val curve = CornerRadius(w * .045f)

        drawOval(Color(0x26000000), Offset(w * .10f, h * .87f), Size(w * .82f, h * .09f))
        val leader = Path().apply {
            moveTo(w * .66f, h * .54f)
            quadraticTo(w * .84f, h * .49f, w * .97f, h * .54f)
            lineTo(w * .96f, h * .67f)
            quadraticTo(w * .83f, h * .65f, w * .81f, h * .76f)
            lineTo(w * .66f, h * .79f)
            close()
        }
        drawPath(
            leader,
            Brush.horizontalGradient(listOf(Color(0xFF302018), Color(0xFFB98656)), w * .68f, w * .97f),
        )
        for (index in 0..3) {
            drawRoundRect(Color(0x88412B24), Offset(w * (.73f + index * .055f), h * .563f),
                Size(w * .025f, h * .024f), CornerRadius(w * .004f))
        }

        drawRoundRect(
            Brush.horizontalGradient(listOf(Color(0xFF252428), Color(0xFF57585D), Color(0xFF1A191E)), left, left + bodyWidth),
            Offset(left, bodyTop), Size(bodyWidth, bodyBottom - bodyTop), curve,
        )
        drawRoundRect(
            Brush.horizontalGradient(listOf(paper.copy(alpha = .64f), paper, paper.copy(alpha = .72f)), left, left + bodyWidth),
            Offset(left, h * .27f), Size(bodyWidth, h * .48f), CornerRadius(w * .013f),
        )
        drawRect(Color(0x24000000), Offset(left, h * .64f), Size(bodyWidth, h * .075f))
        drawRoundRect(Color(0x740B1520), Offset(w * .24f, h * .45f), Size(w * .27f, h * .026f), curve)
        drawRoundRect(Color(0x480B1520), Offset(w * .24f, h * .51f), Size(w * .18f, h * .017f), curve)
        val metal = Brush.horizontalGradient(
            listOf(Color(0xFF44454B), Color(0xFFC3BEC0), Color(0xFF76757B), Color(0xFF39383E)), left, left + bodyWidth,
        )
        drawOval(metal, Offset(left, h * .132f), Size(bodyWidth, h * .105f))
        drawOval(Color(0xFF27262A), Offset(w * .37f, h * .107f), Size(w * .135f, h * .073f))
        drawRoundRect(metal, Offset(left - 1f, h * .199f), Size(bodyWidth + 2f, h * .028f), curve)
        drawRoundRect(metal, Offset(left - 1f, h * .829f), Size(bodyWidth + 2f, h * .033f), curve)
    }
}
