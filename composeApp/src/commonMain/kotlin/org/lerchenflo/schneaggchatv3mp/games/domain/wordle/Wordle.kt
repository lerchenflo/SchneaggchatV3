package org.lerchenflo.schneaggchatv3mp.games.domain.wordle

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty

/** Classic Wordle rules: five letters, six tries. */
const val WORDLE_WORD_LENGTH = 5
const val WORDLE_MAX_GUESSES = 6

enum class WordleLanguage {
    ENGLISH,
    GERMAN
}

/** Feedback for one letter; [UNUSED] only applies to keyboard keys not guessed yet. */
enum class WordleLetterState {
    CORRECT,
    PRESENT,
    ABSENT,
    UNUSED
}

@Serializable
data class WordleGuess(
    /** Uppercase A-Z, [WORDLE_WORD_LENGTH] letters. */
    val word: String,
    /** Per-letter feedback, same length and order as [word]. */
    val states: List<WordleLetterState>,
)

/** Language-independent puzzle word, picked at random from the local list of its language. */
@Serializable
data class WordlePuzzle(
    val language: WordleLanguage,
    /** Uppercase A-Z solution, [WORDLE_WORD_LENGTH] letters. */
    val solution: String,
    /** Attribution under the board; only games saved before the own word lists have one. */
    val sourceInfo: String? = null,
)

/** One game: the word to find and what was guessed so far. */
data class WordleGame(
    val puzzle: WordlePuzzle,
    /** Submitted guesses with their feedback, oldest first. */
    val guesses: List<WordleGuess> = emptyList(),
    /** Letters typed into the row below [guesses], not submitted yet. */
    val currentInput: String = "",
    val isSolved: Boolean = false,
    val isFailed: Boolean = false,
) {
    val isFinished: Boolean
        get() = isSolved || isFailed
}

/** The leaderboard difficulty encodes the word language (LOW = German, HIGH = English). */
val WordleLanguage.leaderboardDifficulty: GameDifficulty
    get() = when (this) {
        WordleLanguage.GERMAN -> GameDifficulty.LOW
        WordleLanguage.ENGLISH -> GameDifficulty.HIGH
    }

/**
 * Best feedback seen per letter, for coloring the on-screen keyboard.
 * CORRECT outranks PRESENT outranks ABSENT, so a letter never downgrades.
 */
fun List<WordleGuess>.keyStates(): Map<Char, WordleLetterState> {
    val states = mutableMapOf<Char, WordleLetterState>()
    for (guess in this) {
        guess.word.forEachIndexed { index, letter ->
            val next = guess.states.getOrNull(index) ?: return@forEachIndexed
            val current = states[letter]
            if (current == null || next.rank > current.rank) states[letter] = next
        }
    }
    return states
}

private val WordleLetterState.rank: Int
    get() = when (this) {
        WordleLetterState.UNUSED -> 0
        WordleLetterState.ABSENT -> 1
        WordleLetterState.PRESENT -> 2
        WordleLetterState.CORRECT -> 3
    }
