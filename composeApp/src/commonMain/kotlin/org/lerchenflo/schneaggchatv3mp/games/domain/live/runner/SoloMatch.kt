package org.lerchenflo.schneaggchatv3mp.games.domain.live.runner

import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerEvent
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerStatus
import kotlin.random.Random

/** The same for everybody, otherwise the high scores could not be compared. */
private const val SOLO_LANES = 3

/** The patterns get as hard as in a normal online match and then stay so: what ends every run is the speed. */
private val SOLO_DIFFICULTY = RunnerDifficulty.of(RunnerSpeed.NORMAL)

/** Those that need nobody else on the track. */
private val SOLO_ITEMS = listOf(RunnerItem.MAGNET, RunnerItem.SHIELD, RunnerItem.HIGH_JUMP, RunnerItem.PROPELLER, RunnerItem.DOUBLE_POINTS)

/** For the countdown. */
private const val LEAD_MS = 3_000L
private const val TRACK_AHEAD_MS = 12_000L
private const val KEPT_BEHIND = 40.0

/** After a hanging picture the race is this far behind and still has to run into what lies there. */
private const val KEPT_BEHIND_MS = 2_000L

// As long as the server gives them in an online match
private const val MAGNET_MS = 8_000L
private const val SHIELD_MS = 20_000L
private const val HIGH_JUMPS_MS = 8_000L
private const val DOUBLE_POINTS_MS = 10_000L

/** Starts faster than [RunnerSpeed.NORMAL], is at the top speed of that after a minute and a half and goes on getting faster, so no run lasts forever. */
internal object SoloSpeed : SpeedCurve {
    private const val SECONDS_TO_NORMAL_TOP = 90
    override val start = 13.0
    override val gain = (RunnerSpeed.NORMAL.top - start) / SECONDS_TO_NORMAL_TOP
    override val top = Double.POSITIVE_INFINITY
}

/**
 * One player alone on the track, until the first crash. Takes the place of the server for a [RunnerRace]: builds the
 * track with [RunnerTrack] and answers what the race sends. All times are those of the caller's clock, which begins at 0.
 */
class SoloMatch(private val userId: String, random: Random = Random.Default) {
    private val pace = RunnerPace(SoloSpeed)
    private val track = RunnerTrack(SoloSpeed, SOLO_ITEMS, random, SOLO_LANES, SOLO_DIFFICULTY)
    private val heard = ArrayDeque<RunnerMove>()

    var match: RunnerMatch
        private set

    private val runner: RunnerStatus get() = match.runners.single()

    init {
        buildTrack(runMillis = 0)
        match = RunnerMatch(
            startsAt = LEAD_MS,
            mode = RunnerMode.POINTS,
            speed = SoloSpeed,
            lanes = SOLO_LANES,
            hasPushing = false,
            runners = listOf(RunnerStatus(userId, lane = SOLO_LANES / 2, lives = 1)),
            sections = track.sections.toList(),
            objects = track.objects.toList(),
        )
    }

    /**
     * Keeps a move until the next [goOn]. The race sends in the middle of its own step and must not be changed there.
     * Keywords: move, input, send, queue, crash, coins
     */
    fun hear(move: RunnerMove) {
        heard += move
    }

    /**
     * Builds what is missing of the track and answers all moves so far. The same [RunnerMatch] as before if nothing happened.
     * Keywords: tick, update, track, answer, moves, solo
     */
    fun goOn(now: Long): RunnerMatch {
        if (buildTrack(now - match.startsAt)) match = match.copy(sections = track.sections.toList(), objects = track.objects.toList())
        while (heard.isNotEmpty()) answer(heard.removeFirst(), now)
        return match
    }

    /**
     * Whether something was added. [runMillis] since the start of the run, before it negative.
     * Keywords: track, build, ahead, obstacles, pieces
     */
    private fun buildTrack(runMillis: Long): Boolean {
        val neededUntil = pace.distanceAt(runMillis.coerceAtLeast(0) + TRACK_AHEAD_MS)
        if (track.until >= neededUntil) return false
        while (track.until < neededUntil) track.build()
        track.forgetBefore(pace.distanceAt(runMillis - KEPT_BEHIND_MS) - KEPT_BEHIND)
        return true
    }

    /**
     * Whatever comes after the crash doesn't count. Steps and slips are already done by the race itself.
     * Keywords: answer, move, crash, coins, item, rules
     */
    private fun answer(move: RunnerMove, now: Long) {
        if (runner.outAt != null) return
        when (move) {
            is RunnerMove.Crash -> crash(move.at, move.thingId)
            is RunnerMove.CollectCoins -> collect(move.coinIds.size, now)
            is RunnerMove.TakeItem -> track.find(move.itemId)?.item?.let { take(it, now) }
            is RunnerMove.Step, is RunnerMove.Slip, is RunnerMove.Push, is RunnerMove.ThrowSlime -> Unit
        }
    }

    /**
     * The end of the run, unless a shield takes it.
     * Keywords: crash, out, end, shield, saved
     */
    private fun crash(at: Long, thingId: Int) {
        val isSaved = at < runner.shieldUntil
        val status = if (isSaved) runner.copy(shieldUntil = 0, protectedUntil = at + PROTECTED_MS) else runner.copy(lives = 0, outAt = at)
        change(status, RunnerEvent.Crashed(userId, at, thingId, match.epoch, isSaved, isOut = !isSaved))
    }

    /**
     * Each one counts twice with double points.
     * Keywords: coins, points, collect, score, double
     */
    private fun collect(count: Int, now: Long) {
        val points = count * COIN_POINTS * if (now < runner.doubleUntil) 2 else 1
        change(runner.copy(coins = runner.coins + count, points = runner.points + points))
    }

    /**
     * Starts what the [item] does.
     * Keywords: item, pickup, magnet, shield, propeller, effect
     */
    private fun take(item: RunnerItem, now: Long) {
        val status = when (item) {
            RunnerItem.MAGNET -> runner.copy(magnetUntil = now + MAGNET_MS)
            RunnerItem.SHIELD -> runner.copy(shieldUntil = now + SHIELD_MS)
            RunnerItem.HIGH_JUMP -> runner.copy(highJumpUntil = now + HIGH_JUMPS_MS)
            RunnerItem.PROPELLER -> (now + FLY_MS).let { runner.copy(flyUntil = it, protectedUntil = maxOf(runner.protectedUntil, it + LANDING_SAFE_MS)) }
            RunnerItem.DOUBLE_POINTS -> runner.copy(doubleUntil = now + DOUBLE_POINTS_MS)
            RunnerItem.SLIME, RunnerItem.STRONG_PUSH -> return
        }
        change(status, RunnerEvent.Took(userId, item))
    }

    /**
     * Puts the new [status] into the match, with the [event] that led to it.
     * Keywords: change, status, event, match, update
     */
    private fun change(status: RunnerStatus, event: RunnerEvent? = null) {
        match = match.copy(runners = listOf(status), events = if (event == null) match.events else match.events + event)
    }
}
