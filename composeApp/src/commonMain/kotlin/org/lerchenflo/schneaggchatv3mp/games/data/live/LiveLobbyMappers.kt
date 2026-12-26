package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.json.JsonPrimitive
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameInfo
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameProposal
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveInvite
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveKickVote
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobbyInvite
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobbyListItem
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobbyPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLook
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveMember
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveParty
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveRole
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveSettingKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveSettingSpec
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveVisibility

fun GameInfoDto.toGameInfo() = LiveGameInfo(
    wireId = gameId,
    minPlayers = minPlayers,
    maxPlayers = maxPlayers,
    supportsTeams = supportsTeams,
    settings = settings.mapNotNull { it.toSpecOrNull() },
)

/** Null for a kind of setting this app version can't draw; the server keeps its default then. */
private fun SettingSpecDto.toSpecOrNull(): LiveSettingSpec? {
    val knownKind = LiveSettingKind.entries.find { it.name == kind } ?: return null
    return LiveSettingSpec(key = key, kind = knownKind, options = options.orEmpty())
}

fun LobbyListItemDto.toListItem() = LiveLobbyListItem(
    lobbyId = lobbyId,
    gameWireId = gameId,
    hostId = hostId,
    visibility = visibilityOf(visibility),
    phase = phaseOf(phase),
    players = players,
    maxPlayers = maxPlayers,
    spectators = spectators,
    joinAs = LiveRole.entries.find { it.name == joinAs },
    invited = invited,
)

fun LiveServerFrame.Lobby.toLobby() = LiveLobby(
    lobbyId = lobbyId,
    version = version,
    gameWireId = gameId,
    visibility = visibilityOf(visibility),
    hostId = hostId,
    phase = phaseOf(phase),
    startsAt = startsAt,
    settings = settings.mapValues { (_, value) -> value.content },
    members = members.map { it.toMember() },
    botCount = botCount,
    maxPlayers = maxPlayers,
    minPlayers = minPlayers,
    invites = invites.map { LiveLobbyInvite(it.userId, it.invitedBy, it.declined) },
    proposals = suggestions.map { LiveGameProposal(it.userId, it.gameId) },
    rematchUserIds = rematch.toSet(),
    canJoinUserIds = canJoin.toSet(),
    waitsToJoinUserIds = waitsToJoin.toSet(),
    kickVotes = kickVotes.map { LiveKickVote(it.userId, it.voters.toSet(), it.needed, it.expiresAt) },
    party = party?.toParty(),
    hasResult = results != null,
)

private fun PartyDto.toParty() = LiveParty(
    number = number,
    total = total,
    games = games.map { LiveGameId.ofWireId(it) },
    winnersOfGames = winners.map { it.toSet() },
    wins = wins,
    nextAt = nextAt,
    winnerIds = winnerIds?.toSet(),
)

private fun MemberDto.toMember() = LiveMember(
    userId = userId,
    role = LiveRole.entries.find { it.name == role } ?: LiveRole.SPECTATOR,
    ready = ready,
    team = team,
    connected = connected,
    joinedAt = joinedAt,
    look = look?.let { LiveLook(it.model, it.paint) },
)

fun LiveServerFrame.Invite.toInvite() = LiveInvite(lobbyId, gameId, fromUserId, expiresAt, message)

/** The server wants a real boolean for a BOOL setting, the app keeps every value as text. */
fun LiveSettingSpec.toWireValue(value: String): JsonPrimitive = when (kind) {
    LiveSettingKind.BOOL -> JsonPrimitive(value.toBoolean())
    LiveSettingKind.CHOICE -> JsonPrimitive(value)
}

private fun visibilityOf(wireName: String) = LiveVisibility.entries.find { it.name == wireName } ?: LiveVisibility.PRIVATE

private fun phaseOf(wireName: String) = LiveLobbyPhase.entries.find { it.name == wireName } ?: LiveLobbyPhase.LOBBY
