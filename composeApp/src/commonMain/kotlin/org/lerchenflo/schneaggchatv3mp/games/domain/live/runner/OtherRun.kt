package org.lerchenflo.schneaggchatv3mp.games.domain.live.runner

import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerStatus
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerStep
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerStepKind
import kotlin.math.exp

/** News are late by the way through the net. What they change is made up for within a few pictures instead of jumping. */
private const val CATCH_UP_MILLIS = 70.0

/** Along the track slower, so that nobody rolls backwards on the road. */
private const val CATCH_UP_DISTANCE_MILLIS = 250.0

/** Whoever dodged a platform at the last moment must not hop onto it until that news is here. */
private const val LATE_SECONDS = 0.15

/** Follows what the server tells about somebody else. */
class OtherRun(status: RunnerStatus, startsAt: Long, private val pace: RunnerPace, now: Long, grounds: List<RunnerObject>) : Run(status, startsAt) {
    override var body = status.toBody(pace, startsAt, now, grounds)
        private set

    private val comingSteps = ArrayDeque<RunnerStep>()

    private var error = ShownError(since = now)
    private var shownAt = now

    override fun xAt(now: Long): Double = super.xAt(now) + error.xAt(now)

    override fun heightAt(now: Long): Double = super.heightAt(now) + error.heightAt(now)

    override fun distanceAt(now: Long): Double = super.distanceAt(now) + error.distanceAt(now)

    fun advance(now: Long, grounds: List<RunnerObject>) {
        while (comingSteps.isNotEmpty() && comingSteps.first().at - startsAt <= now) carryOut(comingSteps.removeFirst())
        val hasDodged = grounds.any { isMaybeDodged(it, now) }
        body.advance(now, if (hasDodged) grounds.filterNot { isMaybeDodged(it, now) } else grounds, isJudged = false)
        shownAt = now
    }

    private fun isMaybeDodged(thing: RunnerObject, now: Long): Boolean {
        if (thing.kind != ObjectKind.PLATFORM || body.heightAt(now) >= PLATFORM_HEIGHT - 2 * EDGE_HELP) return false
        val distance = body.distanceAt(now)
        return distance - thing.placeAt(now, pace) in 0.0..(pace.speedAt(distance) + (thing.speed ?: 0.0)) * LATE_SECONDS
    }

    fun step(step: RunnerStep) = comingSteps.addLast(step)

    private fun carryOut(step: RunnerStep) = smoothly {
        val at = step.at - startsAt
        if (step.lane != body.lane) body.changeLane(at, step.lane, isSlow = isSlow(at))
        when (step.kind) {
            RunnerStepKind.LANE -> Unit
            RunnerStepKind.JUMP -> body.jump(at, isHigh = jumpsHigh(at))
            RunnerStepKind.DUCK -> body.duck(at)
        }
    }

    fun crash(at: Long, thing: RunnerObject?, isSaved: Boolean, isOut: Boolean) = smoothly {
        protectedFrom = at
        if (!isSaved) body.stumble(at)
        if (thing?.kind == ObjectKind.PLATFORM && body.heightAt(shownAt) < PLATFORM_HEIGHT - EDGE_HELP) body.putOnPlatform()
        if (isOut) outAt = at
    }

    fun slip(at: Long, toLane: Int, isSlime: Boolean) = smoothly {
        body.stumble(at)
        if (isSlime) slowUntil = at + SLOW_MS
        if (toLane != body.lane) body.changeLane(at, toLane)
    }

    fun getPushed(at: Long, toLane: Int?, isHit: Boolean) = smoothly {
        if (toLane != null && toLane != body.lane) body.changeLane(at, toLane)
        if (!isHit) body.stumble(at)
    }

    /** The server sent the whole state again. */
    fun restart(now: Long, grounds: List<RunnerObject>) = smoothly {
        comingSteps.clear()
        body = status.toBody(pace, startsAt, now, grounds)
        outAt = status.outAt?.minus(startsAt)
    }

    private fun smoothly(change: () -> Unit) {
        val x = xAt(shownAt)
        val height = heightAt(shownAt)
        val distance = distanceAt(shownAt)
        change()
        error = ShownError(
            since = shownAt,
            x = x - super.xAt(shownAt),
            height = height - super.heightAt(shownAt),
            distance = distance - super.distanceAt(shownAt),
        )
    }
}

/** How far the shown place was from the true one [since] the news came. It fades away. */
private class ShownError(private val since: Long, private val x: Double = 0.0, private val height: Double = 0.0, private val distance: Double = 0.0) {
    fun xAt(now: Long): Double = x * leftAt(now, CATCH_UP_MILLIS)

    fun heightAt(now: Long): Double = height * leftAt(now, CATCH_UP_MILLIS)

    fun distanceAt(now: Long): Double = distance * leftAt(now, CATCH_UP_DISTANCE_MILLIS)

    private fun leftAt(now: Long, millis: Double): Double = exp(-(now - since).coerceAtLeast(0) / millis)
}
