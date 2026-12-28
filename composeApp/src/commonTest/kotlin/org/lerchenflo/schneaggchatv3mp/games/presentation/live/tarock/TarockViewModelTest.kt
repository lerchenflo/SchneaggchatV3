package org.lerchenflo.schneaggchatv3mp.games.presentation.live.tarock

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import org.lerchenflo.schneaggchatv3mp.fakes.FakeLiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.fakes.FakeUserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockPhase
import org.lerchenflo.schneaggchatv3mp.testutil.MainDispatcherRule
import org.lerchenflo.schneaggchatv3mp.testutil.TestViewModelStore
import org.lerchenflo.schneaggchatv3mp.testutil.loginTestUser
import org.lerchenflo.schneaggchatv3mp.testutil.resetGlobalState
import org.lerchenflo.schneaggchatv3mp.testutil.runViewModelTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/** When the own seat may move again after a move was sent. */
class TarockViewModelTest {

    private val mainDispatcher = MainDispatcherRule()
    private val viewModels = TestViewModelStore()
    private val repository = FakeLiveGamesRepository()

    @BeforeTest
    fun setUp() {
        mainDispatcher.setUp()
        // The own seat of the sample table
        loginTestUser("anna")
    }

    @AfterTest
    fun tearDown() {
        resetGlobalState()
        mainDispatcher.tearDown()
    }

    @Test
    fun aMoveBlocksItsStepUntilTheTableMovesOn() = runViewModelTest(viewModels) {
        repository.match.value = biddingAtStep(1)
        val viewModel = viewModels.add(TarockViewModel(repository, FakeUserIdentityRepository()))

        viewModel.onAction(TarockAction.OnPassClick)
        viewModel.onAction(TarockAction.OnPassClick)

        assertThat(repository.playCalls.calls).containsExactly(TarockMove.Pass(1))
        assertThat(viewModel.state.value.isOwnTurn).isFalse()
    }

    @Test
    fun theSameStepOfTheNextMatchIsNotBlocked() = runViewModelTest(viewModels) {
        repository.match.value = biddingAtStep(1)
        val viewModel = viewModels.add(TarockViewModel(repository, FakeUserIdentityRepository()))
        viewModel.onAction(TarockAction.OnPassClick)

        repository.match.value = biddingAtStep(2)
        repository.match.value = biddingAtStep(1)

        assertThat(viewModel.state.value.isOwnTurn).isTrue()
        viewModel.onAction(TarockAction.OnPassClick)
        assertThat(repository.playCalls.calls).containsExactly(TarockMove.Pass(1), TarockMove.Pass(1))
    }

    private fun biddingAtStep(step: Int): TarockMatch {
        val match = requireNotNull(previewTarockState(TarockPhase.BIDDING).match)
        return match.copy(table = match.table?.copy(step = step), hand = match.hand?.copy(step = step))
    }
}
