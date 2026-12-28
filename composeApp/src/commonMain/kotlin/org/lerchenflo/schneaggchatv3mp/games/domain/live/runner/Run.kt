package org.lerchenflo.schneaggchatv3mp.games.domain.live.runner

import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerStatus

/**
 * Somebody on the track as this phone shows them. Inside a run all times are milliseconds since its start,
 * [startsAt] is that moment on the server's clock.
 */
sealed class Run(status: RunnerStatus, protected val startsAt: Long) {
    val userId: String = status.userId

    /** The newest from the server. */
    var status: RunnerStatus = status
        internal set

    abstract val body: RunnerBody

    var outAt: Long? = status.outAt?.minus(startsAt)
        protected set
    val isRunning: Boolean get() = outAt == null

    protected var protectedFrom = Long.MIN_VALUE
    protected var slowUntil = 0L

    /** How far to the right of the first lane. */
    open fun xAt(now: Long): Double = body.xAt(now)

    open fun heightAt(now: Long): Double = body.heightAt(now)

    /** Whoever is out stays where it happened. */
    open fun distanceAt(now: Long): Double = body.distanceAt(outAt ?: now)

    fun isProtected(now: Long): Boolean = now in protectedFrom..<protectedFrom + PROTECTED_MS || now < status.protectedUntil - startsAt

    /**
     * Only from other runners, for a while after a push. [now] of the race.
     * Keywords: safe, protected, push, pushed, again
     */
    fun isSafeFromPush(now: Long): Boolean = now < status.pushSafeUntil - startsAt

    open fun isShielded(now: Long): Boolean = now < status.shieldUntil - startsAt

    fun hasMagnet(now: Long): Boolean = now < status.magnetUntil - startsAt

    fun jumpsHigh(now: Long): Boolean = now < status.highJumpUntil - startsAt

    fun hasDoublePoints(now: Long): Boolean = now < status.doubleUntil - startsAt

    /** Goes up into the air if the server says so, [at] is when it began. */
    internal fun startFlight(at: Long, now: Long) {
        val until = status.flyUntil - startsAt
        if (now < until) body.fly(at, until)
    }

    fun isSlow(now: Long): Boolean = now < slowUntil
}

/** The body of somebody who is already on their way at [now]. */
internal fun RunnerStatus.toBody(pace: RunnerPace, lanes: Int, startsAt: Long, now: Long, grounds: List<RunnerObject>): RunnerBody {
    val body = RunnerBody(lane, pace, lanes)
    stumbles.forEach { body.stumble(it - startsAt) }
    body.advance(now, emptyList(), isJudged = false)
    val distance = body.distanceAt(now)
    val isInsidePlatform = grounds.any { it.kind == ObjectKind.PLATFORM && it.lane == lane && distance - it.placeAt(now, pace) in 0.0..(it.length ?: 0.0) }
    if (isInsidePlatform) body.putOnPlatform()
    val landsAt = flyUntil - startsAt
    if (now < landsAt) body.fly(landsAt - FLY_MS, landsAt)
    return body
}
