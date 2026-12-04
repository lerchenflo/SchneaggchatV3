package org.lerchenflo.schneaggchatv3mp.app.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import platform.UIKit.UIApplication
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene

/**
 * Sets the app's windows to the theme's light or dark style. The status bar picks its icon color
 * from that, and native UI (alerts, pickers, keyboard) matches the app theme too.
 */
@Composable
actual fun SystemBarAppearance(lightBackground: Boolean) {
    SideEffect {
        val style = if (lightBackground) {
            UIUserInterfaceStyle.UIUserInterfaceStyleLight
        } else {
            UIUserInterfaceStyle.UIUserInterfaceStyleDark
        }
        UIApplication.sharedApplication.connectedScenes
            .filterIsInstance<UIWindowScene>()
            .flatMap { scene -> scene.windows.filterIsInstance<UIWindow>() }
            .forEach { window -> window.overrideUserInterfaceStyle = style }
    }
}
