package org.lerchenflo.schneaggchatv3mp.games.domain.live

enum class WhoPhase { WRITE, GUESS, REVEAL }

/** One of the texts; who wrote it is secret until [WhoReveal]. */
data class WhoText(val id: String, val text: String)

data class WhoRevealedText(val id: String, val text: String, val authorId: String, val rightUserIds: Set<String>)

/** [gained] in the last round, already part of [points]. */
data class WhoScore(val userId: String, val points: Int, val gained: Int)

data class WhoReveal(val round: Int, val texts: List<WhoRevealedText>, val nextAt: Long?)

/** [recognized]: how often others knew that a text was theirs. */
data class WhoStanding(val userId: String, val place: Int, val points: Int, val recognized: Int)

sealed interface WhoMove : LiveMove {
    val round: Int

    /** The own text, a new one replaces it. */
    data class Write(override val round: Int, val text: String) : WhoMove

    /** All guesses so far, text id to user. [isDone]: nothing more to change. */
    data class Assign(override val round: Int, val guesses: Map<String, String>, val isDone: Boolean) : WhoMove

    /** Only the host's counts. */
    data class Next(override val round: Int) : WhoMove
}

/** Who Wrote It: everybody writes about themselves in secret, then all of them find out whose text is whose. */
data class WhoWroteItMatch(
    val phase: WhoPhase = WhoPhase.WRITE,
    val round: Int = 1,
    val rounds: Int = 1,
    /** Of the current phase. */
    val startsAt: Long = 0,
    val endsAt: Long = 0,
    val playerIds: List<String> = emptyList(),
    val writtenUserIds: Set<String> = emptySet(),
    val doneUserIds: Set<String> = emptySet(),
    val texts: List<WhoText> = emptyList(),
    /** Who has written one of [texts]. */
    val authorIds: List<String> = emptyList(),
    val ownTextId: String? = null,
    /** What the server has of the own text and the own guesses, only after coming back. */
    val ownText: String? = null,
    val ownGuesses: Map<String, String> = emptyMap(),
    val reveal: WhoReveal? = null,
    val scores: List<WhoScore> = emptyList(),
    /** Set when the match is over. */
    val end: WhoEnd? = null,
) : LiveMatch

data class WhoEnd(val winnerIds: List<String>, val standings: List<WhoStanding>)
