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
fun NotificationArea.withFeatureToggled(feature: AreaFeature): NotificationArea = copy(
    features = when {
        feature !in features -> features + feature
        features.size > 1 -> features - feature
        else -> features
    }
)
