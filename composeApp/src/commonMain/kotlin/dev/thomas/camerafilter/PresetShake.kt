package dev.thomas.camerafilter

import androidx.compose.runtime.Composable

/** Returns sensor availability; never starts listening unless explicitly enabled. */
@Composable
internal expect fun presetShakeEffect(enabled: Boolean, onShake: () -> Unit): Boolean
