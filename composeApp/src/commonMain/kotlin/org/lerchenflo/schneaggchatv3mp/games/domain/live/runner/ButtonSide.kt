package org.lerchenflo.schneaggchatv3mp.games.domain.live.runner

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveSlot

/** Where the buttons for pushing and throwing are: with the thumb that does not swipe. */
@Serializable
enum class ButtonSide {
    LEFT, RIGHT;

    val opposite: ButtonSide get() = if (this == LEFT) RIGHT else LEFT
}

/** Where the side somebody chose last is kept. */
object ButtonSideSlot : GameSaveSlot {
    // Part of the stored key: never change it once shipped
    override val saveKey: String = "runner_buttons"
    override val daily: Boolean = false
}

const val BUTTON_SIDE_VERSION = 1
