package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlinkerSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarReport
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DriverStatus

/**
 * Somebody in the race as this phone shows them. Inside a race all times are milliseconds since its start,
 * [startsAt] is that moment on the server's clock.
 */
sealed class Drive(status: DriverStatus, protected val startsAt: Long) {
    val userId: String = status.userId

    /** The newest from the server. */
    var status: DriverStatus = status
        private set

    /** How this car drives. Another one may still be chosen before the start. */
    val values: CarValues get() = carOf(status.look.model)

    /** Where the car is at the last whole millisecond. Whoever is out stays where it happened. */
    abstract val state: CarState

    /** Where it is drawn. */
    var shown: CarState = CarState(x = 0.0, place = 0.0, speed = 0.0, sideways = 0.0)
        private set
    abstract val controls: Controls

    var outAt: Long? = status.outAt?.minus(startsAt)
        internal set
    /** The line got them, their car is still whole. */
    var isCaught: Boolean = false
        internal set
    var finishedAt: Long? = status.finishedAt?.minus(startsAt)
        internal set
    /** Since when the car falls off a shortcut, null: it doesn't. */
    var fellAt: Long? = null
        protected set
    val isDriving: Boolean get() = outAt == null && finishedAt == null

    /** Until when the car goes round after it hit somebody from behind. */
    abstract fun isSpinning(now: Long): Boolean

    open fun isBoosting(now: Long): Boolean = now < status.boostUntil - startsAt

    open fun isProtected(now: Long): Boolean = now < status.protectedUntil - startsAt

    internal open fun follow(status: DriverStatus) {
        this.status = status
    }

    /**
     * Moves the drawn car on by the part of a millisecond after [state], see [shown].
     * Keywords: show, picture, smooth, move, millis, place
     */
    internal fun showAfter(millis: Double, shortcuts: RacerShortcuts) {
        val seconds = if (outAt == null) millis / 1000 else 0.0
        shown = state.straightOn(seconds, shortcuts).run { copy(turn = wrapped(turn + turnSpeed * seconds)) }
    }

    /** The fastest so far in this race, in meters per second. Only as long as this phone was there. */
    var topSpeed = 0.0
        private set

    /** How often the car has crashed into something, touching the side of it or a rail doesn't count. */
    var crashes = 0
        private set

    /**
     * Remembers the speed of this moment if it is the highest so far.
     * Keywords: top speed, fastest, result, statistics, keep
     */
    internal fun keepTopSpeed() {
        if (isDriving) topSpeed = maxOf(topSpeed, state.pace)
    }

    /**
     * One more for the result, if a hit of this [kind] is a crash. The side of something, a rail and hay are none.
     * Keywords: count, crash, hit, result, statistics
     */
    internal fun countCrash(kind: HitKind) {
        if (kind != HitKind.SCRAPE && kind != HitKind.RAIL && kind != HitKind.HAY) crashes++
    }

    /** How high above the road or the land it is, in meters: in the air after a ramp or a crest, or still on a ramp truck. */
    open val airHeight: Double get() = 0.0

    /** How much of the [airHeight] is the ramp truck under its wheels, in meters. */
    open val rampHeight: Double get() = 0.0

    /** How much of the trick in the [state] is done, from 0 to 1. */
    open val trickShare: Double get() = 0.0

    /**
     * How high above the road or the way the car is drawn, in meters: in a jump over a gap, below 0 while it falls. Without [airHeight].
     * Keywords: lift, height, jump, fall, air, picture
     */
    fun liftAt(now: Long, shortcuts: RacerShortcuts): Double {
        val falling = fellAt?.let { (now - it).coerceIn(0, FALL_MS) / 1000.0 } ?: 0.0
        return shortcuts.liftOf(shown) - GRAVITY * falling * falling / 2
    }

    /** What is left of the car, from 0 to 1. */
    val healthShare: Float get() = if (outAt != null) 0f else (status.health / values.health.toFloat()).coerceIn(0f, 1f)

    internal abstract val hornLight: HornLight

    fun isFlashing(now: Long): Boolean = isDriving && hornLight.isLit(now)

    /** Switched on by hand. */
    protected abstract val chosenBlinker: BlinkerSide

    val blinker: BlinkerSide get() = if (isDriving) chosenBlinker else BlinkerSide.OFF

    protected fun CarReport.millis(): Long = at - startsAt
}
