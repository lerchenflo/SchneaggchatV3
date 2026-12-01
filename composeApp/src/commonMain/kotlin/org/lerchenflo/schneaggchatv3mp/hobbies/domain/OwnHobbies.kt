package org.lerchenflo.schneaggchatv3mp.hobbies.domain

/**
 * The own hobbies while they are edited, with the rules the server enforces ([HobbyLimits]).
 * Every change returns a new list; a change the rules don't allow returns this one unchanged,
 * the screen keeps such changes from being offered at all ([canAddMore], [canStarMore],
 * [isNoteAllowed]).
 */
data class OwnHobbies(
    val list: List<UserHobby> = emptyList(),
) {
    val favouriteCount: Int get() = list.count { it.favourite }
    val canAddMore: Boolean get() = list.size < HobbyLimits.MAX_HOBBIES
    val canStarMore: Boolean get() = favouriteCount < HobbyLimits.MAX_FAVOURITES

    val ids: Set<String> get() = list.mapTo(HashSet()) { it.hobbyId }

    /** Adds [hobby] at the end. A star over the limit is dropped, the hobby still goes in. */
    fun add(hobby: UserHobby): OwnHobbies {
        if (!canAddMore || hobby.hobbyId in ids) return this
        return copy(list = list + hobby.copy(favourite = hobby.favourite && canStarMore))
    }

    /** Puts a removed [hobby] back at [index] (undo). */
    fun restore(hobby: UserHobby, index: Int): OwnHobbies {
        if (hobby.hobbyId in ids || !canAddMore) return this
        val star = hobby.favourite && canStarMore
        return copy(list = list.toMutableList().apply { add(index.coerceIn(0, size), hobby.copy(favourite = star)) })
    }

    fun remove(hobbyId: String): OwnHobbies =
        copy(list = list.filterNot { it.hobbyId == hobbyId })

    fun withLevel(hobbyId: String, level: HobbyLevel): OwnHobbies =
        update(hobbyId) { it.copy(level = level) }

    fun toggleFavourite(hobbyId: String): OwnHobbies = update(hobbyId) { hobby ->
        if (!hobby.favourite && !canStarMore) hobby else hobby.copy(favourite = !hobby.favourite)
    }

    /** A blank note removes it. A note over the limit is refused unless it is the stored one unchanged. */
    fun withNote(hobbyId: String, note: String): OwnHobbies = update(hobbyId) { hobby ->
        if (!isNoteAllowed(old = hobby.note, new = note)) hobby
        else hobby.copy(note = note.trim().takeIf { it.isNotEmpty() })
    }

    private fun update(hobbyId: String, transform: (UserHobby) -> UserHobby): OwnHobbies =
        copy(list = list.map { if (it.hobbyId == hobbyId) transform(it) else it })

    companion object {
        /**
         * A note may be at most [HobbyLimits.NOTE_MAX_LENGTH] long; a longer one (two notes joined
         * by an admin merge) stays only while it is not changed.
         */
        fun isNoteAllowed(old: String?, new: String): Boolean =
            new.trim().length <= HobbyLimits.NOTE_MAX_LENGTH || new.trim() == old
    }
}
