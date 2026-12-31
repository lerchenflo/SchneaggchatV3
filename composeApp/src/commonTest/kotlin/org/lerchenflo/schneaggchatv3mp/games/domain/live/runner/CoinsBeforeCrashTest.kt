package org.lerchenflo.schneaggchatv3mp.games.domain.live.runner

import assertk.assertThat
import assertk.assertions.isEqualTo
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerStatus
import kotlin.test.Test

private const val OWN_ID = "anna"
private const val LANE = 1

class CoinsBeforeCrashTest {

    @Test
    fun coinsCollectedRightBeforeTheCrashAreSentBeforeIt() {
        val sent = mutableListOf<RunnerMove>()
        val coins = listOf(10.0, 18.0, 19.0).mapIndexed { index, at -> RunnerObject(index + 1, ObjectKind.COIN, LANE, at, height = 0.5) }
        val bar = RunnerObject(9, ObjectKind.LOW, LANE, at = 20.0, length = 1.0)
        val match = RunnerMatch(speed = SoloSpeed, lanes = 3, runners = listOf(RunnerStatus(OWN_ID, lane = LANE, lives = 1)), objects = coins + bar)
        val race = RunnerRace(match, OWN_ID, serverNow = 0, send = sent::add)
        for (now in 0L..3_000L step 16) race.advance(now)

        val untilCrash = sent.takeWhile { it !is RunnerMove.Crash }.filterIsInstance<RunnerMove.CollectCoins>()
        assertThat(untilCrash.flatMap { it.coinIds }).isEqualTo(coins.map { it.id })
    }
}
