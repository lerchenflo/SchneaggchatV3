package org.lerchenflo.schneaggchatv3mp.games.domain.undercover

import org.lerchenflo.schneaggchatv3mp.games.domain.GamePlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.engine.SharedDeviceGameRules
import kotlin.random.Random

sealed interface UndercoverMove {
    /** The player holding the phone confirmed who they are and gets to see their word. */
    data object ConfirmIdentity : UndercoverMove

    /** The word was read, the phone goes to the next player. */
    data object PassPhone : UndercoverMove

    /** Puts an open reveal back behind the pass-the-phone screen without advancing to the next player. */
    data object HideWord : UndercoverMove
    data object PickRandomStarter : UndercoverMove
    data object ConfirmStarter : UndercoverMove
    data object StartVoting : UndercoverMove
    data class SelectVote(val playerId: String) : UndercoverMove
    data object ConfirmVote : UndercoverMove
    data object ContinueAfterVote : UndercoverMove
    data class GuessWord(val guess: String, val civilianWord: String) : UndercoverMove
}

class UndercoverEngine(
    private val random: Random = Random.Default,
) : SharedDeviceGameRules<UndercoverGame, UndercoverMove> {

    fun pickWordPair(pairs: List<UndercoverWordPair>): UndercoverWordPair? = pairs.randomOrNull(random)

    /** A fresh round with randomly dealt roles; [setup] has to be playable. */
    fun deal(setup: UndercoverSetup): UndercoverGame {
        val civilianCount = setup.players.size - setup.mrWhiteCount - setup.undercoverCount
        val roles = buildList {
            repeat(setup.mrWhiteCount) { add(UndercoverRole.MR_WHITE) }
            repeat(setup.undercoverCount) { add(UndercoverRole.UNDERCOVER) }
            repeat(civilianCount) { add(UndercoverRole.CIVILIAN) }
        }.shuffled(random)

        return UndercoverGame(
            phase = UndercoverPhase.PASS_PHONE,
            players = setup.players.mapIndexed { index, name ->
                UndercoverPlayer(
                    id = "p$index",
                    name = name,
                    actualRole = roles[index],
                    isAlive = true,
                    userId = setup.playerUserIds[name],
                )
            },
        )
    }

    override fun apply(state: UndercoverGame, move: UndercoverMove): UndercoverGame = when (move) {
        UndercoverMove.ConfirmIdentity -> confirmIdentity(state)
        UndercoverMove.PassPhone -> passPhone(state)
        UndercoverMove.HideWord -> state.inPhase(UndercoverPhase.REVEAL) { copy(phase = UndercoverPhase.PASS_PHONE) }
        UndercoverMove.PickRandomStarter -> pickRandomStarter(state)
        UndercoverMove.ConfirmStarter -> confirmStarter(state)
        UndercoverMove.StartVoting -> state.inPhase(UndercoverPhase.DISCUSSION) {
            copy(phase = UndercoverPhase.VOTING, votingSelectedPlayerId = null, votingResult = null)
        }
        is UndercoverMove.SelectVote -> selectVote(state, move.playerId)
        UndercoverMove.ConfirmVote -> confirmVote(state)
        UndercoverMove.ContinueAfterVote -> continueAfterVote(state)
        is UndercoverMove.GuessWord -> guessWord(state, move)
    }

    override fun isOver(state: UndercoverGame): Boolean = state.phase == UndercoverPhase.GAME_OVER

    /** One win for each winner; the whole winning side wins, including teammates voted out earlier. */
    override fun results(state: UndercoverGame): List<Pair<GamePlayer, Long>> {
        val winners = when (state.winner) {
            null -> emptyList()
            UndercoverWinner.CIVILIANS -> state.players.filter { it.actualRole == UndercoverRole.CIVILIAN }
            UndercoverWinner.UNDERCOVERS -> state.players.filter { it.actualRole != UndercoverRole.CIVILIAN }
            UndercoverWinner.MR_WHITE -> state.players.filter { it.id == state.votingResult?.eliminatedPlayerId }
        }
        return winners.map { GamePlayer(name = it.name, userId = it.userId) to 1L }
    }

    private fun confirmIdentity(state: UndercoverGame): UndercoverGame = state.inPhase(UndercoverPhase.PASS_PHONE) {
        if (currentRevealPlayer == null) this else copy(phase = UndercoverPhase.REVEAL)
    }

    private fun passPhone(state: UndercoverGame): UndercoverGame = state.inPhase(UndercoverPhase.REVEAL) {
        if (currentRevealIndex + 1 >= players.size) {
            copy(phase = UndercoverPhase.CHOOSE_STARTER)
        } else {
            copy(phase = UndercoverPhase.PASS_PHONE, currentRevealIndex = currentRevealIndex + 1)
        }
    }

    private fun pickRandomStarter(state: UndercoverGame): UndercoverGame =
        state.inPhase(UndercoverPhase.CHOOSE_STARTER) {
            if (selectedStarterPlayerId != null) return@inPhase this
            val picked = starterCandidates.randomOrNull(random) ?: return@inPhase this
            copy(selectedStarterPlayerId = picked.id)
        }

    private fun confirmStarter(state: UndercoverGame): UndercoverGame =
        state.inPhase(UndercoverPhase.CHOOSE_STARTER) {
            if (starterCandidates.none { it.id == selectedStarterPlayerId }) this
            else copy(phase = UndercoverPhase.DISCUSSION)
        }

    private fun selectVote(state: UndercoverGame, playerId: String): UndercoverGame =
        state.inPhase(UndercoverPhase.VOTING) {
            if (votingResult != null || alivePlayers.none { it.id == playerId }) this
            else copy(votingSelectedPlayerId = playerId)
        }

    private fun confirmVote(state: UndercoverGame): UndercoverGame = state.inPhase(UndercoverPhase.VOTING) {
        if (votingResult != null) return@inPhase this
        val target = alivePlayers.firstOrNull { it.id == votingSelectedPlayerId } ?: return@inPhase this
        copy(
            players = players.map { if (it.id == target.id) it.copy(isAlive = false) else it },
            votingResult = UndercoverVotingResult(
                eliminatedPlayerId = target.id,
                eliminatedPlayerName = target.name,
                revealedRole = target.actualRole,
            ),
        )
    }

    private fun continueAfterVote(state: UndercoverGame): UndercoverGame = state.inPhase(UndercoverPhase.VOTING) {
        val result = votingResult ?: return@inPhase this
        if (result.revealedRole == UndercoverRole.MR_WHITE) {
            return@inPhase copy(phase = UndercoverPhase.MR_WHITE_GUESS, mrWhiteGuessWasCorrect = null)
        }
        val winner = winnerByElimination(players)
        if (winner != null) {
            copy(phase = UndercoverPhase.GAME_OVER, winner = winner)
        } else {
            copy(phase = UndercoverPhase.DISCUSSION, votingSelectedPlayerId = null, votingResult = null)
        }
    }

    private fun guessWord(state: UndercoverGame, move: UndercoverMove.GuessWord): UndercoverGame =
        state.inPhase(UndercoverPhase.MR_WHITE_GUESS) {
            val correct = lettersOf(move.guess) == lettersOf(move.civilianWord)
            val winner = if (correct) UndercoverWinner.MR_WHITE else winnerByElimination(players)
            copy(
                phase = if (winner == null) UndercoverPhase.DISCUSSION else UndercoverPhase.GAME_OVER,
                mrWhiteGuessWasCorrect = correct,
                winner = winner,
            )
        }

    /**
     * What counts of a guess: capitals, spaces, punctuation and "ss" for "ß" don't matter, like on the server.
     * Keywords: guess, word, compare, normalize, letters, capitals
     */
    private fun lettersOf(text: String): String = text.lowercase().replace("ß", "ss").filter { it.isLetterOrDigit() }

    /** The side that won by elimination, or null while the game is still open. */
    private fun winnerByElimination(players: List<UndercoverPlayer>): UndercoverWinner? {
        val (civilians, impostors) = players.filter { it.isAlive }
            .partition { it.actualRole == UndercoverRole.CIVILIAN }
        return when {
            impostors.isEmpty() -> UndercoverWinner.CIVILIANS
            civilians.size <= 1 -> UndercoverWinner.UNDERCOVERS
            else -> null
        }
    }

    /** [change] applied to the round, or the unchanged round when it is not in [phase]. */
    private inline fun UndercoverGame.inPhase(
        phase: UndercoverPhase,
        change: UndercoverGame.() -> UndercoverGame,
    ): UndercoverGame = if (this.phase == phase) change() else this
}
