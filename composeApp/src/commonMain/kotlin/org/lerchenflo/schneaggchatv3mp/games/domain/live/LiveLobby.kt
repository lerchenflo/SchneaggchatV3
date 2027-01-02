package org.lerchenflo.schneaggchatv3mp.games.domain.live

enum class LiveSettingKind { CHOICE, BOOL }

/** How many bots the host wants. [LiveLobby.botCount] says how many there are: they only take free seats. */
const val BOT_COUNT_SETTING = "botCount"

/** Two against two. */
private const val JASS_TEAMS = 2
private const val JASS_TEAM_SIZE = 2

/** So nobody is thrown out by a single opponent. */
private const val MIN_KICK_VOTERS = 2

/** "AUTO" stands for the server's usual two teams. */
private const val DEFAULT_TEAM_COUNT = 2

/** The big games. All others come after them, in the order of the server. */
private val FIRST_GAMES = listOf(LiveGameId.SCHNEAGGGUESS_LIVE, LiveGameId.JASS_LIVE, LiveGameId.SCHNEAGG_IO, LiveGameId.RACER_LIVE, LiveGameId.RUNNER_LIVE)

/** One setting of a game as the server describes it; the lobby draws whatever the server offers. */
data class LiveSettingSpec(
    val key: String,
    val kind: LiveSettingKind,
    /** Empty for [LiveSettingKind.BOOL]. */
    val options: List<String>,
) {
    fun offers(value: String): Boolean = when (kind) {
        LiveSettingKind.BOOL -> value.toBooleanStrictOrNull() != null
        LiveSettingKind.CHOICE -> value in options
    }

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

    val hasBots: Boolean get() = settings.any { it.key == BOT_COUNT_SETTING }

    /** How many are too few for the game with its usual settings. */
    fun missingPlayers(playerCount: Int): Int = (minPlayers - playerCount).coerceAtLeast(0)

    /** For how many there is no seat. */
    fun playersWithoutSeat(playerCount: Int): Int = (playerCount - maxPlayers).coerceAtLeast(0)

    /** Without adding computer players first. */
    fun isPlayableWith(playerCount: Int): Boolean = missingPlayers(playerCount) == 0 && playersWithoutSeat(playerCount) == 0
}

/** To pick one from: first what [playerCount] people can play right now. Null: there is no lobby yet. */
fun List<LiveGameInfo>.inPickingOrder(playerCount: Int?): List<LiveGameInfo> {
    val (first, others) = partition { it.gameId in FIRST_GAMES }
    val fixedOrder = first.sortedBy { FIRST_GAMES.indexOf(it.gameId) } + others
    return if (playerCount == null) fixedOrder else fixedOrder.sortedByDescending { it.isPlayableWith(playerCount) }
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

/** What somebody chose for themselves in the lobby, such as a car. Each game gives the numbers its own meaning. */
data class LiveLook(val model: Int, val paint: Int)

data class LiveMember(
    val userId: String,
    val role: LiveRole,
    val ready: Boolean,
    val team: Int?,
    val connected: Boolean,
    val joinedAt: Long,
    /** Null: nothing chosen for the game of the lobby. */
    val look: LiveLook? = null,
)

/** Someone invited into the lobby who has not joined yet. */
data class LiveLobbyInvite(val userId: String, val invitedBy: String, val declined: Boolean)

/** Something said in the lobby's chat. [isOutOnly]: the players still in the match didn't get it. */
data class LiveChatMessage(val userId: String, val text: String, val number: Int, val isOutOnly: Boolean = false)

/** Whether [userId] has to go; at [needed] votes they are out of the lobby. */
data class LiveKickVote(val userId: String, val voterIds: Set<String>, val needed: Int, val expiresAt: Long)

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
    /** Who can take a bot's seat right now, or a seat in the next match once this one is over. */
    val canJoinUserIds: Set<String> = emptySet(),
    /** Who gets a bot's seat at the end of the running round. */
    val waitsToJoinUserIds: Set<String> = emptySet(),
    /** With the current settings. Null: the game's own limit. */
    val maxPlayers: Int? = null,
    /** People needed with the current settings, bots fill up the rest. Null: the game's own limit. */
    val minPlayers: Int? = null,
    /** The finished game whose result the user still looks at, also when the others are back in the lobby. Only this device knows it. */
    val shownResultGameId: LiveGameId? = null,
    val kickVotes: List<LiveKickVote> = emptyList(),
    /** Null outside of a party, also while its lobby waits for the start. */
    val party: LiveParty? = null,
    /** The server sent the result of the match that is over; a match that broke off or never began has none. */
    val hasResult: Boolean = false,
    /** The user is no longer in it, only the last result is still there to look at, see [onlyResult]. Only this device knows it. */
    val isGone: Boolean = false,
) {
    val gameId: LiveGameId? get() = LiveGameId.ofWireId(gameWireId)

    /** What the people came for: the party, not the game that was drawn last. */
    val chosenGameId: LiveGameId? get() = if (party != null) LiveGameId.PARTY_LIVE else gameId

    /** The game whose own screen covers the lobby now, from the start until the user leaves the result. */
    val playedGameId: LiveGameId? get() = if (phase == LiveLobbyPhase.RUNNING) gameId else shownResultGameId

    /** A match starts or runs. */
    val isBusy: Boolean get() = phase == LiveLobbyPhase.STARTING || phase == LiveLobbyPhase.RUNNING

    /** The match is over and the lobby not open again: until then nothing in it can be changed. */
    val isMatchOver: Boolean get() = phase == LiveLobbyPhase.ENDED

    /** The last game of the party has no result to look at, but another one follows: the lobby shows the wins until then. */
    private val isPartyGameBrokenOff: Boolean get() = isMatchOver && !hasResult && party?.isOver == false

    /** This lobby as the server sent it after [known]: the result stays until the user leaves it or the next match starts. */
    fun withResultOf(known: LiveLobby?): LiveLobby {
        val before = known?.takeIf { it.lobbyId == lobbyId }
        val shownGameId = when (phase) {
            LiveLobbyPhase.ENDED -> if (before?.isMatchOver == true && !before.isPartyGameBrokenOff) before.shownResultGameId else gameId.takeUnless { isPartyGameBrokenOff }
            LiveLobbyPhase.LOBBY -> before?.shownResultGameId
            LiveLobbyPhase.STARTING, LiveLobbyPhase.RUNNING -> null
        }
        return copy(shownResultGameId = shownGameId, party = party ?: before?.party.takeIf { shownGameId != null })
    }

    /**
     * Whether a new match runs while the user still looks at the last result of [known]: its start was missed without a connection.
     * Keywords: rematch, next match, missed start, reconnect, old result
     */
    fun runsNewMatchAfterResultOf(known: LiveLobby?): Boolean =
        known?.lobbyId == lobbyId && known.shownResultGameId != null && phase == LiveLobbyPhase.RUNNING

    /**
     * What is left of a lobby that the user was taken out of while looking at a result: nothing can be played, asked or waited for any more.
     * Keywords: lobby, gone, removed, result, end screen, background
     */
    fun onlyResult(): LiveLobby = copy(
        phase = LiveLobbyPhase.LOBBY, rematchUserIds = emptySet(), canJoinUserIds = emptySet(), waitsToJoinUserIds = emptySet(), kickVotes = emptyList(),
        party = party?.copy(nextAt = null), isGone = true,
    )

    /** Whether the party that was going on in [known] is over, so this is the lobby for a new one. */
    fun isOpenAgainAfterPartyOf(known: LiveLobby?): Boolean =
        known?.lobbyId == lobbyId && known.party != null && known.phase != LiveLobbyPhase.LOBBY && phase == LiveLobbyPhase.LOBBY

    /** Between two games of a party the host's way back to the lobby is the end of it for everybody. */
    fun endsPartyWhenLeftBy(userId: String): Boolean = isMatchOver && hostId == userId && party?.isOver == false

    val players: List<LiveMember> get() = members.filter { it.role == LiveRole.PLAYER }

    val spectators: List<LiveMember> get() = members.filter { it.role == LiveRole.SPECTATOR }

    /** How many watch the running match, 0 outside of one. */
    val matchSpectatorCount: Int get() = if (phase == LiveLobbyPhase.RUNNING) spectators.size else 0

    fun member(userId: String): LiveMember? = members.find { it.userId == userId }

    fun kickVoteAgainst(userId: String): LiveKickVote? = kickVotes.find { it.userId == userId }

    /** Only connected players vote, and never one alone. */
    fun canVoteOut(voterId: String, targetId: String): Boolean {
        val voters = players.filter { it.connected && it.userId != targetId }
        return voters.size >= MIN_KICK_VOTERS && voters.any { it.userId == voterId } && member(targetId) != null
    }

    /** Votes [userId] still has to decide about. */
    fun openKickVotesFor(userId: String): List<LiveKickVote> =
        kickVotes.filter { userId !in it.voterIds && canVoteOut(voterId = userId, targetId = it.userId) }

    /** The host alone could win a running match by removing the opponent. */
    val canHostKick: Boolean get() = phase != LiveLobbyPhase.RUNNING

    private val isKreuzjass: Boolean get() = gameId == LiveGameId.JASS_LIVE && settings["variant"] == "KREUZJASS"

    val playersPickTeams: Boolean
        get() = isKreuzjass || settings["teamAssignment"] == "PICK" && settings["mode"] == "TEAMS"

    val teamCount: Int
        get() = if (isKreuzjass) JASS_TEAMS else settings["teamCount"]?.toIntOrNull() ?: DEFAULT_TEAM_COUNT

    /** The teams that have no seat left for [userId]. The server only finds out at the start. */
    fun fullTeamsFor(userId: String): Set<Int> {
        if (!isKreuzjass) return emptySet()
        val sizes = players.filter { it.userId != userId }.mapNotNull { it.team }.groupingBy { it }.eachCount()
        return sizes.filterValues { it >= JASS_TEAM_SIZE }.keys
    }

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

/** 0 while nobody has said anything. */
val List<LiveChatMessage>.lastNumber: Int get() = lastOrNull()?.number ?: 0
