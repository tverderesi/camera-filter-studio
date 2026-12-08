package dev.thomas.camerafilter

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp

@Composable
internal fun FullWidthPhotoPreview(image: ImageBitmap, description: String, colorFilter: ColorFilter? = null) {
    // Both tabs scroll vertically, so preserve the bitmap's shape instead of capping its height.
    Image(
        bitmap = image,
        contentDescription = description,
        modifier = Modifier.fillMaxWidth().aspectRatio(image.width.toFloat() / image.height),
        contentScale = ContentScale.Fit,
        colorFilter = colorFilter,
    )
}

@Composable
internal fun PreviewControls(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content,
    )
}
