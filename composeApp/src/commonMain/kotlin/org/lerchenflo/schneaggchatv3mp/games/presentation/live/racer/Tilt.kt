package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.runtime.Composable

/** How the device is held. */
internal fun interface Tilt {
    /** In radians: how far the right side of the picture hangs down. */
    fun angle(): Float
}

/** Null: this device can't tell. */
@Composable
internal expect fun rememberTilt(): Tilt?

/** While this is shown the picture stays upright or sideways as it is, steering would turn it over. */
@Composable
internal expect fun KeepOrientation()
