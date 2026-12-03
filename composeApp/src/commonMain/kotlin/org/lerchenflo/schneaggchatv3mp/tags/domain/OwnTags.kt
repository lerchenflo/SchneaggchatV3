package org.lerchenflo.schneaggchatv3mp.tags.domain

/**
 * The own tags while they are edited, with the rules the server enforces ([TagLimits]).
 * Every change returns a new list; a change the rules don't allow returns this one unchanged,
 * the screen keeps such changes from being offered at all ([canAddMore], [canStarMore],
 * [isNoteAllowed]).
 */
data class OwnTags(
    val list: List<UserTag> = emptyList(),
) {
    val favouriteCount: Int get() = list.count { it.favourite }
    val canAddMore: Boolean get() = list.size < TagLimits.MAX_TAGS
    val canStarMore: Boolean get() = favouriteCount < TagLimits.MAX_FAVOURITES

    val ids: Set<String> get() = list.mapTo(HashSet()) { it.tagId }

    /** Adds [tag] at the end. A star over the limit is dropped, the tag still goes in. */
    fun add(tag: UserTag): OwnTags {
        if (!canAddMore || tag.tagId in ids) return this
        return copy(list = list + tag.copy(favourite = tag.favourite && canStarMore))
    }

    /** Puts a removed [tag] back at [index] (undo). */
    fun restore(tag: UserTag, index: Int): OwnTags {
        if (tag.tagId in ids || !canAddMore) return this
        val star = tag.favourite && canStarMore
        return copy(list = list.toMutableList().apply { add(index.coerceIn(0, size), tag.copy(favourite = star)) })
    }

    fun remove(tagId: String): OwnTags =
        copy(list = list.filterNot { it.tagId == tagId })

    fun withLevel(tagId: String, level: TagLevel): OwnTags =
        update(tagId) { it.copy(level = level) }

    fun toggleFavourite(tagId: String): OwnTags = update(tagId) { tag ->
        if (!tag.favourite && !canStarMore) tag else tag.copy(favourite = !tag.favourite)
    }

    /** A blank note removes it. A note over the limit is refused unless it is the stored one unchanged. */
    fun withNote(tagId: String, note: String): OwnTags = update(tagId) { tag ->
        if (!isNoteAllowed(old = tag.note, new = note)) tag
        else tag.copy(note = note.trim().takeIf { it.isNotEmpty() })
    }

    private fun update(tagId: String, transform: (UserTag) -> UserTag): OwnTags =
        copy(list = list.map { if (it.tagId == tagId) transform(it) else it })

    companion object {
        /**
         * A note may be at most [TagLimits.NOTE_MAX_LENGTH] long; a longer one (two notes joined
         * by an admin merge) stays only while it is not changed.
         */
        fun isNoteAllowed(old: String?, new: String): Boolean =
            new.trim().length <= TagLimits.NOTE_MAX_LENGTH || new.trim() == old
    }
}
