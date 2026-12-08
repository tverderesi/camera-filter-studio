package dev.thomas.camerafilter

import android.content.Context
import android.content.ContextWrapper
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import kotlin.math.sqrt

@Composable
internal actual fun presetShakeEffect(enabled: Boolean, onShake: () -> Unit): Boolean {
    val context = LocalContext.current
    val sensors = remember(context) { context.getSystemService(SensorManager::class.java) }
    val accelerometer = remember(sensors) { sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }
    val lifecycle = remember(context) { lifecycleOwner(context)?.lifecycle }
    val select = rememberUpdatedState(onShake)

    DisposableEffect(sensors, accelerometer, lifecycle, enabled) {
        if (!enabled || sensors == null || accelerometer == null || lifecycle == null) {
            onDispose { }
        } else {
            var detector = PresetShakeDetector()
            var registered = false
            val listener = object : SensorEventListener {
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                override fun onSensorChanged(event: SensorEvent) {
                    if (!registered || event.values.size < 3 ||
                        !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return
                    val (x, y, z) = event.values
                    val magnitude = sqrt(x.toDouble() * x + y.toDouble() * y + z.toDouble() * z)
                    if (detector.sample(event.timestamp / 1_000_000, magnitude / SensorManager.GRAVITY_EARTH)) {
                        select.value()
                    }
                }
            }

            fun updateRegistration() {
                if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    if (!registered) {
                        detector = PresetShakeDetector()
                        registered = sensors.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_GAME)
                    }
                } else if (registered) {
                    registered = false
                    sensors.unregisterListener(listener)
                }
            }
            val observer = LifecycleEventObserver { _, _ -> updateRegistration() }
            lifecycle.addObserver(observer)
            updateRegistration()
            onDispose {
                lifecycle.removeObserver(observer)
                registered = false
                sensors.unregisterListener(listener)
            }
        }
    }

    return accelerometer != null && lifecycle != null
}

private fun lifecycleOwner(context: Context): LifecycleOwner? {
    var current = context
    while (true) {
        if (current is LifecycleOwner) return current
        val parent = (current as? ContextWrapper)?.baseContext ?: return null
        if (parent === current) return null
        current = parent
    }
}
