package org.lerchenflo.schneaggchatv3mp.games.domain.live

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.time.DurationUnit
import kotlin.time.TimeSource

/** The other snails are shown this much later than they are, so a tick that comes a bit late is still there in time. */
private const val DELAY_MILLIS = 150.0

/** Without news a snail drives straight on for this long, then it waits. */
private const val MAX_GUESSED_TICKS = 1.5

/** In one tick a snail can't get further than this: it came back somewhere else. */
private const val MAX_TICK_DISTANCE = 2.0

/** How much slower or faster it plays to get back to [DELAY_MILLIS], for each tick it is off. Too little to be seen. */
private const val CATCH_UP_SHARE = 0.1
private const val MAX_CATCH_UP_TICKS = 2.0

/** Further off than this (the app was in the background) it jumps. */
private const val MAX_ERROR_TICKS = 10.0

/** Per tick: a connection that got slower is noticed after a few seconds. */
private const val LEAD_LOSS = 0.03

/**
 * Shows the snails of the others a moment late but evenly: ticks reach the device in bursts and with
 * gaps, here they wait until their time has come. All times are counted in ticks of the server.
 */
class SnailPlayback(private val tickMillis: Double, timeSource: TimeSource = TimeSource.Monotonic) {

    private class Moment(val tick: Long, val poses: Map<Int, IoPose>)

    private val startedAt = timeSource.markNow()
    private val now: Double get() = startedAt.elapsedNow().toDouble(DurationUnit.MILLISECONDS) / tickMillis

    /** Oldest first. The two before [shownTick] stay, to know where a snail was heading. */
    private val moments = ArrayDeque<Moment>()
    private var receivedTicks = 0

    /** How far the server's count is ahead of [now], going by the ticks that came the fastest. */
    private var lead = 0.0
    private var shownTick = 0.0
    private var advancedAt = 0.0

    fun add(tick: Long, snails: List<IoSnail>) {
        val measuredLead = tick - now
        // The first one is the start of the round, the next one only comes after the countdown
        if (receivedTicks < 2) {
            lead = measuredLead
            shownTick = tick - DELAY_MILLIS / tickMillis
        } else {
            lead = maxOf(lead - LEAD_LOSS, measuredLead)
        }
        receivedTicks++
        moments.addLast(Moment(tick, snails.associate { it.slot to it.pose }))
    }

    /** To be called with every frame of the display. */
    fun advance() {
        val time = now
        val passed = time - advancedAt
        advancedAt = time
        shownTick += passed
        val error = time + lead - DELAY_MILLIS / tickMillis - shownTick
        shownTick += if (abs(error) > MAX_ERROR_TICKS) error else error.coerceIn(-MAX_CATCH_UP_TICKS, MAX_CATCH_UP_TICKS) * CATCH_UP_SHARE * passed
        while (moments.size > 2 && moments[2].tick <= shownTick) moments.removeFirst()
    }

    /** Null for a snail that was not there lately. One that just came back stands still until its time has come. */
    fun poseOf(slot: Int): IoPose? {
        val before = moments.lastOrNull { it.tick <= shownTick }
        val next = moments.firstOrNull { it.tick > shownTick }
        val from = before?.poses?.get(slot) ?: return moments.firstNotNullOfOrNull { it.poses[slot] }
        if (next == null) return drivenOn(before, from, slot)
        val to = next.poses[slot] ?: return from
        if (isJump(before, from, next, to)) return from
        return from.onTheWayTo(to, share = (shownTick - before.tick) / (next.tick - before.tick))
    }

    private fun drivenOn(last: Moment, pose: IoPose, slot: Int): IoPose {
        val earlier = moments.lastOrNull { it.tick < last.tick } ?: return pose
        val earlierPose = earlier.poses[slot] ?: return pose
        if (isJump(earlier, earlierPose, last, pose)) return pose
        val share = (shownTick - last.tick).coerceAtMost(MAX_GUESSED_TICKS) / (last.tick - earlier.tick)
        return pose.copy(x = pose.x + (pose.x - earlierPose.x) * share, y = pose.y + (pose.y - earlierPose.y) * share)
    }

    private fun isJump(before: Moment, from: IoPose, next: Moment, to: IoPose): Boolean =
        hypot(to.x - from.x, to.y - from.y) > MAX_TICK_DISTANCE * (next.tick - before.tick)
}

private fun IoPose.onTheWayTo(other: IoPose, share: Double) = IoPose(
    x = x + (other.x - x) * share,
    y = y + (other.y - y) * share,
    angle = angle + angleBetween(angle, other.angle) * share,
)
