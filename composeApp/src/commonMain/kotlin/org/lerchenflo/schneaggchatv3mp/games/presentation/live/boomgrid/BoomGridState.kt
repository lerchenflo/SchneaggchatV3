package org.lerchenflo.schneaggchatv3mp.games.presentation.live.boomgrid

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomChoice
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomGridMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomPlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby

/** What the next tap on the grid chooses. */
enum class BoomTapMode { MOVE, BOMB }

@Stable
data class BoomGridState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    /** Null until the first turn is announced. */
    val match: BoomGridMatch? = null,
    val users: Map<String, UserIdentity> = emptyMap(),
    /** The last choice sent; it counts for its turn only. */
    val sentChoice: BoomChoice? = null,
    val pickedMode: BoomTapMode = BoomTapMode.MOVE,
) {
    /** Null for who only watches. */
    val ownPlayer: BoomPlayer? get() = match?.players?.find { it.userId == ownUserId }

    val choice: BoomChoice? get() = sentChoice?.takeIf { match?.round?.isTurn(it.round, it.turn) == true } ?: match?.ownChoice

    val canChoose: Boolean get() = ownPlayer != null && match?.reveal == null && match?.end == null

    /** A ghost has only a bomb. */
    val tapMode: BoomTapMode get() = if (ownPlayer?.isAlive == true) pickedMode else BoomTapMode.BOMB

    /** Where the own player can go now; empty while the tap is for the bomb. */
    val reachableTiles: Set<Int>
        get() {
            val player = ownPlayer?.takeIf { canChoose && tapMode == BoomTapMode.MOVE } ?: return emptySet()
            return match?.round?.neighboursOf(player.tile).orEmpty() + player.tile
        }

    /** The choice with [tile] in it, null when a tap there means nothing. */
    fun choiceWith(tile: Int): BoomChoice? {
        val round = match?.round?.takeIf { canChoose && it.hasTile(tile) } ?: return null
        val current = choice ?: BoomChoice(round.number, round.turn)
        return when (tapMode) {
            BoomTapMode.MOVE -> if (tile in reachableTiles) current.copy(move = tile.takeIf { it != ownPlayer?.tile }) else null
            BoomTapMode.BOMB -> current.copy(bomb = tile)
        }
    }
}

sealed interface BoomGridAction {
    data class OnTileClick(val tile: Int) : BoomGridAction
    data class OnModeClick(val mode: BoomTapMode) : BoomGridAction
    data object OnPlayAgainClick : BoomGridAction
    data object OnBackToLobbyClick : BoomGridAction
}
