package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import org.lerchenflo.schneaggchatv3mp.games.domain.live.FadingOffset

/** Meters behind the last driver from which on nobody sees a vehicle any more, as on the server. */
private const val FORGOTTEN_BEHIND = 150.0
private const val CATCH_UP_MILLIS = 300.0

/** The vehicles that still matter for somebody. All times are milliseconds since the start. */
class Traffic {
    private var known: Map<Int, Vehicle> = emptyMap()
    private val current = LinkedHashMap<Int, Vehicle>()
    private val offsets = HashMap<Int, FadingOffset>()

    val vehicles: Collection<Vehicle> get() = current.values

    fun find(id: Int): Vehicle? = current[id]

    /** New ones, and those that drive on in another way. Their news are late, so they slide to the true place. */
    fun follow(next: Map<Int, Vehicle>, now: Long) {
        if (next === known) return
        for ((id, vehicle) in next) {
            val before = known[id]
            val isForgotten = before != null && id !in current
            if (before === vehicle || isForgotten) continue
            if (before != null) offsets[id] = FadingOffset(shownPlace(before, now) - vehicle.placeAt(now), since = now, CATCH_UP_MILLIS)
            current[id] = vehicle
        }
        known = next
    }

    fun forgetBehind(lastDriver: Double, now: Long) = forgetBefore(lastDriver - FORGOTTEN_BEHIND, now)

    /**
     * Takes away all vehicles before this [place] of the road, in meters. They don't come back.
     * Keywords: traffic, remove, vehicles, place, behind, parking lot
     */
    fun forgetBefore(place: Double, now: Long) {
        if (current.values.removeAll { it.placeAt(now) < place }) offsets.keys.retainAll(current.keys)
    }

    /** Where it is drawn. Hits count with its true place. */
    fun shownPlace(vehicle: Vehicle, now: Long): Double = vehicle.placeAt(now) + (offsets[vehicle.id]?.at(now) ?: 0.0)
}
