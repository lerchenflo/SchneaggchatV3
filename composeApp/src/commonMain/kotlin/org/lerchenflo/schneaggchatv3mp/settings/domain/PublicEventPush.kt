package org.lerchenflo.schneaggchatv3mp.settings.domain

/** Which new public events push (synced by name, replaces the hobby event switch). */
enum class PublicEventPush {
    OFF,

    /** Only events that match an own hobby. */
    HOBBIES,

    /** Every new public event (inside the event areas, if any). */
    ALL;

    companion object {
        // The server's default
        val DEFAULT = ALL

        fun fromName(name: String?): PublicEventPush = entries.firstOrNull { it.name == name } ?: DEFAULT
    }
}
