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

/** [tries] and [solvedMillis] are null when the word was not found. */
data class WordleRacerResult(val userId: String, val tries: Int?, val solvedMillis: Long?, val points: Int)

/** [nextAt] null: that was the last round. */
data class WordleRoundResult(val round: Int, val solution: String, val results: List<WordleRacerResult>, val nextAt: Long?)

data class WordleRaceStanding(val userId: String, val place: Int, val points: Int, val totalMillis: Long)

/** Everybody looks for the same word at the same time; few tries count most, being fast gives a bonus. */
data class WordleRaceMatch(
    val round: WordleRound? = null,
    val racers: List<WordleRacer> = emptyList(),
    /** Empty for who only watches. */
    val ownGuesses: List<WordleGuess> = emptyList(),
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
