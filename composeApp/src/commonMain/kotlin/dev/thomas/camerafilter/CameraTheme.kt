package dev.thomas.camerafilter

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

@Composable
internal expect fun cameraColorScheme(): ColorScheme

@Composable
internal fun defaultCameraColorScheme(): ColorScheme =
    if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
