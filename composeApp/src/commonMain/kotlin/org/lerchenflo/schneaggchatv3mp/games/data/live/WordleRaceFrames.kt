package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleFoundLetter
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleRaceGuess
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleRaceMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleRaceStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleRacer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleRacerResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleRound
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleRoundResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleSharedLetters
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleGuess
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleLetterState

/** Wordle race, server to app. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface WordleRaceFrame {
    @Serializable
    @SerialName("roundStart")
    data class RoundStart(
        val round: Int,
        val rounds: Int,
        val startsAt: Long,
        val endsAt: Long,
        val players: List<WordleRacerDto> = emptyList(),
    ) : WordleRaceFrame

    /** Only for the player: always all own rows of the round. */
    @Serializable
    @SerialName("myRows")
    data class MyRows(val round: Int, val rows: List<WordleRowDto> = emptyList()) : WordleRaceFrame

    /** Somebody guessed, only with the colors. */
    @Serializable
    @SerialName("progress")
    data class Progress(
        val round: Int,
        val userId: String,
        val states: List<WordleLetterState>,
        val isSolved: Boolean = false,
        val isDone: Boolean = false,
        val endsAt: Long,
    ) : WordleRaceFrame

    /** Letters that are in the word, without their places. */
    @Serializable
    @SerialName("letters")
    data class Letters(val round: Int, val found: List<WordleFoundLetterDto> = emptyList(), val mixed: String? = null) : WordleRaceFrame

    @Serializable
    @SerialName("roundEnd")
    data class RoundEnd(
        val round: Int,
        val solution: String,
        val results: List<WordleResultDto> = emptyList(),
        val standings: List<WordleStandingDto> = emptyList(),
        val nextAt: Long? = null,
    ) : WordleRaceFrame

    /** The running match for who joins or comes back. */
    @Serializable
    @SerialName("snapshot")
    data class Snapshot(
        val round: Int,
        val rounds: Int,
        val startsAt: Long,
        val endsAt: Long,
        val players: List<WordleRacerDto> = emptyList(),
        val letters: Letters? = null,
        val lastRoundEnd: RoundEnd? = null,
    ) : WordleRaceFrame

    @Serializable
    @SerialName("matchEnd")
    data class MatchEnd(val winnerIds: List<String> = emptyList(), val standings: List<WordleStandingDto> = emptyList()) : WordleRaceFrame
}

/** Wordle race, app to server. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface WordleRaceInput {
    @Serializable
    @SerialName("guess")
    data class Guess(val round: Int, val row: Int, val word: String) : WordleRaceInput
}

@Serializable
data class WordleRacerDto(
    val userId: String,
    val points: Int = 0,
    val rows: List<List<WordleLetterState>> = emptyList(),
    val isSolved: Boolean = false,
    val isDone: Boolean = false,
)

@Serializable
data class WordleFoundLetterDto(val letter: String, val userId: String)

@Serializable
data class WordleRowDto(val word: String, val states: List<WordleLetterState>)

@Serializable
data class WordleResultDto(val userId: String, val tries: Int? = null, val solvedMillis: Long? = null, val foundLetters: Int = 0, val points: Int = 0)

@Serializable
data class WordleStandingDto(val userId: String, val place: Int, val points: Int = 0, val totalMillis: Long = 0)

fun WordleRaceMatch?.after(frame: WordleRaceFrame): WordleRaceMatch {
    val before = this ?: WordleRaceMatch()
    return when (frame) {
        is WordleRaceFrame.RoundStart -> WordleRaceMatch(
            round = WordleRound(frame.round, frame.rounds, frame.startsAt, frame.endsAt),
            racers = frame.players.map { it.toRacer() },
            standings = before.standings,
        )
        is WordleRaceFrame.Snapshot -> WordleRaceMatch(
            round = WordleRound(frame.round, frame.rounds, frame.startsAt, frame.endsAt),
            racers = frame.players.map { it.toRacer() },
            letters = frame.letters?.toSharedLetters() ?: WordleSharedLetters(),
            firstSolverId = frame.players.find { it.isSolved }?.userId,
            // An older round's result is over, its follower is already running
            result = frame.lastRoundEnd?.takeIf { it.round == frame.round }?.toResult(),
            standings = frame.lastRoundEnd?.standings.orEmpty().map { it.toStanding() },
        )
        is WordleRaceFrame.MyRows ->
            if (frame.round == before.round?.number) before.copy(ownGuesses = frame.rows.map { WordleGuess(it.word, it.states) }) else before
        is WordleRaceFrame.Progress -> if (frame.round == before.round?.number) before.withProgress(frame) else before
        is WordleRaceFrame.Letters -> if (frame.round == before.round?.number) before.copy(letters = frame.toSharedLetters()) else before
        is WordleRaceFrame.RoundEnd -> before.copy(result = frame.toResult(), standings = frame.standings.map { it.toStanding() })
        is WordleRaceFrame.MatchEnd -> before.copy(winnerIds = frame.winnerIds.toSet(), standings = frame.standings.map { it.toStanding() })
    }
}

fun WordleRaceGuess.toInput(): WordleRaceInput = WordleRaceInput.Guess(round = round, row = row, word = word)

private fun WordleRaceMatch.withProgress(frame: WordleRaceFrame.Progress) = copy(
    round = round?.copy(endsAt = frame.endsAt),
    firstSolverId = firstSolverId ?: frame.userId.takeIf { frame.isSolved },
    racers = racers.map { racer ->
        if (racer.userId != frame.userId) {
            racer
        } else {
            racer.copy(rows = racer.rows + listOf(frame.states), isSolved = frame.isSolved, isDone = frame.isDone)
        }
    },
)

private fun WordleRacerDto.toRacer() = WordleRacer(userId, points, rows, isSolved, isDone)

private fun WordleRaceFrame.Letters.toSharedLetters() = WordleSharedLetters(
    found = found.mapNotNull { dto -> dto.letter.firstOrNull()?.let { WordleFoundLetter(it, dto.userId) } },
    mixed = mixed,
)

private fun WordleRaceFrame.RoundEnd.toResult() = WordleRoundResult(
    round = round,
    solution = solution,
    results = results.map { WordleRacerResult(it.userId, it.tries, it.solvedMillis, it.foundLetters, it.points) },
    nextAt = nextAt,
)

private fun WordleStandingDto.toStanding() = WordleRaceStanding(userId, place, points, totalMillis)
