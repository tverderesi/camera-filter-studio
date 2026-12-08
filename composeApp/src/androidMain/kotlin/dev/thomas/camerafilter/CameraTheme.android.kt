package dev.thomas.camerafilter

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

@Composable
internal actual fun cameraColorScheme(): ColorScheme {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return defaultCameraColorScheme()
    // Android also changes the resource configuration when system palette resources change.
    // Read the configuration-backed Context without caching a palette across configuration updates.
    val context = LocalContext.current
    return if (isSystemInDarkTheme()) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
}
