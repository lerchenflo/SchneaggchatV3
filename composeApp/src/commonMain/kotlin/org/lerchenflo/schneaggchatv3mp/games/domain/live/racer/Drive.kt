package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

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

    /** How this car drives. */
    val values: CarValues get() = carOf(status.look.model)

    /** Where the car is seen. Whoever is out stays where it happened. */
    abstract val state: CarState
    abstract val controls: Controls

    var outAt: Long? = status.outAt?.minus(startsAt)
        internal set
    var finishedAt: Long? = status.finishedAt?.minus(startsAt)
        internal set
    val isDriving: Boolean get() = outAt == null && finishedAt == null

    /** Until when the car goes round after it hit somebody from behind. */
    abstract fun isSpinning(now: Long): Boolean

    open fun isBoosting(now: Long): Boolean = now < status.boostUntil - startsAt

    open fun isProtected(now: Long): Boolean = now < status.protectedUntil - startsAt

    internal open fun follow(status: DriverStatus) {
        this.status = status
    }

    protected fun CarReport.millis(): Long = at - startsAt
}
