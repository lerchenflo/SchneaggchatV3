package org.lerchenflo.schneaggchatv3mp.app.theme

import androidx.compose.runtime.Composable

/**
 * Makes the system bars follow the app theme instead of the device's dark mode, so the status
 * bar icons stay visible when e.g. a light theme runs on a phone in dark mode. Call it once at
 * the root (not inside nested themes, which would leave their look behind when they close).
 */
@Composable
expect fun SystemBarAppearance(lightBackground: Boolean)
