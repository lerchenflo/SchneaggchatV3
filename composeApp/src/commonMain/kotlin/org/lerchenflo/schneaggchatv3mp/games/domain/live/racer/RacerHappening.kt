package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

/** A moment worth showing: sparks, a shaking picture, a vibration. */
sealed interface RacerHappening {
    /** [id] of the vehicle or of the [Obstacle], null at the rail. [strength] as in [hitStrength]. */
    data class Hit(val userId: String, val kind: HitKind, val id: Int?, val strength: Double) : RacerHappening

    /** [isCaught]: by the line that chases the last ones, see [RacerChaser]. */
    data class Out(val userId: String, val isCaught: Boolean = false) : RacerHappening

    /** Off a bridge, or too slow for a jump. */
    data class Fell(val userId: String) : RacerHappening

    /** [isReal]: it counts in the result, else they only touch. [startsSlide]: the rammed car loses its grip. */
    data class Ram(val fromId: String, val toId: String, val sideways: Double, val forward: Double, val isReal: Boolean, val startsSlide: Boolean) : RacerHappening

    /** The own car passed a vehicle with [gap] meters between them. */
    data class CloseCall(val vehicle: Vehicle, val gap: Double) : RacerHappening

    /** The own rider has landed it, or is around in the air. */
    data class TrickDone(val trick: Trick) : RacerHappening

    /** It went on, how long it shines: [Drive.isFlashing]. */
    data class LightHorn(val userId: String) : RacerHappening

    data class Boost(val userId: String) : RacerHappening

    /** The own boost can be used now. */
    data object BoostReady : RacerHappening

    data class Finished(val userId: String) : RacerHappening
}
