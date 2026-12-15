package org.lerchenflo.schneaggchatv3mp.events.domain

/** What an event change alert is about. Wire names, must match the server. */
enum class EventUpdateChange {
    START,
    LOCATION,
    CANCELLED,
    /** Sign-up deadline passed: the own Maybe got a place. */
    SIGNED_UP,
    /** Sign-up deadline passed: the event was full before the own Maybe got a place. */
    NOT_SIGNED_UP;

    companion object {
        /** Known names only; an unknown one from a newer server is skipped. */
        fun parse(names: List<String>): Set<EventUpdateChange> =
            names.mapNotNull { name -> entries.firstOrNull { it.name == name } }.toSet()
    }
}
