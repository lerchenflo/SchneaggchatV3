package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import assertk.assertThat
import assertk.assertions.isEqualTo
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SnailMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SnailPut
import org.lerchenflo.schneaggchatv3mp.games.domain.live.Walking
import kotlin.math.roundToInt
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OwnWalkerTest {

    @Test
    fun `a snail that stops between two tiles stands on the one the server is told`() = runTest {
        val sent = mutableListOf<SnailMove>()
        val almostOnTheNextTile = Walking<Double> { place, _, _ -> place.copy(y = 24.4965f) }
        val walker = OwnWalker(scope = backgroundScope, serverNow = { currentTime }, walkingAt = { almostOnTheNextTile }, send = { sent += it })
        walker.onPut(SnailPut(x = 24f, y = 24f, number = 1, at = 0))

        walker.steer(1.0)
        advanceTimeBy(500)
        walker.steer(null)
        runCurrent()

        assertThat(walker.walk.value?.place?.y?.roundToInt()).isEqualTo(sent.last().y.roundToInt())
    }
}
