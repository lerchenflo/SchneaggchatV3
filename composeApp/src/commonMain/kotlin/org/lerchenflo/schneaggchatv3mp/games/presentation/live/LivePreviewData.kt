package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityName
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveConnectionState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameInfo
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameProposal
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveInvite
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobbyListItem
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobbyPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveMember
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveOnline
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveParty
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveRole
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveSettingKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveSettingSpec
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveVisibility

// Sample data for the previews of the live games screens only

internal fun previewUser(id: String, name: String) = UserIdentity(userId = id, name = UserIdentityName.Known(name))

internal val previewUsers = listOf("Anna", "Ben", "Clara", "David", "Emma").associate { it.lowercase() to previewUser(it.lowercase(), it) }

internal val previewGames = listOf(
    LiveGameInfo(LiveGameId.PARTY_LIVE.name, minPlayers = 2, maxPlayers = 8, supportsTeams = false, settings = emptyList()),
    LiveGameInfo(
        wireId = LiveGameId.SCHNEAGGGUESS_LIVE.name,
        minPlayers = 1,
        maxPlayers = 50,
        supportsTeams = false,
        settings = listOf(
            LiveSettingSpec("mode", LiveSettingKind.CHOICE, listOf("POINTS", "DUEL")),
            LiveSettingSpec(REGION_SETTING, LiveSettingKind.CHOICE, listOf("Vorarlberg")),
            LiveSettingSpec("roundSeconds", LiveSettingKind.CHOICE, listOf("30", "60", "90", "120")),
            LiveSettingSpec("rush", LiveSettingKind.BOOL, emptyList()),
        ),
    ),
    LiveGameInfo(LiveGameId.SCHNEAGG_IO.name, minPlayers = 1, maxPlayers = 8, supportsTeams = true, settings = emptyList()),
)

internal fun previewParty(winnerIds: Set<String>? = null) = LiveParty(
    number = 3,
    total = 5,
    games = listOf(LiveGameId.SWIPE_LIVE, LiveGameId.BOOM_GRID_LIVE, LiveGameId.CHESS_LIVE),
    winnersOfGames = listOf(setOf("ben"), setOf("anna", "ben"), emptySet()),
    wins = mapOf("anna" to 1, "ben" to 2, "clara" to 0),
    nextAt = 14_000L.takeIf { winnerIds == null },
    winnerIds = winnerIds,
)

internal fun previewListState() = LiveGamesState(
    ownUserId = "anna",
    connection = LiveConnectionState.CONNECTED,
    games = previewGames,
    online = LiveOnline(friendIds = setOf("ben", "clara"), total = 12),
    lobbies = listOf(
        LiveLobbyListItem(
            "1", LiveGameId.SCHNEAGGGUESS_LIVE.name, "ben", LiveVisibility.PUBLIC, LiveLobbyPhase.LOBBY,
            players = 3, maxPlayers = 50, spectators = 0, joinAs = LiveRole.PLAYER, invited = false,
        ),
        LiveLobbyListItem(
            "2", LiveGameId.SCHNEAGG_IO.name, "david", LiveVisibility.PUBLIC, LiveLobbyPhase.RUNNING,
            players = 8, maxPlayers = 8, spectators = 1, joinAs = LiveRole.SPECTATOR, invited = false,
        ),
    ),
    invites = listOf(LiveInvite("3", LiveGameId.SCHNEAGG_IO.name, "clara", expiresAt = 0L)),
    users = previewUsers,
)

internal fun previewLobbyState() = LiveGamesState(
    ownUserId = "anna",
    connection = LiveConnectionState.CONNECTED,
    games = previewGames,
    online = LiveOnline(friendIds = setOf("david"), total = 12),
    friendIds = listOf("ben", "david", "emma"),
    lobby = LiveLobby(
        lobbyId = "1",
        version = 1,
        gameWireId = LiveGameId.SCHNEAGGGUESS_LIVE.name,
        visibility = LiveVisibility.PUBLIC,
        hostId = "anna",
        phase = LiveLobbyPhase.LOBBY,
        startsAt = null,
        settings = mapOf("mode" to "POINTS", REGION_SETTING to "Vorarlberg", "roundSeconds" to "60", "rush" to "false"),
        members = listOf(
            LiveMember("anna", LiveRole.PLAYER, ready = false, team = null, connected = true, joinedAt = 1),
            LiveMember("ben", LiveRole.PLAYER, ready = true, team = null, connected = true, joinedAt = 2),
            LiveMember("clara", LiveRole.PLAYER, ready = false, team = null, connected = false, joinedAt = 3),
        ),
        botCount = 0,
        invites = emptyList(),
        proposals = listOf(LiveGameProposal("ben", LiveGameId.SCHNEAGG_IO.name)),
    ),
    users = previewUsers,
)
