package dev.thomas.camerafilter

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap

/** Original illustration; the label palette never reproduces film packaging. */
@Composable
internal fun FilmCanister(preset: FilterPreset, selected: Boolean, modifier: Modifier = Modifier) {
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
        val center = w * .49f
        val edge = w * .16f
        val shellWidth = w * .66f
        val radius = CornerRadius(w * .075f)
        // A cartridge rests just above its shadow; a sliver of leader sticks out at the side.
        drawOval(Color(0x29000000), Offset(w * .08f, h * .87f), Size(w * .85f, h * .12f))
        drawRoundRect(
            Color(0xFF343943),
            Offset(w * .72f, h * .44f),
            Size(w * .22f, h * .39f),
            CornerRadius(w * .02f),
        )
        for (index in 0..3) {
            drawRoundRect(
                Color(0xFF6A7079),
                Offset(w * .84f, h * (.465f + index * .09f)),
                Size(w * .063f, h * .038f),
                CornerRadius(w * .01f),
            )
        }
        drawRoundRect(
            Brush.horizontalGradient(listOf(Color(0xFF3A414C), Color(0xFF9299A5), Color(0xFF323842))),
            Offset(edge, h * .13f),
            Size(shellWidth, h * .72f),
            radius,
        )
        drawRoundRect(
            Brush.horizontalGradient(listOf(paper.copy(alpha = .74f), paper, paper.copy(alpha = .8f))),
            Offset(edge, h * .30f),
            Size(shellWidth, h * .42f),
            CornerRadius(w * .028f),
        )
        drawLine(
            paper.copy(alpha = .65f), Offset(w * .24f, h * .35f), Offset(w * .73f, h * .35f),
            strokeWidth = h * .013f, cap = StrokeCap.Round,
        )
        drawLine(
            Color(0x470B1520), Offset(w * .24f, h * .65f), Offset(w * .73f, h * .65f),
            strokeWidth = h * .015f, cap = StrokeCap.Round,
        )
        drawLine(
            Color(0xAE0B1520), Offset(w * .26f, h * .53f), Offset(w * .52f, h * .53f),
            strokeWidth = h * .032f, cap = StrokeCap.Round,
        )
        // Ribbed metal caps give each swatch an edge; selected rolls carry a contrasting notch.
        for (y in listOf(.16f, .77f)) {
            drawRoundRect(Color(0xFF22262E), Offset(w * .115f, h * y), Size(w * .75f, h * .105f), radius)
            for (rib in 0..5) {
                val x = w * (.22f + .105f * rib)
                drawLine(Color(0xFF555D68), Offset(x, h * (y + .027f)), Offset(x, h * (y + .077f)), strokeWidth = w * .014f)
            }
        }
        drawRoundRect(Color(0xFF505865), Offset(center - w * .14f, h * .06f), Size(w * .28f, h * .12f), radius)
        if (selected) {
            drawCircle(Color(0xFF17263A), w * .09f, Offset(w * .68f, h * .49f))
            drawLine(
                Color(0xFFF1F7FC), Offset(w * .645f, h * .49f), Offset(w * .677f, h * .52f),
                strokeWidth = w * .018f, cap = StrokeCap.Round,
            )
            drawLine(
                Color(0xFFF1F7FC), Offset(w * .677f, h * .52f), Offset(w * .726f, h * .459f),
                strokeWidth = w * .018f, cap = StrokeCap.Round,
            )
        }
    }
}
