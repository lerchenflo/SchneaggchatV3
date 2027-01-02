package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityName
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveChatMessage
import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveConnectionState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameInfo
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveInvite
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobbyListItem
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveMember
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveOnline
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveParty
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveRole
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveSettingSpec
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveVisibility
import org.lerchenflo.schneaggchatv3mp.games.domain.live.hidesChatOfOut
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.RegionLevel
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion

/** What lies over the lobby list or the lobby. */
enum class LiveSheet { HOST_GAME, CHANGE_GAME, PROPOSE_GAME, INVITE, SETTINGS, REGION, CHAT, RULES }

@Stable
data class LiveGamesState(
    val ownUserId: String = "",
    val connection: LiveConnectionState = LiveConnectionState.CLOSED,
    /** Only games this app version can play. */
    val games: List<LiveGameInfo> = emptyList(),
    val online: LiveOnline = LiveOnline(),
    val lobbies: List<LiveLobbyListItem> = emptyList(),
    val invites: List<LiveInvite> = emptyList(),
    val lobby: LiveLobby? = null,
    val chat: List<LiveChatMessage> = emptyList(),
    val typedChat: String = "",
    /** Number of the newest message in [chat] the user has seen. */
    val lastReadChatNumber: Int = 0,
    /** Out of the running match, in a game where that matters for the chat. */
    val isOwnOut: Boolean = false,
    /** The server knows votes about removing somebody. */
    val hasKickVotes: Boolean = false,
    /** The server keeps what those who are out write from the players still in the match. */
    val separatesOutChat: Boolean = false,
    /** Name and picture of everyone shown, by user id. */
    val users: Map<String, UserIdentity> = emptyMap(),
    /** All Schneaggguess regions, for the names of the region setting. */
    val regions: List<SchneaggguessRegion> = emptyList(),
    val regionSearchQuery: String = "",
    /** All friends by name, wherever they are. */
    val friendIds: List<String> = emptyList(),
    /** Own words that go with the invites. */
    val inviteMessage: String = "",
    val friendSearchQuery: String = "",
    val openSheet: LiveSheet? = null,
    /** Asks before leaving a running match. */
    val isLeaveDialogShown: Boolean = false,
    /** Asks before leaving the lobby or match for the one of a tapped invite. */
    val isSwitchDialogShown: Boolean = false,
    /** The party is over and the result of its last game was looked at. */
    val isPartyWinnerShown: Boolean = false,
    /** Asks the host before the party ends for everybody. */
    val isEndPartyDialogShown: Boolean = false,
) {
    /** The party whose winner is on the screen, at once when there is no result of a last game to look at. */
    val partyWithWinnerShown: LiveParty? get() = lobby?.party?.takeIf { it.isOver && lobby.shownResultGameId != null && (isPartyWinnerShown || !lobby.hasResult) }

    val unreadChatCount: Int
        get() = if (openSheet == LiveSheet.CHAT) 0 else chat.count { it.number > lastReadChatNumber && it.userId != ownUserId }

    /** What the user writes now only reaches others who are out or watch. */
    val isWritingToOutOnly: Boolean
        get() = separatesOutChat && lobby?.hidesChatOfOut == true && (isOwnOut || ownMember?.role == LiveRole.SPECTATOR)

    /** The user should vote now. */
    val hasOpenKickVote: Boolean get() = !lobby?.openKickVotesFor(ownUserId).isNullOrEmpty()

    fun canVoteOut(userId: String): Boolean = hasKickVotes && lobby?.canVoteOut(voterId = ownUserId, targetId = userId) == true

    /** A bot of the running match can be taken over, or the next match still has a seat. The result of a match has its own button. */
    val canJoinMatch: Boolean get() = lobby != null && lobby.shownResultGameId == null && ownUserId in lobby.canJoinUserIds

    val isWaitingToJoin: Boolean get() = lobby != null && ownUserId in lobby.waitsToJoinUserIds

    val isHost: Boolean get() = lobby != null && lobby.hostId == ownUserId

    val ownMember: LiveMember? get() = lobby?.member(ownUserId)

    /** The game of the lobby as the server describes it. */
    val lobbyGame: LiveGameInfo? get() = lobby?.let { current -> games.find { it.wireId == (current.chosenGameId?.name ?: current.gameWireId) } }

    /** An older app doesn't know every game: its user can wait along in the lobby, but not play. */
    val knowsLobbyGame: Boolean get() = lobby?.gameId != null

    val seatCount: Int get() = lobby?.maxPlayers ?: lobbyGame?.maxPlayers ?: 0

    /** How many more people have to join before the match can start. */
    val missingPlayers: Int
        get() = ((lobby?.minPlayers ?: lobbyGame?.minPlayers ?: 1) - (lobby?.players?.size ?: 0)).coerceAtLeast(0)

    val freeSeats: Int get() = (seatCount - (lobby?.players?.size ?: 0)).coerceAtLeast(0)

    val hasFreeSeat: Boolean get() = lobby != null && freeSeats > 0

    /** Every player but the host said ready; the host's Start counts as their own ready. A host who only watches can start too. */
    val canStart: Boolean
        get() {
            val current = lobby ?: return false
            val others = current.players.filter { it.userId != ownUserId }
            return isHost &&
                knowsLobbyGame &&
                missingPlayers == 0 &&
                others.all { it.ready && it.connected }
        }

    /** Friends who are neither in the lobby nor invited. */
    val invitableFriendIds: List<String>
        get() {
            val current = lobby ?: return emptyList()
            val taken = current.members.map { it.userId } + current.invites.map { it.userId }
            return friendIds - taken.toSet()
        }

    /** Those the search finds; true: they are in the live games area, so they see an invite at once. */
    val foundFriendIds: Map<Boolean, List<String>>
        get() {
            val query = friendSearchQuery.trim()
            return invitableFriendIds
                .filter { query.isEmpty() || (users[it]?.name as? UserIdentityName.Known)?.name.orEmpty().contains(query, ignoreCase = true) }
                .groupBy { it in online.friendIds }
        }

    /** The regions the server offers for the match, for the region list. */
    val offeredRegions: Map<RegionLevel, List<SchneaggguessRegion>>
        get() {
            val offeredIds = lobbyGame?.settings?.find { it.key == REGION_SETTING }?.options.orEmpty().toSet()
            return regions.filter { it.id in offeredIds }.groupBy { it.level }.toList().sortedBy { it.first }.toMap()
        }
}

sealed interface LiveGamesAction {
    data object OnBackClick : LiveGamesAction
    data object OnRetryClick : LiveGamesAction
    data class OnSheetOpen(val sheet: LiveSheet) : LiveGamesAction
    data object OnSheetDismiss : LiveGamesAction

    /** An online game picked outside this area, in the games search: opens a lobby for it. */
    data class OnHostGame(val gameId: LiveGameId) : LiveGamesAction

    /** A game picked in the open sheet: host it, switch to it or propose it. */
    data class OnGamePick(val gameWireId: String) : LiveGamesAction
    data class OnLobbyClick(val lobby: LiveLobbyListItem) : LiveGamesAction
    data class OnInviteAnswer(val lobbyId: String, val accept: Boolean) : LiveGamesAction

    data class OnVisibilityChange(val visibility: LiveVisibility) : LiveGamesAction
    data class OnSettingChange(val spec: LiveSettingSpec, val value: String) : LiveGamesAction
    data class OnRegionPick(val regionId: String) : LiveGamesAction
    data class OnRegionSearchChange(val query: String) : LiveGamesAction
    data class OnProposalAccept(val gameWireId: String) : LiveGamesAction
    data object OnProposalWithdraw : LiveGamesAction
    data class OnChatTextChange(val text: String) : LiveGamesAction
    data object OnChatSend : LiveGamesAction
    data class OnInviteMessageChange(val message: String) : LiveGamesAction
    data class OnFriendSearchChange(val query: String) : LiveGamesAction
    data class OnFriendInvite(val userId: String) : LiveGamesAction
    data class OnKickClick(val userId: String) : LiveGamesAction

    /** [isFor] false takes the own vote back. */
    data class OnKickVote(val userId: String, val isFor: Boolean) : LiveGamesAction
    data class OnTeamPick(val team: Int?) : LiveGamesAction
    data class OnRoleChange(val role: LiveRole) : LiveGamesAction
    data class OnReadyChange(val isReady: Boolean) : LiveGamesAction
    data object OnStartClick : LiveGamesAction
    data object OnCancelStartClick : LiveGamesAction

    /** [isJoining] false takes back a join that waits for the next round. */
    data class OnJoinMatch(val isJoining: Boolean) : LiveGamesAction
    data object OnLeaveConfirm : LiveGamesAction
    data object OnLeaveDismiss : LiveGamesAction
    data object OnPartyWinnerClick : LiveGamesAction
    data object OnEndPartyConfirm : LiveGamesAction
    data object OnEndPartyDismiss : LiveGamesAction
    data object OnSwitchConfirm : LiveGamesAction
    data object OnSwitchDismiss : LiveGamesAction
}
