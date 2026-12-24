package org.lerchenflo.schneaggchatv3mp.games.domain.morse

import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.engine.RealtimeGameRules
import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting
import kotlin.random.Random

const val MORSE_MAX_ERRORS = 3

private const val HISTORY_LIMIT = 10
private const val MAX_CODE_DEPTH = 5
private const val POINTS_PER_CHAR = 10
private const val DASH_THRESHOLD_MILLIS = 200L

/** The challenge text is extended before fewer than this many characters are left. */
private const val MIN_TEXT_AHEAD = 30
private const val WORDS_PER_EXTENSION = 6

/** The code being keyed in, plus the [challenge] while one runs; without one it is free practice. */
data class MorseGame(
    val currentCode: String = "",
    val currentChar: Char? = null,
    val invalid: Boolean = false,
    val history: List<Char> = emptyList(),
    /** Challenge: the character just typed correctly, shown as a confirmation until the next press. */
    val confirmedChar: Char? = null,
    val challenge: MorseChallenge? = null,
)

/**
 * Challenge mode: the target text has to be typed in morse in correct order.
 * Points are awarded per correct character; after [MORSE_MAX_ERRORS] wrong characters the game is over.
 */
data class MorseChallenge(
    val targetText: String,
    val difficulty: GameDifficulty,
    /** Word list language, so the endless text keeps growing in the same language. */
    val language: LanguageSetting,
    val charTimeLimitMs: Long,
    val charTimeRemainingMs: Long = charTimeLimitMs,
    val currentIndex: Int = 0,
    val errors: Int = 0,
    val score: Int = 0,
    val isGameOver: Boolean = false,
    val isPaused: Boolean = false,
    val elapsedMillis: Long = 0L,
)

sealed interface MorseMove {
    /** The key was held for [heldMillis]: a dot when short, a dash when long. */
    data class Key(val heldMillis: Long) : MorseMove

    /** Accepts the character keyed in so far. */
    data object Commit : MorseMove
    data object Clear : MorseMove
    data object TogglePause : MorseMove
}

class MorseEngine(
    private val random: Random = Random.Default,
) : RealtimeGameRules<MorseGame, MorseMove> {

    override fun apply(state: MorseGame, move: MorseMove): MorseGame = when (move) {
        is MorseMove.Key -> addSymbol(state, if (move.heldMillis < DASH_THRESHOLD_MILLIS) "." else "-")
        MorseMove.Commit -> commit(state)
        MorseMove.Clear -> state.copy(currentCode = "", currentChar = null, invalid = false)
        MorseMove.TogglePause -> togglePause(state)
    }

    override fun isOver(state: MorseGame): Boolean = state.challenge?.isGameOver == true

    override fun score(state: MorseGame): Long = state.challenge?.score?.toLong() ?: 0L

    /** Runs down the time for the current character; once it is up that counts as an error. */
    override fun tick(state: MorseGame, deltaMillis: Long): MorseGame {
        val challenge = state.challenge ?: return state
        if (challenge.isGameOver) return state

        val remaining = challenge.charTimeRemainingMs - deltaMillis
        if (remaining > 0) return state.copy(challenge = challenge.copy(charTimeRemainingMs = remaining))

        // Holding the clock is only fair while the code can still become a character. A dead end
        // like ".-.-" is never committed, so it would freeze the timer for good.
        if (state.currentCode.isNotEmpty() && isLiveMorsePrefix(state.currentCode)) {
            return state.copy(challenge = challenge.copy(charTimeRemainingMs = 0L))
        }
        return state.copy(
            currentCode = "",
            currentChar = null,
            invalid = true,
            confirmedChar = null,
            challenge = challenge.withError(),
        )
    }

    fun startChallenge(state: MorseGame, difficulty: GameDifficulty, language: LanguageSetting): MorseGame =
        state.copy(
            currentCode = "",
            currentChar = null,
            invalid = false,
            confirmedChar = null,
            challenge = MorseChallenge(
                targetText = extendText("", currentIndex = 0, language = language),
                difficulty = difficulty,
                language = language,
                charTimeLimitMs = timePerCharMs(score = 0, difficulty = difficulty),
            ),
        )

    /** Back to free practice. */
    fun exitChallenge(state: MorseGame): MorseGame =
        state.copy(currentCode = "", currentChar = null, invalid = false, confirmedChar = null, challenge = null)

    /**
     * Time before an entered character is committed; in a challenge it shrinks along with the time
     * per character, in free practice it follows [practiceDifficulty].
     */
    fun autoCommitDelayMs(state: MorseGame, practiceDifficulty: GameDifficulty): Long {
        val challenge = state.challenge ?: return when (practiceDifficulty) {
            GameDifficulty.LOW -> 1200L
            GameDifficulty.MEDIUM -> 800L
            GameDifficulty.HIGH -> 500L
        }
        val ratio = when (challenge.difficulty) {
            GameDifficulty.LOW -> 1200.0 / 10000.0
            GameDifficulty.MEDIUM -> 800.0 / 7000.0
            GameDifficulty.HIGH -> 500.0 / 2500.0
        }
        return (challenge.charTimeLimitMs * ratio).toLong().coerceAtLeast(80L)
    }

    private fun addSymbol(state: MorseGame, symbol: String): MorseGame {
        val challenge = state.challenge
        if (challenge != null && (challenge.isGameOver || challenge.isPaused)) return state

        val newCode = state.currentCode + symbol
        if (newCode.length > MAX_CODE_DEPTH) {
            return state.copy(currentCode = "", currentChar = null, invalid = true, confirmedChar = null)
        }

        val resolved = charForCode(newCode)
        val updated = state.copy(currentCode = newCode, currentChar = resolved, invalid = false, confirmedChar = null)
        // Landed on the expected character: accept it at once instead of waiting out the
        // usual delay, so a correct run feels instant.
        val isExpected = resolved != null && resolved == challenge?.targetText?.getOrNull(challenge.currentIndex)
        return if (isExpected) commit(updated) else updated
    }

    private fun commit(state: MorseGame): MorseGame {
        val char = state.currentChar ?: return state
        val challenge = state.challenge
        val committed = state.copy(currentCode = "", currentChar = null, invalid = false)
        return when {
            challenge == null -> committed.copy(history = (state.history + char).takeLast(HISTORY_LIMIT))
            challenge.isPaused -> state
            challenge.isGameOver -> committed
            char == challenge.targetText[challenge.currentIndex] ->
                committed.copy(challenge = challenge.withCorrectChar(), confirmedChar = char)
            else -> committed.copy(challenge = challenge.withError(), invalid = true, confirmedChar = null)
        }
    }

    /** Pausing drops a half-entered code so resuming always starts clean. */
    private fun togglePause(state: MorseGame): MorseGame {
        val challenge = state.challenge ?: return state
        return when {
            challenge.isGameOver -> state
            challenge.isPaused -> state.copy(challenge = challenge.copy(isPaused = false))
            else -> state.copy(
                currentCode = "",
                currentChar = null,
                invalid = false,
                confirmedChar = null,
                challenge = challenge.copy(isPaused = true),
            )
        }
    }

    private fun MorseChallenge.withCorrectChar(): MorseChallenge {
        var nextIndex = currentIndex + 1
        while (nextIndex < targetText.length && targetText[nextIndex] == ' ') nextIndex++
        return copy(
            targetText = extendText(targetText, nextIndex, language),
            currentIndex = nextIndex,
            score = score + POINTS_PER_CHAR,
        ).withFreshCharTime()
    }

    private fun MorseChallenge.withError(): MorseChallenge =
        copy(errors = errors + 1, isGameOver = errors + 1 >= MORSE_MAX_ERRORS).withFreshCharTime()

    private fun MorseChallenge.withFreshCharTime(): MorseChallenge {
        val limit = timePerCharMs(score, difficulty)
        return copy(charTimeLimitMs = limit, charTimeRemainingMs = limit)
    }

    /**
     * Time for one character. Ramps up gradually with every correct character and caps at
     * WW2 military speed (300-650 ms/char).
     */
    private fun timePerCharMs(score: Int, difficulty: GameDifficulty): Long {
        val charsTyped = score / POINTS_PER_CHAR
        val (initial, decay, minLimit) = when (difficulty) {
            GameDifficulty.LOW -> Triple(10000L, 25L, 650L)       // ~18 WPM cap
            GameDifficulty.MEDIUM -> Triple(7000L, 20L, 450L)     // ~27 WPM WW2 operator cap
            GameDifficulty.HIGH -> Triple(2500L, 10L, 300L)       // ~40 WPM WW2 elite military speed
        }
        return (initial - charsTyped * decay).coerceAtLeast(minLimit)
    }

    private fun extendText(text: String, currentIndex: Int, language: LanguageSetting): String {
        if (text.length - currentIndex >= MIN_TEXT_AHEAD) return text
        val newWords = morseWordsFor(language).shuffled(random).take(WORDS_PER_EXTENSION).joinToString(" ")
        return if (text.isEmpty()) newWords else "$text $newWords"
    }
}
