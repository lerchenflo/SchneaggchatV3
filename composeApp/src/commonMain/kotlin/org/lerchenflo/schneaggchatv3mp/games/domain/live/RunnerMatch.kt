package org.lerchenflo.schneaggchatv3mp.games.domain.live

import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.LANES
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerItem
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerObject
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerSection
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerSpeed
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.SpeedCurve

/** LAST_RUNNER: the last one running wins. POINTS: the most points when the time is up. */
enum class RunnerMode { LAST_RUNNER, POINTS }

enum class RunnerStepKind { LANE, JUMP, DUCK }

enum class PushSide(val lanes: Int) { LEFT(-1), RIGHT(1) }

/** What a runner did at [at]. [lane] is where it leads to, also for a jump or duck. */
data class RunnerStep(val number: Int, val at: Long, val kind: RunnerStepKind, val lane: Int)

/** What the server knows of one runner. All times are the server's, 0: not now. */
data class RunnerStatus(
    val userId: String,
    val lane: Int,
    val lives: Int = 0,
    /** Earned, without the metres. */
    val points: Int = 0,
    /** How many metres the snail had come when its person joined, only those after that count as points. 0 for who runs from the start. */
    val metresFrom: Int = 0,
    val coins: Int = 0,
    /** Those that still slow the runner down. */
    val stumbles: List<Long> = emptyList(),
    val protectedUntil: Long = 0,
    /** Nobody can push the runner before, but obstacles still hurt. */
    val pushSafeUntil: Long = 0,
    val shieldUntil: Long = 0,
    val magnetUntil: Long = 0,
    val highJumpUntil: Long = 0,
    /** With the propeller. */
    val flyUntil: Long = 0,
    val doubleUntil: Long = 0,
    /** SLIME or STRONG_PUSH, until it is used. */
    val held: RunnerItem? = null,
    val outAt: Long? = null,
    val lastStep: RunnerStep? = null,
)

/** What the server told about the run. */
sealed interface RunnerEvent {
    data class Stepped(val userId: String, val step: RunnerStep) : RunnerEvent

    /** [thingId] null: over the edge of the track, or away for too long. [isSaved]: a shield took it. */
    data class Crashed(val userId: String, val at: Long, val thingId: Int?, val epoch: Int, val isSaved: Boolean, val isOut: Boolean) : RunnerEvent

    /** On slime, or against the side of a platform; [lane] is where the runner is afterwards. */
    data class Slipped(val userId: String, val at: Long, val thingId: Int, val lane: Int) : RunnerEvent

    /** [toId] null: nobody was there. [isBlocked]: a shield took it. [isHit]: a [Crashed] follows. [epoch] is the new one of [toId]. */
    data class Pushed(
        val fromId: String,
        val toId: String?,
        val side: PushSide,
        val at: Long,
        val toLane: Int?,
        val epoch: Int?,
        val isHit: Boolean,
        val isBlocked: Boolean,
    ) : RunnerEvent

    data class Took(val userId: String, val item: RunnerItem) : RunnerEvent

    data class Threw(val userId: String, val slime: RunnerObject) : RunnerEvent

    /** The own step doesn't count, the runner is in [lane]. */
    data class StepRefused(val number: Int, val lane: Int, val epoch: Int) : RunnerEvent

    /** The whole state came anew: somebody arrived or is back. */
    data object Renewed : RunnerEvent
}

/** Snail Rush: everybody runs on the same track and pushes the others off it. */
data class RunnerMatch(
    val startsAt: Long = 0,
    /** Null without a time limit the players know of. */
    val endsAt: Long? = null,
    val mode: RunnerMode = RunnerMode.LAST_RUNNER,
    val speed: SpeedCurve = RunnerSpeed.NORMAL,
    val lanes: Int = LANES,
    /** As chosen in the lobby. */
    val hasPushing: Boolean = true,
    /** Empty only when the user came back into a lobby whose match is already over. */
    val runners: List<RunnerStatus> = emptyList(),
    val sections: List<RunnerSection> = emptyList(),
    val objects: List<RunnerObject> = emptyList(),
    /** Goes up with everything that moves the own runner from outside; steps that name an older one don't count. */
    val epoch: Int = 0,
    val events: RecentEvents<RunnerEvent> = RecentEvents(),
    /** Set when the match is over. */
    val end: RunnerEnd? = null,
) : LiveMatch {
    fun statusOf(userId: String): RunnerStatus? = runners.find { it.userId == userId }
}

data class RunnerStanding(val userId: String, val place: Int, val points: Int, val coins: Int, val pushes: Int, val metres: Int, val lives: Int)

data class RunnerEnd(val winnerIds: List<String>, val standings: List<RunnerStanding>)
