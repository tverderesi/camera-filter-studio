package dev.thomas.camerafilter

import androidx.compose.runtime.Composable

@Composable
internal actual fun presetShakeEffect(enabled: Boolean, onShake: () -> Unit): Boolean = false
