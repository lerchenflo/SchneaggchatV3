package org.lerchenflo.schneaggchatv3mp.games.presentation.live.wordle

import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleFoundLetter
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleRaceMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleRaceStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleRacer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleRacerResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleRound
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleRoundResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleSharedLetters
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleEngine
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleGame
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleGuess
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleLanguage
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleMove
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordlePuzzle
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewLobbyState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewUsers

// Sample data for the previews of the Wordle race only

private const val PREVIEW_SOLUTION = "KATZE"

private fun previewGuesses(vararg words: String): List<WordleGuess> {
    val engine = WordleEngine()
    val start = WordleGame(WordlePuzzle(language = WordleLanguage.GERMAN, solution = PREVIEW_SOLUTION))
    return words.flatMap { it.toList() }.fold(start) { game, letter -> engine.apply(game, WordleMove.TypeLetter(letter)) }.guesses
}

private fun previewRacer(userId: String, points: Int, vararg words: String): WordleRacer {
    val rows = previewGuesses(*words).map { it.states }
    val isSolved = words.lastOrNull() == PREVIEW_SOLUTION
    return WordleRacer(userId, points, rows, isSolved = isSolved, isDone = isSolved)
}

/** Anna plays, unless [ownUserId] is somebody who only watches. */
internal fun previewWordleRaceState(ownUserId: String = "anna", endsAt: Long = 74_000L) = WordleRaceState(
    ownUserId = ownUserId,
    lobby = previewLobbyState().lobby?.copy(settings = mapOf("language" to "DE")),
    match = WordleRaceMatch(
        round = WordleRound(number = 2, count = 3, startsAt = 0L, endsAt = endsAt),
        racers = listOf(
            previewRacer("anna", 7, "HAUSE", "TANTE"),
            previewRacer("ben", 9, "RADIO", "LAMPE", "KATZE"),
            previewRacer("clara", 4, "STERN"),
            previewRacer("david", 0, "BLUME", "TASSE", "TANTE"),
        ),
        ownGuesses = if (ownUserId == "anna") previewGuesses("HAUSE", "TANTE") else emptyList(),
        letters = previewSharedLetters.copy(mixed = "ZKEAT"),
        firstSolverId = "ben",
        standings = previewWordleStandings,
    ),
    users = previewUsers,
    typed = "KA",
)

internal val previewSharedLetters = WordleSharedLetters(found = listOf(WordleFoundLetter('A', "ben"), WordleFoundLetter('T', "david")))

internal val previewWordleStandings = listOf(
    WordleRaceStanding("ben", place = 1, points = 16, totalMillis = 95_000),
    WordleRaceStanding("anna", place = 2, points = 12, totalMillis = 140_000),
    WordleRaceStanding("clara", place = 3, points = 4, totalMillis = 260_000),
    WordleRaceStanding("david", place = 4, points = 0, totalMillis = 360_000),
)

internal val previewWordleRoundResult = WordleRoundResult(
    round = 2,
    solution = PREVIEW_SOLUTION,
    results = listOf(
        WordleRacerResult("ben", tries = 3, solvedMillis = 41_000, foundLetters = 1, points = 8),
        WordleRacerResult("anna", tries = 4, solvedMillis = 58_000, points = 5),
        WordleRacerResult("clara", tries = null, solvedMillis = null, points = 0),
        WordleRacerResult("david", tries = null, solvedMillis = null, points = 0),
    ),
    nextAt = 5_000L,
)
