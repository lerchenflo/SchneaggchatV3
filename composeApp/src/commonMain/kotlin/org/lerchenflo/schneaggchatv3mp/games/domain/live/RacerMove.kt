package org.lerchenflo.schneaggchatv3mp.games.domain.live

import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.HitKind

/** What this phone tells about the own car. [epoch] as in [RacerMatch.epoch], times are the server's. */
sealed interface RacerMove : LiveMove {
    data class Drive(val number: Int, val epoch: Int, val report: CarReport) : RacerMove

    /** [id] of the vehicle or of the obstacle, null at the rail. */
    data class Hit(val epoch: Int, val at: Long, val kind: HitKind, val id: Int?) : RacerMove

    /** [isOn] comes again and again while the button is held, false once when it is let go. */
    data class LightHorn(val at: Long, val isOn: Boolean) : RacerMove

    data class Boost(val at: Long) : RacerMove

    data class Blink(val side: BlinkerSide) : RacerMove

    /** Only before the start. */
    data class ChooseCar(val look: CarLook) : RacerMove
}
