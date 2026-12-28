package org.lerchenflo.schneaggchatv3mp.games.domain.live

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.tarock.previewForehandPicks
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.tarock.previewTarockState
import kotlin.test.Test

/** What the table reads out of the bidding, and which settings switch a game off. */
class TarockTableTest {

    private val bidding = requireNotNull(previewTarockState(TarockPhase.BIDDING).table)

    @Test
    fun lastBidStaysAfterPassingAndAfterAHigherBid() {
        val table = bidding.copy(
            bids = listOf(
                TarockBid(1, TarockContract.PICCOLO),
                TarockBid(2, TarockContract.SOLORUFER),
                TarockBid(1, TarockContract.BETTLER),
                TarockBid(2, null),
            ),
        )

        assertThat(table.lastBidOf(1)).isEqualTo(TarockContract.BETTLER)
        assertThat(table.lastBidOf(2)).isEqualTo(TarockContract.SOLORUFER)
        assertThat(table.lastBidOf(3)).isNull()
    }

    @Test
    fun forehandOnlyPicksWhenAllOthersPassedWithoutABid() {
        val picking = requireNotNull(previewForehandPicks().table)

        assertThat(picking.isForehandPicking).isTrue()
        assertThat(picking.copy(passedSeats = setOf(1, 2)).isForehandPicking).isFalse()
        assertThat(picking.copy(highestBid = TarockContract.PICCOLO).isForehandPicking).isFalse()
        assertThat(picking.copy(phase = TarockPhase.PLAYING).isForehandPicking).isFalse()
    }

    @Test
    fun onlyKnownContractSettingsSwitchAGame() {
        assertThat(boolSetting("contract_BETTLER").switchedContract).isEqualTo(TarockContract.BETTLER)
        assertThat(boolSetting("contract_FROM_A_NEWER_SERVER").switchedContract).isNull()
        assertThat(boolSetting(DOUBLING_SETTING).switchedContract).isNull()
    }

    @Test
    fun aGameIsOnlyOffWhenTheLobbySaysSo() {
        val spec = boolSetting("contract_BETTLER")

        assertThat(spec.isContractOn(mapOf(spec.key to "true"))).isTrue()
        assertThat(spec.isContractOn(mapOf(spec.key to "false"))).isFalse()
        assertThat(spec.isContractOn(emptyMap())).isTrue()
    }

    private fun boolSetting(key: String) = LiveSettingSpec(key = key, kind = LiveSettingKind.BOOL, options = emptyList())
}
