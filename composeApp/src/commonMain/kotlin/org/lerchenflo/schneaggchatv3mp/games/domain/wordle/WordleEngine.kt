package org.lerchenflo.schneaggchatv3mp.games.domain.wordle

import org.lerchenflo.schneaggchatv3mp.games.domain.engine.ScoredGameRules
import kotlin.random.Random

sealed interface WordleMove {
    data class TypeLetter(val letter: Char) : WordleMove
    data object Backspace : WordleMove
    data object SubmitGuess : WordleMove
}

class WordleEngine(
    private val random: Random = Random.Default,
) : ScoredGameRules<WordleGame, WordleMove> {

    /** A fresh random word from the local lists — there is no limit on how many can be played. */
    fun newGame(language: WordleLanguage): WordleGame {
        val words = when (language) {
            WordleLanguage.GERMAN -> germanWordleWords
            WordleLanguage.ENGLISH -> englishWordleWords
        }
        return WordleGame(WordlePuzzle(language = language, solution = words[random.nextInt(words.size)]))
    }

    override fun apply(state: WordleGame, move: WordleMove): WordleGame {
        if (isOver(state)) return state
        return when (move) {
            is WordleMove.TypeLetter -> typeLetter(state, move.letter)
            WordleMove.Backspace ->
                if (state.currentInput.isEmpty()) state
                else state.copy(currentInput = state.currentInput.dropLast(1))
            WordleMove.SubmitGuess -> submitGuess(state)
        }
    }

    override fun isOver(state: WordleGame): Boolean = state.isFinished

    /**
     * The number of letters typed to get there, so solving on the first try scores
     * [WORDLE_WORD_LENGTH] and the sixth try scores six times that. Fewer is better here (the
     * server ranks WORDLE ascending), the elapsed time breaks ties.
     */
    override fun score(state: WordleGame): Long =
        (state.guesses.size.coerceAtLeast(1) * WORDLE_WORD_LENGTH).toLong()

    /** A complete row is checked right away — no extra confirmation step. */
    private fun typeLetter(game: WordleGame, letter: Char): WordleGame {
        if (game.currentInput.length >= WORDLE_WORD_LENGTH || !letter.isLetter()) return game
        val typed = game.copy(currentInput = game.currentInput + letter.uppercaseChar())
        return if (typed.currentInput.length == WORDLE_WORD_LENGTH) submitGuess(typed) else typed
    }

    /** No dictionary: the local lists are solution pools, so any five letters count as a guess. */
    private fun submitGuess(game: WordleGame): WordleGame {
        val word = game.currentInput
        if (word.length != WORDLE_WORD_LENGTH) return game
        val guesses = game.guesses + WordleGuess(word = word, states = evaluateGuess(word, game.puzzle.solution))
        val solved = word == game.puzzle.solution
        return game.copy(
            guesses = guesses,
            currentInput = "",
            isSolved = solved,
            isFailed = !solved && guesses.size >= WORDLE_MAX_GUESSES,
        )
    }

    /**
     * Standard Wordle marking: exact hits are taken first, then the remaining
     * letters are matched against the solution's leftovers, so a repeated letter is
     * only marked PRESENT as often as it actually occurs in the solution.
     */
    private fun evaluateGuess(guess: String, solution: String): List<WordleLetterState> {
        val states = MutableList(guess.length) { WordleLetterState.ABSENT }
        val leftovers = mutableMapOf<Char, Int>()

        for (i in guess.indices) {
            val solutionLetter = solution.getOrNull(i) ?: continue
            if (guess[i] == solutionLetter) {
                states[i] = WordleLetterState.CORRECT
            } else {
                leftovers[solutionLetter] = (leftovers[solutionLetter] ?: 0) + 1
            }
        }

        for (i in guess.indices) {
            if (states[i] == WordleLetterState.CORRECT) continue
            val available = leftovers[guess[i]] ?: 0
            if (available > 0) {
                states[i] = WordleLetterState.PRESENT
                leftovers[guess[i]] = available - 1
            }
        }

        return states
    }
}
