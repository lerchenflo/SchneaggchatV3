package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StageMood

/** The world of Snail Rush looks the same in every theme of the app, like the boards of the other games. */
internal object WorldColors {
    val grass = Color(0xFF7CC242)
    val darkGrass = Color(0xFF6DB437)
    val road = Color(0xFFC0AD92)
    val darkRoad = Color(0xFFA8957B)
    val roadJoint = Color(0xFF85745D)
    val roadLine = Color(0xFFE9DDC6)
    val curb = Color(0xFFE4DFD4)
    val darkCurb = Color(0xFFA9A192)
    val stone = Color(0xFF9C968A)
    val tuft = Color(0xFF559A2B)

    val trunk = Color(0xFF7A5230)
    val firs = listOf(Color(0xFF2E7D38), Color(0xFF388A3C), Color(0xFF43963F))
    val wall = Color(0xFFF4EAD6)
    val roof = Color(0xFFC1512F)
    val roofEdge = Color(0xFF7A4A2B)
    val window = Color(0xFFFFD98A)
    val fence = Color(0xFFB98452)
    val fencePost = Color(0xFF9A6B3F)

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

    /** Behind profile pictures that are not filled everywhere. */
    val pictureBackground = Color(0xFFF7EFE0)

    /** One per runner. */
    val shells = listOf(
        Color(0xFF3F7AD6), Color(0xFFE5533D), Color(0xFF8E5BD0), Color(0xFF26A69A),
        Color(0xFFF2A33A), Color(0xFFD84C8B), Color(0xFF7CB342), Color(0xFF5C6B7A),
    )

    val day = StageMood(
        sun = LightColor(Color(0xFFFFF1D6), 3.6f),
        ambient = LightColor(Color(0xFFBFE0FF), 1.15f),
        ground = LightColor(Color(0xFF9DBB6A), 0.55f),
        zenith = LightColor(Color(0xFF3F8FE8), 1f),
        horizon = LightColor(Color(0xFFCFEAFB), 1f),
        hazeStart = 45f,
        hazeDensity = 0.012f,
    )
}
