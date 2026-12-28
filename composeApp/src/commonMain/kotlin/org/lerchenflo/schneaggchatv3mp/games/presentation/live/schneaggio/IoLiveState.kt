package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoExtra
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoFeedType
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoHeldExtra
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoPose
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoSlot
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby

private const val RESPAWN_SETTING = "respawn"
private const val RESPAWN_FREE = "FREE"

/** One line of the score list: a team, or a single snail when everyone plays for themselves. */
data class IoStanding(val team: Int, val slots: List<IoSlot>, val points: Int, val isOwn: Boolean)

@Stable
data class IoLiveState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    /** Null until the server has built the map. */
    val match: IoMatch? = null,
    val users: Map<String, UserIdentity> = emptyMap(),
    /** Whom a player without a snail looks at; null: the leader. */
    val chosenWatchedSlot: Int? = null,
) {
    val ownSlot: IoSlot? get() = match?.slotOf(ownUserId)

    /** The own snail and they can't cut each other. */
    val teamMates: List<IoSlot>
        get() = ownSlot?.let { own -> match?.round?.slots.orEmpty().filter { it.team == own.team && it.slot != own.slot } }.orEmpty()

    val isOwnSnailAlive: Boolean get() = ownSlot?.let { match?.snail(it.slot) } != null

    /** What the own snail carries. */
    val ownExtra: IoHeldExtra? get() = ownSlot?.let { own -> match?.held?.find { it.slot == own.slot } }

    val hasLantern: Boolean get() = ownSlot?.let { own -> match?.effects?.any { it.slot == own.slot && it.extra == IoExtra.LANTERN } } == true

    val comesBackAfterCrash: Boolean get() = lobby?.settings?.get(RESPAWN_SETTING) == RESPAWN_FREE

    /** The board is only for watching: not in the match, or out of it for good. */
    val isWatching: Boolean
        get() = !match?.snails.isNullOrEmpty() && !isOwnSnailAlive && (ownSlot == null || !comesBackAfterCrash)

    /** Of the match, a moment earlier already known from its last round. */
    val result: IoResult? get() = match?.end ?: match?.roundResult

    /** A round is over, but not the match. */
    val isRoundBreak: Boolean get() = match?.end == null && match?.roundResult?.nextAt != null

    /** Best first. */
    val standings: List<IoStanding>
        get() = match?.round?.slots.orEmpty().groupBy { it.team }.map { (team, slots) ->
            IoStanding(
                team = team,
                slots = slots,
                points = slots.sumOf { match?.scores?.get(it.slot)?.points ?: 0 },
                isOwn = team == ownSlot?.team,
            )
        }.sortedByDescending { it.points }

    /** Without an own snail: the chosen one while it lives, else the one with the most points. */
    val watchedSlot: Int?
        get() {
            val living = match?.snails.orEmpty().map { it.slot }
            return chosenWatchedSlot?.takeIf { it in living } ?: living.maxByOrNull { match?.scores?.get(it)?.points ?: 0 }
        }

    /** Whoever cut the own trail or closed a loop around the own snail is the first one to watch. */
    fun withMatch(newMatch: IoMatch?): IoLiveState {
        val updated = copy(match = newMatch)
        if (!isOwnSnailAlive || updated.isOwnSnailAlive) return updated
        val crash = newMatch?.feed?.lastOrNull { it.type in KILLS && it.slot == updated.ownSlot?.slot }
        return updated.copy(chosenWatchedSlot = crash?.by)
    }
}

private val KILLS = setOf(IoFeedType.TRAIL_CUT, IoFeedType.ENCLOSED)

sealed interface IoLiveAction {
    /** [angle] in radians, 0 = right, pi/2 = down. */
    data class OnSteer(val angle: Double) : IoLiveAction

    /** With every frame: where the own snail of [slot] is on the screen. */
    data class OnDrive(val slot: Int, val pose: IoPose) : IoLiveAction
    data object OnUseExtraClick : IoLiveAction
    data object OnWatchNextClick : IoLiveAction
    data object OnPlayAgainClick : IoLiveAction
    data object OnBackToLobbyClick : IoLiveAction
}
