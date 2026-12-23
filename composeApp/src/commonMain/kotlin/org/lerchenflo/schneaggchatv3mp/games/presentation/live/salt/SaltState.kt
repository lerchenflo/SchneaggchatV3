package org.lerchenflo.schneaggchatv3mp.games.presentation.live.salt

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.Maze
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeDirection
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltPlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltSabotage

const val SALT_TEXT_MAX_LENGTH = 120
private const val SALT_REACH = 1.5f
private const val REPORT_REACH = 2f

@Stable
data class SaltState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    /** Null until the match is announced. */
    val match: SaltMatch? = null,
    val users: Map<String, UserIdentity> = emptyMap(),
    /** The task on the screen; its station. */
    val openTask: Int? = null,
    val typed: String = "",
    /** In the running meeting. */
    val hasVoted: Boolean = false,
) {
    /** Null for who only watches. */
    val ownPlayer: SaltPlayer? get() = match?.players?.find { it.userId == ownUserId }

    val isOut: Boolean get() = ownPlayer?.id in match?.outIds.orEmpty()

    val canAct: Boolean get() = ownPlayer != null && match?.phase == SaltPhase.PLAY && match.end == null

    private val ownTile: Int? get() = ownPlayer?.let { match?.tileOf(it) }

    /** The station the own player stands on, when there is still something to do. */
    val taskHere: Int?
        get() = ownTile?.takeIf { canAct && openTask == null }?.let { tile -> match?.map?.stationAt(tile) }?.takeIf { station -> match?.tasks.orEmpty().any { it.station == station && !it.isDone } }

    /** The nearest one the impostor could salt now. */
    val saltTarget: SaltPlayer?
        get() {
            val tile = ownTile
            if (match == null || tile == null || !canAct || !match.isImpostor || isOut) return null
            return match.players
                .filter { it.id != ownPlayer?.id && it.id !in match.outIds && it.id !in match.hiddenIds && it.id !in match.partnerIds }
                .filter { match.distance(tile, match.tileOf(it)) <= SALT_REACH }
                .minByOrNull { match.distance(tile, match.tileOf(it)) }
        }

    val canReport: Boolean
        get() = canAct && !isOut && match?.puddles.orEmpty().values.any { puddle -> ownTile?.let { match?.distance(it, puddle) ?: Float.MAX_VALUE }?.let { it <= REPORT_REACH } == true }

    val canRingBell: Boolean
        get() = canAct && !isOut && (match?.bellsLeft ?: 0) > 0 && ownTile?.let { it in match?.map?.tilesWith(BELL).orEmpty() } == true

    fun userOf(id: Int?): UserIdentity? = match?.players?.find { it.id == id }?.let { users[it.userId] }

    companion object {
        const val BELL = 'B'
        val STATIONS = 1..8
    }
}

/** 1 to 8, null where there is nothing to do. */
fun Maze.stationAt(tile: Int): Int? = rows.getOrNull(tile / columns)?.getOrNull(tile % columns)?.digitToIntOrNull()?.takeIf { it in SaltState.STATIONS }

sealed interface SaltAction {
    data class OnWalk(val direction: MazeDirection?) : SaltAction
    data object OnTaskClick : SaltAction
    data object OnTaskDone : SaltAction
    data object OnTaskClose : SaltAction
    data class OnSaltClick(val id: Int) : SaltAction
    data object OnReportClick : SaltAction
    data object OnBellClick : SaltAction
    data class OnSabotageClick(val kind: SaltSabotage) : SaltAction
    data class OnTextChange(val text: String) : SaltAction
    data object OnSayClick : SaltAction
    /** Null: for nobody. */
    data class OnVoteClick(val id: Int?) : SaltAction
    data object OnPlayAgainClick : SaltAction
    data object OnBackToLobbyClick : SaltAction
}
