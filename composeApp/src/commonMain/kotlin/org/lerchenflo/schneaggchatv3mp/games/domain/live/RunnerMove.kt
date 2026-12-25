package org.lerchenflo.schneaggchatv3mp.games.domain.live

/** What this phone tells about the own run. [epoch] as in [RunnerMatch.epoch], times are the server's. */
sealed interface RunnerMove : LiveMove {
    data class Step(val epoch: Int, val step: RunnerStep) : RunnerMove

    data class Crash(val epoch: Int, val at: Long, val thingId: Int) : RunnerMove

    data class Slip(val epoch: Int, val at: Long, val thingId: Int) : RunnerMove

    data class CollectCoins(val coinIds: List<Int>) : RunnerMove

    data class TakeItem(val itemId: Int) : RunnerMove

    /** [targetId]: whom the player sees marked, they get pushed even if somebody else is nearer by now. */
    data class Push(val side: PushSide, val at: Long, val targetId: String?) : RunnerMove

    /** Throws the held slime. */
    data class ThrowSlime(val at: Long) : RunnerMove
}
