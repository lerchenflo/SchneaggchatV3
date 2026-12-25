package org.lerchenflo.schneaggchatv3mp.games.presentation.live.rodeo

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoAttack
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoRider
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.SchneaggRodeoAction
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.SchneaggRodeoState

@Stable
data class RodeoLiveState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    /** Null until the match starts. */
    val match: RodeoMatch? = null,
    val users: Map<String, UserIdentity> = emptyMap(),
    /** The own run; null for who watches. */
    val run: SchneaggRodeoState? = null,
    /** Ravens on their way to the own rider. */
    val incoming: RodeoAttack? = null,
    /** How many meters ahead are in the picture. */
    val sightMeters: Int = 0,
) {
    val ownRider: RodeoRider? get() = match?.rider(ownUserId)

    val isRiding: Boolean get() = run != null && !run.isGameOver

    val canSendRavens: Boolean get() = isRiding && run?.isEnding == false && (match?.charges ?: 0) > 0

    /** Who is still in but out of the picture, the closest first; positive meters are ahead. */
    val ridersOutOfSight: List<Pair<RodeoRider, Int>>
        get() {
            val match = match ?: return emptyList()
            val own = ownRider ?: return emptyList()
            return match.riders.filter { it.userId != ownUserId && !it.isOut }
                .map { it to match.leadInMeters(it, own) }
                .filter { (_, lead) -> lead > sightMeters || lead < -METERS_BEHIND_IN_SIGHT }
                .sortedBy { (_, lead) -> if (lead < 0) -lead else lead }
        }

    private companion object {
        const val METERS_BEHIND_IN_SIGHT = 4
    }
}

sealed interface RodeoLiveAction {
    data class OnRide(val action: SchneaggRodeoAction) : RodeoLiveAction

    /** Null: whoever is best. */
    data class OnSendRavensClick(val targetId: String?) : RodeoLiveAction
    data object OnPlayAgainClick : RodeoLiveAction
    data object OnBackToLobbyClick : RodeoLiveAction
}
