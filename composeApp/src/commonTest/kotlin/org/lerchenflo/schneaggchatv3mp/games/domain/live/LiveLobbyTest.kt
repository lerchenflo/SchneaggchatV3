package org.lerchenflo.schneaggchatv3mp.games.domain.live

import assertk.assertThat
import assertk.assertions.isFalse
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

    private fun finished() = lobby(LiveLobbyPhase.ENDED).withResultOf(lobby(LiveLobbyPhase.RUNNING))

    private fun lobby(phase: LiveLobbyPhase) = LiveLobby(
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
    )
}
