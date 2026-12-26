package org.lerchenflo.schneaggchatv3mp.games.domain.live

private const val MAX_EVENTS = 80

/** The last ones of all [count] events, so that none gets lost when several come at once. */
data class RecentEvents<T>(val count: Int = 0, private val last: List<T> = emptyList()) {
    operator fun plus(event: T) = RecentEvents(count + 1, (last + event).takeLast(MAX_EVENTS))

    /** Those that came after the first [seen] ones. */
    fun after(seen: Int): List<T> = last.takeLast((count - seen).coerceAtLeast(0))
}
