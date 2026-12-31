package org.lerchenflo.schneaggchatv3mp.games.domain.live

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import kotlin.test.Test

/** When the match on the screen is not the one that runs any more. */
class LiveLobbyTest {

    @Test
    fun `a match that runs while the last result is shown is a new one`() {
        assertThat(lobby(LiveLobbyPhase.RUNNING).runsNewMatchAfterResultOf(finished())).isTrue()
    }

    @Test
    fun `the running match stays after a short loss of the connection`() {
        assertThat(lobby(LiveLobbyPhase.RUNNING).runsNewMatchAfterResultOf(lobby(LiveLobbyPhase.RUNNING))).isFalse()
    }

    @Test
    fun `the result stays while the match is only over`() {
        assertThat(lobby(LiveLobbyPhase.ENDED).runsNewMatchAfterResultOf(finished())).isFalse()
    }

    @Test
    fun `a party game that broke off gives way to the lobby`() {
        val brokenOff = lobby(LiveLobbyPhase.ENDED, party(winnerIds = null)).withResultOf(lobby(LiveLobbyPhase.RUNNING, party(winnerIds = null)))

        assertThat(brokenOff.playedGameId).isNull()
        // Another state of the same lobby does not bring it back
        assertThat(lobby(LiveLobbyPhase.ENDED, party(winnerIds = null)).withResultOf(brokenOff).playedGameId).isNull()
    }

    @Test
    fun `a party that is over after a broken off game still shows its winner`() {
        val brokenOff = lobby(LiveLobbyPhase.ENDED, party(winnerIds = null)).withResultOf(null)

        assertThat(lobby(LiveLobbyPhase.ENDED, party(winnerIds = setOf("anna"))).withResultOf(brokenOff).shownResultGameId).isEqualTo(LiveGameId.BLOCKFALL_LIVE)
    }

    @Test
    fun `a party game with a result keeps it on the screen`() {
        val ended = lobby(LiveLobbyPhase.ENDED, party(winnerIds = null)).copy(hasResult = true)

        assertThat(ended.withResultOf(lobby(LiveLobbyPhase.RUNNING)).playedGameId).isEqualTo(LiveGameId.BLOCKFALL_LIVE)
    }

    private fun party(winnerIds: Set<String>?) = LiveParty(
        number = 1,
        total = 3,
        games = listOf(LiveGameId.BLOCKFALL_LIVE),
        winnersOfGames = emptyList(),
        wins = mapOf("anna" to 0),
        nextAt = null,
        winnerIds = winnerIds,
    )

    private fun finished() = lobby(LiveLobbyPhase.ENDED).withResultOf(lobby(LiveLobbyPhase.RUNNING))

    private fun lobby(phase: LiveLobbyPhase, party: LiveParty? = null) = LiveLobby(
        lobbyId = "lobby",
        version = 1,
        gameWireId = LiveGameId.BLOCKFALL_LIVE.name,
        visibility = LiveVisibility.PUBLIC,
        hostId = "anna",
        phase = phase,
        startsAt = null,
        settings = emptyMap(),
        members = emptyList(),
        botCount = 0,
        invites = emptyList(),
        proposals = emptyList(),
        party = party,
    )
}
