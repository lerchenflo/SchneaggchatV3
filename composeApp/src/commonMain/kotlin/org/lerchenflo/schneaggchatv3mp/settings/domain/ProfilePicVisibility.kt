package org.lerchenflo.schneaggchatv3mp.settings.domain

/**
 * Who may see the own profile picture, and with the same values the own tags. Synced with the
 * server by the enum's name; the server applies it on every way to the picture or the tags.
 */
enum class ProfilePicVisibility {
    PUBLIC,
    FRIENDS_AND_GROUPS,
    FRIENDS;

    companion object {
        // The server's default for every user, existing ones included
        val DEFAULT = FRIENDS_AND_GROUPS

        // The server's default for the tags: they are for finding people (user, 2026-11-29)
        val TAGS_DEFAULT = PUBLIC

        fun fromName(name: String?, default: ProfilePicVisibility = DEFAULT): ProfilePicVisibility =
            entries.firstOrNull { it.name == name } ?: default
    }
}
