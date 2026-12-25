package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import androidx.compose.ui.graphics.Color

/** The world of Snail Rush looks the same in every theme of the app, like the boards of the other games. */
internal object WorldColors {
    val lamp = Color(0xFFFFD98A)

    // Obstacles: the same signal everywhere, red and white means jump, yellow and black means duck, wood means dodge
    val barRed = Color(0xFFE53935)
    val barWhite = Color(0xFFFAFAFA)
    val gateYellow = Color(0xFFFFC107)
    val gateBlack = Color(0xFF263238)
    val crate = Color(0xFFD59A4A)
    val crateTop = Color(0xFFE8B566)
    val crateBand = Color(0xFF8C5A2B)

    val wagon = Color(0xFFC62828)
    val wagonStripe = Color(0xFFF5E6C8)
    val darkWagon = Color(0xFF8E1F24)
    val engine = Color(0xFF1F7A8C)
    val darkEngine = Color(0xFF165B69)
    val engineFace = Color(0xFFBFD8DC)
    val wagonRoof = Color(0xFFB9BEC4)
    val darkWagonRoof = Color(0xFF9CA3AB)
    val wagonSeam = Color(0xFF6B737C)
    val wagonEnd = Color(0xFFF2B632)
    val wagonWindow = Color(0xFF2C3A4A)
    val wagonBase = Color(0xFF333A44)
    val ramp = Color(0xFFFFA726)
    val rampArrow = Color(0xFFFFF3E0)

    val coin = Color(0xFFFFC107)
    val coinMiddle = Color(0xFFFFE082)
    val coinSwirl = Color(0xFFE08A00)
    val coinDark = Color(0xFF6B3A00)
    val slime = Color(0xFF9CCC3C)
    val slimeShine = Color(0xFFD4EE8A)

    val snailSkin = Color(0xFFF2B07B)
    val eye = Color(0xFFFFFFFF)
    val pupil = Color(0xFF20242B)
    val board = Color(0xFF6D4C41)
    val boardGrip = Color(0xFF424242)
    val wheel = Color(0xFFFF7043)
    val target = Color(0xFFFF5252)
    val followed = Color(0xFF26E0F5)
    val star = Color(0xFFFFD740)
    val dust = Color(0xFFF3EDE2)
    val wind = Color(0xFFFFFFFF)
    val podium = listOf(Color(0xFFFFC928), Color(0xFFB9C4D0), Color(0xFFD08A4E))
    val podiumEdge = Color(0xFFFFFFFF)
    val confetti = listOf(Color(0xFFFF4D5E), Color(0xFF2FA8FF), Color(0xFF38C95C), Color(0xFFFFD740))

    /** What is written onto the world. */
    val number = Color(0xFFFFFFFF)
    val numberEdge = Color(0xFF17212E)
    val life = Color(0xFFFF4D5E)
    val lostLife = Color(0xFF6B737C)

    /** Behind profile pictures that are not filled everywhere. */
    val pictureBackground = Color(0xFFF7EFE0)

    /** One per runner. */
    val shells = listOf(
        Color(0xFF3F7AD6), Color(0xFFE5533D), Color(0xFF8E5BD0), Color(0xFF26A69A),
        Color(0xFFF2A33A), Color(0xFFD84C8B), Color(0xFF7CB342), Color(0xFF5C6B7A),
    )
}
