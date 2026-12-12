package org.lerchenflo.schneaggchatv3mp.schneaggmap.domain

import org.lerchenflo.schneaggchatv3mp.utilities.geo.distanceMeters
import org.lerchenflo.schneaggchatv3mp.utilities.location.DeviceLocation
import kotlin.math.max
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** A fix at least this accurate is sent right away. */
private const val GOOD_ACCURACY_METERS = 25.0

/** Below this, a new position is GPS jitter of a phone that lies still. */
private const val MIN_MOVE_METERS = 20.0

/** The server stamps a position with its arrival, so an older fix would look current to friends. */
private val MAX_FIX_AGE = 60.seconds

/** How long to wait for a good fix before an inaccurate one is sent. */
private val GOOD_FIX_PATIENCE = 30.seconds

/** A phone that lies still repeats its position this often, so friends see that it is current. */
private val RESEND_INTERVAL = 30.seconds

/**
 * Decides which fixes of the own location go to the server. Keeps what was sent last, so use one
 * instance per tracking run.
 */
class OwnLocationSendRule {

    private class SentLocation(val coordinates: LatLong, val at: Instant)

    private var lastSent: SentLocation? = null
    private var waitingForGoodFixSince: Instant? = null

    /** What to send for [fix], null = nothing. Report a successful send with [onSent]. */
    fun locationToSend(fix: DeviceLocation, now: Instant): DeviceLocation? {
        if (now - Instant.fromEpochMilliseconds(fix.timestamp) > MAX_FIX_AGE) return null

        val goodEnough = isGoodEnough(fix, now)
        val last = lastSent
        return when {
            last != null && !fix.hasMovedFrom(last.coordinates) ->
                // The same coordinates again: no jitter on the friends' maps, but fresh speed and battery
                fix.copy(coordinates = last.coordinates).takeIf { now - last.at >= RESEND_INTERVAL }
            goodEnough -> fix
            else -> null
        }
    }

    fun onSent(location: DeviceLocation, now: Instant) {
        lastSent = SentLocation(location.coordinates, now)
    }

    /** Good accuracy, or no good fix came for [GOOD_FIX_PATIENCE]: then any accuracy will do. */
    private fun isGoodEnough(fix: DeviceLocation, now: Instant): Boolean {
        val isGood = fix.accuracyMeters != null && fix.accuracyMeters <= GOOD_ACCURACY_METERS
        val waitingSince = waitingForGoodFixSince
        if (isGood || waitingSince == null) waitingForGoodFixSince = now
        return isGood || (waitingSince != null && now - waitingSince >= GOOD_FIX_PATIENCE)
    }

    /** An inaccurate fix only counts as moved when it is further away than its own error. */
    private fun DeviceLocation.hasMovedFrom(other: LatLong): Boolean =
        distanceMeters(other, coordinates) > max(MIN_MOVE_METERS, accuracyMeters ?: 0.0)
}
