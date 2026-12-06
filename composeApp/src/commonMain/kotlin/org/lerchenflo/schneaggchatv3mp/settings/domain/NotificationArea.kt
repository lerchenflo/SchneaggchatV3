package org.lerchenflo.schneaggchatv3mp.settings.domain

import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong

/**
 * A shape the user drew on the map: pushes of the ticked [features] only come from inside the
 * enabled areas (plans/LOCATION_NOTIFICATIONS_PLAN.md). Only the server sees it, never others.
 * [id] is made here (UUID) and kept across edits; [polygon] is closed implicitly.
 */
data class NotificationArea(
    val id: String,
    val name: String?,
    val polygon: List<LatLong>,
    val enabled: Boolean,
    val features: Set<AreaFeature>,
)

/** What an area counts for; the name is the wire value. */
enum class AreaFeature {
    /** Police and radar sightings. */
    RADAR,

    /** New public events. */
    EVENTS;

    companion object {
        fun fromName(name: String): AreaFeature? = entries.firstOrNull { it.name == name }
    }
}

/**
 * Whether new public events can come "nearby": the setting "All nearby" adds the events inside an
 * enabled area ticked for events. Without one it gets only the hobby matches, like "Only my
 * hobbies" (the server never uses the live position).
 */
fun List<NotificationArea>.hasActiveEventArea(): Boolean = any { it.enabled && AreaFeature.EVENTS in it.features }

/** The server's limits for areas (contract 2026-12-03). */
object NotificationAreaLimits {
    const val MAX_AREAS = 10
    const val MIN_POINTS = 3
    const val MAX_POINTS = 100
    /** A drawn outline is simplified to at most this many points, so each stays easy to move (Q1). */
    const val DRAWN_MAX_POINTS = 30
    const val NAME_MAX_LENGTH = 40
}

/** Where pushes of one feature come from, for its status line under the area list. */
sealed interface AreaFeatureStatus {
    /** No area is ticked for it: from everywhere, as without areas. */
    data object Everywhere : AreaFeatureStatus

    /** Ticked areas exist but all are off: nothing comes (a pause). */
    data object Paused : AreaFeatureStatus

    /** Only from these enabled areas: their names, plus how many have none. */
    data class Areas(val names: List<String>, val unnamedCount: Int) : AreaFeatureStatus
}

/** The status line of [feature] for these areas. */
fun List<NotificationArea>.statusFor(feature: AreaFeature): AreaFeatureStatus {
    val ticked = filter { feature in it.features }
    if (ticked.isEmpty()) return AreaFeatureStatus.Everywhere
    val enabled = ticked.filter { it.enabled }
    if (enabled.isEmpty()) return AreaFeatureStatus.Paused
    return AreaFeatureStatus.Areas(
        names = enabled.mapNotNull { area -> area.name?.takeIf { it.isNotBlank() } },
        unnamedCount = enabled.count { it.name.isNullOrBlank() },
    )
}

/** Ticks or unticks [feature]; the last ticked feature stays, so an area always counts for something. */
fun Set<AreaFeature>.toggled(feature: AreaFeature): Set<AreaFeature> = when {
    feature !in this -> this + feature
    size > 1 -> this - feature
    else -> this
}

fun NotificationArea.withFeatureToggled(feature: AreaFeature): NotificationArea =
    copy(features = features.toggled(feature))

/** The list with [area] saved: an area with the same id is replaced in place, a new one goes last. */
fun List<NotificationArea>.withSaved(area: NotificationArea): List<NotificationArea> =
    if (any { it.id == area.id }) map { if (it.id == area.id) area else it } else this + area

/** The outline without the point at [index]; null when the rest would be no area any more. */
fun List<LatLong>.withPointRemoved(index: Int): List<LatLong>? {
    if (index !in indices || size <= NotificationAreaLimits.MIN_POINTS) return null
    return (take(index) + drop(index + 1)).takeIf { it.hasArea() }
}
