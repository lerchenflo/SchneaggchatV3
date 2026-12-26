package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import android.content.Context
import android.content.pm.ActivityInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import android.view.View
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlin.math.asin

@Composable
internal actual fun rememberTilt(): Tilt? {
    val view = LocalView.current
    val sensors = remember(view) { view.context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val sensor = remember(sensors) { sensors.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) } ?: return null
    val tilt = remember(view) { GravityTilt(view) }
    LifecycleResumeEffect(tilt, sensor) {
        sensors.registerListener(tilt, sensor, SensorManager.SENSOR_DELAY_GAME)
        onPauseOrDispose { sensors.unregisterListener(tilt) }
    }
    return tilt
}

/** The sensor tells where up is, seen from the device in its usual position. */
private class GravityTilt(private val view: View) : Tilt, SensorEventListener {
    private var upAcross = 0f

    override fun angle(): Float = asin((-upAcross / SensorManager.GRAVITY_EARTH).coerceIn(-1f, 1f))

    override fun onSensorChanged(event: SensorEvent) {
        upAcross = when (view.display?.rotation) {
            Surface.ROTATION_90 -> -event.values[1]
            Surface.ROTATION_180 -> -event.values[0]
            Surface.ROTATION_270 -> event.values[1]
            else -> event.values[0]
        }
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
}

@Composable
internal actual fun KeepOrientation() {
    val activity = LocalActivity.current ?: return
    DisposableEffect(activity) {
        val before = activity.requestedOrientation
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LOCKED
        onDispose { activity.requestedOrientation = before }
    }
}
