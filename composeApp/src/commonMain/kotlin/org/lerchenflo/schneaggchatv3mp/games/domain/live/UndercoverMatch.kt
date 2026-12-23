package org.lerchenflo.schneaggchatv3mp.games.domain.live

import org.lerchenflo.schneaggchatv3mp.games.domain.undercover.UndercoverRole
import org.lerchenflo.schneaggchatv3mp.games.domain.undercover.UndercoverWinner

/** The server refuses longer clues and guesses. */
const val MAX_UNDERCOVER_TEXT_LENGTH = 40

enum class UndercoverLivePhase { READ_WORD, CLUES, VOTING, VOTE_RESULT, MR_WHITE_GUESS }

/** [role] is null as long as the player is in the game. */
data class UndercoverLivePlayer(val userId: String, val isAlive: Boolean, val role: UndercoverRole?, val isGone: Boolean = false)

/** [text] null: the time was up. */
data class UndercoverClue(val round: Int, val userId: String, val text: String?)

data class UndercoverBallot(val userId: String, val targetId: String)

/** [outUserId] null: a tie, or nobody voted. */
data class UndercoverVote(val round: Int, val ballots: List<UndercoverBallot>, val outUserId: String?)

/** What only this user knows. [word] null: this user is Mr. White, maybe with a [tip]. */
data class UndercoverSecret(val word: String?, val tip: String?)

/** [text] null: no guess in time. */
data class UndercoverGuess(val userId: String, val text: String?, val isRight: Boolean)

data class UndercoverEnd(
    val winner: UndercoverWinner,
    val winnerIds: Set<String>,
    val civilianWord: String,
    val undercoverWord: String,
    val players: List<UndercoverLivePlayer>,
    val guesses: List<UndercoverGuess>,
)

/** Everybody describes their secret word with one clue per round, and the vote throws out who seems to have another one. */
data class UndercoverMatch(
    /** Every move names the step it was made for, so nothing late lands in the wrong turn. */
    val step: Int = 0,
    /** 0 while everyone reads their word. */
    val round: Int = 0,
    val phase: UndercoverLivePhase = UndercoverLivePhase.READ_WORD,
    val phaseEndsAt: Long = 0,
    /** Who gives a clue or guesses now. */
    val currentPlayerId: String? = null,
    /** In the order of the clues. */
    val players: List<UndercoverLivePlayer> = emptyList(),
    /** Of all rounds, oldest first. */
    val clues: List<UndercoverClue> = emptyList(),
    /** Who has voted in this round; for whom stays secret until [lastVote]. */
    val votedUserIds: Set<String> = emptySet(),
    val lastVote: UndercoverVote? = null,
    /** The newest guess of a Mr. White, without its text. */
    val lastGuess: UndercoverGuess? = null,
    /** Null for who only watches. */
    val secret: UndercoverSecret? = null,
    val end: UndercoverEnd? = null,
) : LiveMatch {

    /** False while there is only something to read, so a short time left is no reason to hurry. */
    val isSomebodyActing: Boolean get() = phase != UndercoverLivePhase.READ_WORD && phase != UndercoverLivePhase.VOTE_RESULT

    val alivePlayers: List<UndercoverLivePlayer> get() = players.filter { it.isAlive }

    fun player(userId: String): UndercoverLivePlayer? = players.find { it.userId == userId }

    fun cluesOf(userId: String): List<UndercoverClue> = clues.filter { it.userId == userId }
}

/** [step]: of the [UndercoverMatch] the move answers. */
sealed interface UndercoverMove : LiveMove {
    data class GiveClue(val step: Int, val text: String) : UndercoverMove

    /** Final. */
    data class Vote(val step: Int, val userId: String) : UndercoverMove

    /** Mr. White, voted out, tries the word of the civilians. */
    data class GuessWord(val step: Int, val text: String) : UndercoverMove
}
