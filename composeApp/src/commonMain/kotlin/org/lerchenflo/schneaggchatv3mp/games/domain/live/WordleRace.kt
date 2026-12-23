package org.lerchenflo.schneaggchatv3mp.games.domain.live

import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WORDLE_MAX_GUESSES
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleGuess
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleLetterState

/** One word of the race, the same for everybody. Times are server time. */
data class WordleRound(
    val number: Int,
    val count: Int,
    val startsAt: Long,
    /** Gets earlier once the first player has found the word. */
    val endsAt: Long,
)

/** Where a player is in the running round: only the colors of their guesses, never the letters. */
data class WordleRacer(
    val userId: String,
    /** Of the rounds before. */
    val points: Int,
    val rows: List<List<WordleLetterState>>,
    val isSolved: Boolean,
    val isDone: Boolean,
)

/** Who had [letter] in a guess first. */
data class WordleFoundLetter(val letter: Char, val userId: String)

/** What everybody is told about the word: letters without their places. */
data class WordleSharedLetters(
    /** In the order they were found; a letter that is in the word twice can be in here twice. */
    val found: List<WordleFoundLetter> = emptyList(),
    /** All letters out of order, once the first player has solved the word. */
    val mixed: String? = null,
) {
    /** For the keyboard, with what the user found out alone. */
    fun keyStates(own: Map<Char, WordleLetterState>): Map<Char, WordleLetterState> {
        val told = if (mixed != null) {
            ('A'..'Z').associateWith { if (it in mixed) WordleLetterState.PRESENT else WordleLetterState.ABSENT }
        } else {
            found.associate { it.letter to WordleLetterState.PRESENT }
        }
        return told + own
    }

    /** Without what [userId] found, for as long as the own row is still turning around. */
    fun without(userId: String): WordleSharedLetters = copy(found = found.filter { it.userId != userId })
}

/** [tries] and [solvedMillis] are null when the word was not found. [points] include one per [foundLetters]. */
data class WordleRacerResult(val userId: String, val tries: Int?, val solvedMillis: Long?, val foundLetters: Int = 0, val points: Int)

/** [nextAt] null: that was the last round. */
data class WordleRoundResult(val round: Int, val solution: String, val results: List<WordleRacerResult>, val nextAt: Long?)

data class WordleRaceStanding(val userId: String, val place: Int, val points: Int, val totalMillis: Long)

/** Everybody looks for the same word at the same time and is told the letters the others find. */
data class WordleRaceMatch(
    val round: WordleRound? = null,
    val racers: List<WordleRacer> = emptyList(),
    /** Empty for who only watches. */
    val ownGuesses: List<WordleGuess> = emptyList(),
    val letters: WordleSharedLetters = WordleSharedLetters(),
    /** Started the last seconds of [round]. */
    val firstSolverId: String? = null,
    /** Of [round], null while it is running. */
    val result: WordleRoundResult? = null,
    /** After the last finished round. */
    val standings: List<WordleRaceStanding> = emptyList(),
    /** Null until the match is over. */
    val winnerIds: Set<String>? = null,
) : LiveMatch {

    /** Who is closest to the word first, for everyone who watches. */
    val racersByProgress: List<WordleRacer>
        get() = racers.sortedWith(
            compareByDescending<WordleRacer> { it.isSolved }
                .thenBy { if (it.isSolved) it.rows.size else WORDLE_MAX_GUESSES }
                .thenByDescending { racer -> racer.rows.maxOfOrNull { row -> row.count { it == WordleLetterState.CORRECT } } ?: 0 }
        )
}

/** A full row of the own board. [row] counts from 0. */
data class WordleRaceGuess(val round: Int, val row: Int, val word: String) : LiveMove
