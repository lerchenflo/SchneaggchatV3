package org.lerchenflo.schneaggchatv3mp.games.presentation.live.salt

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.Maze
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazePosition
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OTHERS_LATE_MILLIS
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OwnWalk
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltPlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltSabotage
import org.lerchenflo.schneaggchatv3mp.games.domain.live.placeOf
import org.lerchenflo.schneaggchatv3mp.games.domain.live.vents

const val SALT_TEXT_MAX_LENGTH = 120
private const val SALT_REACH = 1.5f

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
    /** Null for who only watches. */
    val ownWalk: OwnWalk<Double>? = null,
) {
    /** Null for who only watches. */
    val ownPlayer: SaltPlayer? get() = match?.players?.find { it.userId == ownUserId }

    val isOut: Boolean get() = ownPlayer?.id in match?.outIds.orEmpty()

    val isActiveImpostor: Boolean get() = ownPlayer != null && match?.isImpostor == true && !isOut

    val canAct: Boolean get() = ownPlayer != null && match?.phase == SaltPhase.PLAY && match.end == null && match.hiding == null

    val ownTile: Int? get() = ownWalk?.let { match?.map?.tileAt(it.place) } ?: ownPlayer?.let { match?.tileOf(it) }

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
                .mapNotNull { player -> match.tileOf(player)?.let { player to match.distance(tile, it) } }
                .filter { (_, distance) -> distance <= SALT_REACH }
                .minByOrNull { (_, distance) -> distance }
                ?.first
        }

    val canReport: Boolean
        get() = canAct && !isOut && ownTile?.let { match?.canReportFrom(it) } == true

    val canRingBell: Boolean
        get() = canAct && !isOut && (match?.bellsLeft ?: 0) > 0 && ownTile?.let { it in match?.map?.tilesWith(BELL).orEmpty() } == true

    val isOnVent: Boolean
        get() = canAct && !isOut && match?.ventAt != null && ownTile?.let { it in match.map?.vents().orEmpty() } == true

    /** Everybody else is shown a little later than they are. */
    fun positionOf(player: SaltPlayer, now: Long): MazePosition? =
        if (player.id == ownPlayer?.id) ownPosition(now) ?: match?.positionOf(player, now) else match?.positionOf(player, now - OTHERS_LATE_MILLIS)

    private fun ownPosition(now: Long): MazePosition? {
        match?.hiding?.let { hiding -> return match.map?.placeOf(hiding.tile) }
        val walk = ownWalk ?: return null
        val walking = match?.ownWalking(now) ?: return walk.place
        return walk.at(now, walking)
    }

    fun userOf(id: Int?): UserIdentity? = match?.players?.find { it.id == id }?.let { users[it.userId] }

    companion object {
        const val BELL = 'B'
        val STATIONS = 1..8
    }
}

/** 1 to 8, null where there is nothing to do. */
fun Maze.stationAt(tile: Int): Int? = rows.getOrNull(tile / columns)?.getOrNull(tile % columns)?.digitToIntOrNull()?.takeIf { it in SaltState.STATIONS }

sealed interface SaltAction {
    /** Null to stop. */
    data class OnWalk(val angle: Double?) : SaltAction
    data object OnTaskClick : SaltAction
    data object OnTaskDone : SaltAction
    data object OnTaskClose : SaltAction
    data class OnSaltClick(val id: Int) : SaltAction
    data object OnReportClick : SaltAction
    data object OnBellClick : SaltAction
    data class OnSabotageClick(val kind: SaltSabotage) : SaltAction
    data object OnVentClick : SaltAction
    data class OnVentChosen(val tile: Int) : SaltAction
    data class OnTextChange(val text: String) : SaltAction
    data object OnSayClick : SaltAction
    /** Null: for nobody. */
    data class OnVoteClick(val id: Int?) : SaltAction
    data object OnPlayAgainClick : SaltAction
    data object OnBackToLobbyClick : SaltAction
}
