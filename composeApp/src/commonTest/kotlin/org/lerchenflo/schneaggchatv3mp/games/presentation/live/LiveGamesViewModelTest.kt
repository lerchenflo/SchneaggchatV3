package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.fakes.FakeErrorChannel
import org.lerchenflo.schneaggchatv3mp.fakes.FakeLiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.fakes.FakeSchneaggguessRepository
import org.lerchenflo.schneaggchatv3mp.fakes.FakeUserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.fakes.FakeUserRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveConnectionState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobbyPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveVisibility
import org.lerchenflo.schneaggchatv3mp.testutil.MainDispatcherRule
import org.lerchenflo.schneaggchatv3mp.testutil.TestViewModelStore
import org.lerchenflo.schneaggchatv3mp.testutil.loginTestUser
import org.lerchenflo.schneaggchatv3mp.testutil.resetGlobalState
import org.lerchenflo.schneaggchatv3mp.testutil.runViewModelTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/** What the user asks for while the connection is just gone. */
class LiveGamesViewModelTest {

    private val mainDispatcher = MainDispatcherRule()
    private val viewModels = TestViewModelStore()
    private val repository = FakeLiveGamesRepository()

    @BeforeTest
    fun setUp() {
        mainDispatcher.setUp()
        loginTestUser("anna")
    }

    @AfterTest
    fun tearDown() {
        resetGlobalState()
        mainDispatcher.tearDown()
    }

    @Test
    fun `switching to an invite waits for the connection`() = runViewModelTest(viewModels) {
        repository.connection.value = LiveConnectionState.RECONNECTING
        repository.askedInviteLobbyId.value = "other"
        val viewModel = createViewModel()

        viewModel.onAction(LiveGamesAction.OnSwitchConfirm)
        assertThat(repository.answeredLobbyIds.calls).isEmpty()

        repository.connection.value = LiveConnectionState.CONNECTED
        assertThat(repository.answeredLobbyIds.calls).containsExactly("other")
    }

    @Test
    fun `a chat message without a connection stays in the text field`() = runViewModelTest(viewModels) {
        repository.connection.value = LiveConnectionState.RECONNECTING
        val viewModel = createViewModel()

        viewModel.onAction(LiveGamesAction.OnChatTextChange("One more?"))
        viewModel.onAction(LiveGamesAction.OnChatSend)
        assertThat(viewModel.state.value.typedChat).isEqualTo("One more?")

        repository.connection.value = LiveConnectionState.CONNECTED
        viewModel.onAction(LiveGamesAction.OnChatSend)
        assertThat(viewModel.state.value.typedChat).isEqualTo("")
    }

    @Test
    fun `the question about leaving goes with the end of the match`() = runViewModelTest(viewModels) {
        val running = runningLobby()
        repository.connection.value = LiveConnectionState.CONNECTED
        repository.lobby.value = running
        val viewModel = createViewModel()

        viewModel.onAction(LiveGamesAction.OnBackClick)
        assertThat(viewModel.state.value.isLeaveDialogShown).isTrue()
        repository.lobby.value = running.copy(version = 2)
        assertThat(viewModel.state.value.isLeaveDialogShown).isTrue()

        repository.lobby.value = running.copy(version = 3, phase = LiveLobbyPhase.ENDED)
        assertThat(viewModel.state.value.isLeaveDialogShown).isFalse()
    }

    @Test
    fun `an invite ends the search for a friend`() = runViewModelTest(viewModels) {
        val viewModel = createViewModel()

        viewModel.onAction(LiveGamesAction.OnFriendSearchChange("clar"))
        viewModel.onAction(LiveGamesAction.OnFriendInvite("clara"))

        assertThat(viewModel.state.value.friendSearchQuery).isEqualTo("")
    }

    private fun runningLobby() = LiveLobby(
        lobbyId = "lobby",
        version = 1,
        gameWireId = LiveGameId.BLOCKFALL_LIVE.name,
        visibility = LiveVisibility.PUBLIC,
        hostId = "anna",
        phase = LiveLobbyPhase.RUNNING,
        startsAt = null,
        settings = emptyMap(),
        members = emptyList(),
        botCount = 0,
        invites = emptyList(),
        proposals = emptyList(),
    )

    private fun createViewModel() = viewModels.add(
        LiveGamesViewModel(
            invitedLobbyId = null,
            repository = repository,
            schneaggguessRepository = FakeSchneaggguessRepository(),
            userRepository = FakeUserRepository(),
            userIdentityRepository = FakeUserIdentityRepository(),
            errorChannel = FakeErrorChannel(),
            navigator = Navigator(),
        ),
    )
}
