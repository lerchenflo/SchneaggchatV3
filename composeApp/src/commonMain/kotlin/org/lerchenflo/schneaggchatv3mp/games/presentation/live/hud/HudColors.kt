package org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud

import androidx.compose.ui.graphics.Color

/** What is written over the 3D pictures, the same in every theme of the app like the worlds themselves. */
internal object HudColors {
    val number = Color(0xFFFFFFFF)
    val numberEdge = Color(0xFF17212E)
    val life = Color(0xFFFF4D5E)
    val warningSign = Color(0xFFC62828)
    val lostLife = Color(0xFF6B737C)
    val healthGood = Color(0xFF3DCB78)
    val healthMiddle = Color(0xFFF5B324)

    /** The cold white of a light horn. */
    val headlight = Color(0xFFF1F6FF)
    val mirrorSky = Color(0xFF2C3A4A)
    val mirrorRoad = Color(0xFF141A22)
    val mirrorFrame = Color(0xFF8D99A6)
    val mirroredTraffic = Color(0xFF5C6670)

    /** Behind profile pictures that are not filled everywhere. */
    val pictureBackground = Color(0xFFF7EFE0)
}
