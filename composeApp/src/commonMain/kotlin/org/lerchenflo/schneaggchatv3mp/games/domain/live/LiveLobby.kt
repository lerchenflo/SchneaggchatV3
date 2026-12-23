package org.lerchenflo.schneaggchatv3mp.games.domain.live

enum class LiveSettingKind { CHOICE, BOOL }

/** One setting of a game as the server describes it; the lobby draws whatever the server offers. */
data class LiveSettingSpec(
    val key: String,
    val kind: LiveSettingKind,
    /** Empty for [LiveSettingKind.BOOL]. */
    val options: List<String>,
) {
    /** Too many numbers to show them side by side: they are stepped through. */
    val isNumberRange: Boolean get() = options.size > MAX_NUMBERS_SIDE_BY_SIDE && options.all { it.toIntOrNull() != null }

    private companion object {
        const val MAX_NUMBERS_SIDE_BY_SIDE = 12
    }
}

/** A game the server can host. [wireId] stays a text: the server may know games this app doesn't. */
data class LiveGameInfo(
    val wireId: String,
    val minPlayers: Int,
    val maxPlayers: Int,
    val supportsTeams: Boolean,
    val settings: List<LiveSettingSpec>,
) {
    val gameId: LiveGameId? get() = LiveGameId.ofWireId(wireId)
}

enum class LiveVisibility { PUBLIC, FRIENDS, PRIVATE }

enum class LiveLobbyPhase { LOBBY, STARTING, RUNNING, ENDED }

enum class LiveRole { PLAYER, SPECTATOR }

/** A lobby in the list. [joinAs] null: it can't be joined. */
data class LiveLobbyListItem(
    val lobbyId: String,
    val gameWireId: String,
    val hostId: String,
    val visibility: LiveVisibility,
    val phase: LiveLobbyPhase,
    val players: Int,
    val maxPlayers: Int,
    val spectators: Int,
    val joinAs: LiveRole?,
    val invited: Boolean,
)

data class LiveMember(
    val userId: String,
    val role: LiveRole,
    val ready: Boolean,
    val team: Int?,
    val connected: Boolean,
    val joinedAt: Long,
)

/** Someone invited into the lobby who has not joined yet. */
data class LiveLobbyInvite(val userId: String, val invitedBy: String, val declined: Boolean)

/** Something said in the lobby's chat. */
data class LiveChatMessage(val userId: String, val text: String)

data class LiveGameProposal(val userId: String, val gameWireId: String)

/** The lobby the user is in, always complete. Setting values are texts, a BOOL is "true" or "false". */
data class LiveLobby(
    val lobbyId: String,
    val version: Long,
    val gameWireId: String,
    val visibility: LiveVisibility,
    val hostId: String,
    val phase: LiveLobbyPhase,
    /** Server time the match starts at, while [phase] is STARTING. */
    val startsAt: Long?,
    val settings: Map<String, String>,
    val members: List<LiveMember>,
    val botCount: Int,
    val invites: List<LiveLobbyInvite>,
    val proposals: List<LiveGameProposal>,
    /** Who wants to play the same again after a match; it starts once every connected player does. */
    val rematchUserIds: Set<String> = emptySet(),
    /** With the current settings. Null: the game's own limit. */
    val maxPlayers: Int? = null,
) {
    val gameId: LiveGameId? get() = LiveGameId.ofWireId(gameWireId)

    val players: List<LiveMember> get() = members.filter { it.role == LiveRole.PLAYER }

    val spectators: List<LiveMember> get() = members.filter { it.role == LiveRole.SPECTATOR }

    fun member(userId: String): LiveMember? = members.find { it.userId == userId }

    /** The host's Start counts as their ready. */
    fun isReady(member: LiveMember): Boolean = member.ready || member.userId == hostId
}

/** An invite into someone else's lobby, waiting for the user's answer. [message]: own words of the friend, "" for none. */
data class LiveInvite(
    val lobbyId: String,
    val gameWireId: String,
    val fromUserId: String,
    val expiresAt: Long,
    val message: String = "",
)

/** The server refuses longer invite messages. */
const val MAX_INVITE_MESSAGE_LENGTH = 100

/** Who is in the live games area right now: the user's friends by id, everyone as a number. */
data class LiveOnline(val friendIds: Set<String> = emptySet(), val total: Int = 0)
