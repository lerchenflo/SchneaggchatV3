package org.lerchenflo.schneaggchatv3mp.games.domain.live

import assertk.assertThat
import assertk.assertions.isEqualTo
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewLobbyState
import kotlin.test.Test

/** How many spectators a running game tells of. */
class LiveLobbySpectatorsTest {

    private val lobby = requireNotNull(previewLobbyState().lobby)
    private val watchedLobby = lobby.copy(
        members = lobby.members + listOf("david", "emma").map { LiveMember(it, LiveRole.SPECTATOR, ready = false, team = null, connected = true, joinedAt = 4) },
    )

    @Test
    fun onlyThoseWhoWatchCountAndOnlyWhileTheMatchRuns() {
        assertThat(watchedLobby.copy(phase = LiveLobbyPhase.RUNNING).matchSpectatorCount).isEqualTo(2)
        assertThat(lobby.copy(phase = LiveLobbyPhase.RUNNING).matchSpectatorCount).isEqualTo(0)
        assertThat(watchedLobby.copy(phase = LiveLobbyPhase.LOBBY).matchSpectatorCount).isEqualTo(0)
        assertThat(watchedLobby.copy(phase = LiveLobbyPhase.ENDED).matchSpectatorCount).isEqualTo(0)
    }
}
