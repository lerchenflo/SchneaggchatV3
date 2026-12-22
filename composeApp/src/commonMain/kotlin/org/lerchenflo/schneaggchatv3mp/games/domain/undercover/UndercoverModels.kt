package org.lerchenflo.schneaggchatv3mp.games.domain.undercover

import kotlinx.serialization.Serializable

/** The role a player really has; only that player ever gets to see it. */
@Serializable
enum class UndercoverRole {
    CIVILIAN,
    UNDERCOVER,
    MR_WHITE
}

/** Where a round currently stands. */
@Serializable
enum class UndercoverPhase {
    SETUP,
    PASS_PHONE,
    REVEAL,
    CHOOSE_STARTER,
    DISCUSSION,
    VOTING,
    MR_WHITE_GUESS,
    GAME_OVER
}

/** Who won the round. */
enum class UndercoverWinner {
    CIVILIANS,

    /** The undercovers together with every Mr. White. */
    UNDERCOVERS,

    /** The voted out Mr. White who guessed the civilians' word, alone. */
    MR_WHITE
}

@Serializable
data class UndercoverPlayer(
    val id: String,
    val name: String,
    val actualRole: UndercoverRole,
    val isAlive: Boolean,
    // Set for platform users; wins are uploaded to this account, never to the device owner's
    val userId: String? = null,
)

@Serializable
data class UndercoverVotingResult(
    val eliminatedPlayerId: String,
    val eliminatedPlayerName: String,
    val revealedRole: UndercoverRole,
)

/** Who plays and how many special roles are dealt. */
data class UndercoverSetup(
    val players: List<String> = emptyList(),
    /** Player name -> platform user id, for players picked from friends / yourself. */
    val playerUserIds: Map<String, String> = emptyMap(),
    val mrWhiteCount: Int = 1,
    val undercoverCount: Int = 1,
) {
    /** At least three players, and the special roles must never take up every seat. */
    val isPlayable: Boolean
        get() = players.size >= 3 &&
            mrWhiteCount + undercoverCount < players.size &&
            mrWhiteCount >= 0 &&
            undercoverCount >= 0

    fun without(name: String): UndercoverSetup =
        copy(players = players - name, playerUserIds = playerUserIds - name).withValidRoleCounts()

    fun withRoleCounts(mrWhiteDelta: Int = 0, undercoverDelta: Int = 0): UndercoverSetup =
        copy(
            mrWhiteCount = mrWhiteCount + mrWhiteDelta,
            undercoverCount = undercoverCount + undercoverDelta,
        ).withValidRoleCounts()

    /** Keeps the special roles inside what the current number of players allows. */
    fun withValidRoleCounts(): UndercoverSetup {
        val maxSpecial = if (players.isEmpty()) Int.MAX_VALUE else players.size - 1
        val mrWhite = mrWhiteCount.coerceIn(0, maxSpecial)
        return copy(mrWhiteCount = mrWhite, undercoverCount = undercoverCount.coerceIn(0, maxSpecial - mrWhite))
    }
}

/**
 * One round from dealing the roles to the win. The secret words are not part of it, so nothing
 * that shows this state can leak them.
 */
data class UndercoverGame(
    val phase: UndercoverPhase = UndercoverPhase.SETUP,
    val players: List<UndercoverPlayer> = emptyList(),
    val currentRevealIndex: Int = 0,
    val selectedStarterPlayerId: String? = null,
    val votingSelectedPlayerId: String? = null,
    val votingResult: UndercoverVotingResult? = null,
    val mrWhiteGuessWasCorrect: Boolean? = null,
    val winner: UndercoverWinner? = null,
) {
    val currentRevealPlayer: UndercoverPlayer? get() = players.getOrNull(currentRevealIndex)

    val alivePlayers: List<UndercoverPlayer> get() = players.filter { it.isAlive }

    /** Mr. White never starts the round, they would have nothing to describe. */
    val starterCandidates: List<UndercoverPlayer>
        get() = alivePlayers.filter { it.actualRole != UndercoverRole.MR_WHITE }

    val selectedStarterName: String? get() = players.firstOrNull { it.id == selectedStarterPlayerId }?.name

    /** Sniffing (re-checking one's own word) is possible once everyone got their word, until the game is decided. */
    val canSniff: Boolean
        get() = when (phase) {
            UndercoverPhase.CHOOSE_STARTER, UndercoverPhase.DISCUSSION -> true
            UndercoverPhase.VOTING -> votingResult == null
            else -> false
        }
}
