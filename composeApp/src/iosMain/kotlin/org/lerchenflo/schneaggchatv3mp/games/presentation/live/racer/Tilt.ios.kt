package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreMotion.CMMotionManager
import platform.UIKit.UIApplication
import platform.UIKit.UIInterfaceOrientationLandscapeLeft
import platform.UIKit.UIInterfaceOrientationLandscapeRight
import platform.UIKit.UIInterfaceOrientationPortraitUpsideDown
import platform.UIKit.UIWindowScene
import kotlin.math.asin

private const val UPDATE_SECONDS = 1.0 / 60

@Composable
internal actual fun rememberTilt(): Tilt? {
    val motion = remember { CMMotionManager().apply { deviceMotionUpdateInterval = UPDATE_SECONDS } }
    if (!motion.deviceMotionAvailable) return null
    LifecycleResumeEffect(motion) {
        motion.startDeviceMotionUpdates()
        onPauseOrDispose { motion.stopDeviceMotionUpdates() }
    }
    return remember(motion) { Tilt { asin(motion.downAcross().coerceIn(-1.0, 1.0)).toFloat() } }
}

/** How much of the way down goes to the right side of the picture. The sensor tells it from the device held upright. */
@OptIn(ExperimentalForeignApi::class)
private fun CMMotionManager.downAcross(): Double = deviceMotion?.gravity?.useContents {
    val orientation = UIApplication.sharedApplication.connectedScenes.firstNotNullOfOrNull { it as? UIWindowScene }?.interfaceOrientation
    when (orientation) {
        UIInterfaceOrientationLandscapeRight -> -y
        UIInterfaceOrientationLandscapeLeft -> y
        UIInterfaceOrientationPortraitUpsideDown -> -x
        else -> x
    }
} ?: 0.0

/** iOS only turns the picture when the device goes much further than anybody steers. */
@Composable
internal actual fun KeepOrientation() = Unit
