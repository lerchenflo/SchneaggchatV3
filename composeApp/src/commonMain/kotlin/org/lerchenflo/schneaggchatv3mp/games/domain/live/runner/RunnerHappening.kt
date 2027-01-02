package org.lerchenflo.schneaggchatv3mp.games.domain.live.runner

import org.lerchenflo.schneaggchatv3mp.games.domain.live.PushSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerStepKind

/** A moment worth showing: sparks, a shaking picture, a vibration. */
sealed interface RunnerHappening {
    /** [thing] null: over the edge. [isSaved]: a shield took it. */
    data class Crash(val userId: String, val thing: RunnerObject?, val isSaved: Boolean) : RunnerHappening

    data class Slip(val userId: String, val thing: RunnerObject?) : RunnerHappening

    data class Out(val userId: String) : RunnerHappening

    /** A coin or item the own runner has now. */
    data class Pickup(val thing: RunnerObject) : RunnerHappening

    data class ItemTaken(val userId: String, val item: RunnerItem) : RunnerHappening

    /** Somebody pushes to the [side], whoever is there. The own swing is told at once, only the server knows whom it hits. */
    data class Swing(val userId: String, val side: PushSide) : RunnerHappening

    /** [toId] null: nobody was there. */
    data class Push(val fromId: String, val toId: String?, val side: PushSide, val isBlocked: Boolean) : RunnerHappening

    data class SlimeThrown(val userId: String, val slime: RunnerObject) : RunnerHappening

    /** The own runner came through under a [bar]. */
    data class DuckedUnder(val bar: RunnerObject) : RunnerHappening

    /** The own runner got out of the way of a [thing] only just in time. */
    data class CloseCall(val thing: RunnerObject) : RunnerHappening

    /** The own runner does something new. */
    data class OwnMove(val kind: RunnerStepKind) : RunnerHappening

    /** The own runner wanted further than the outermost lane. */
    data class EdgeTouched(val side: Int) : RunnerHappening
}
