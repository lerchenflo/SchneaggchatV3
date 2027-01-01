package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoFeedEvent
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoFeedType
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoPose
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private const val OWN_SLOT = 0
private const val OTHER_SLOT = 1
private const val BOARD_SIZE = 60

/** The camera stays at [IoEffects.ownCutPose] after the own snail was cut. */
class IoEffectsTest {
    private val match = previewIoState().match!!
    private val cutPose = IoPose(4.0, 7.0, 0.0)

    private fun effectsAfterCutOf(slot: Int) = IoEffects(OWN_SLOT, BOARD_SIZE).apply {
        onMatch(match) { cutPose }
        val cut = IoFeedEvent((match.feed.lastOrNull()?.id ?: 0) + 1, IoFeedType.SELF_CRASH, slot = slot, by = null, team = null)
        onMatch(match.copy(feed = match.feed + cut)) { cutPose }
    }

    @Test
    fun theOwnCutIsKnownWhileItsCubesFly() {
        val effects = effectsAfterCutOf(OWN_SLOT)
        effects.advance(frameMillis = 100.0)
        assertEquals(cutPose, effects.ownCutPose)
        effects.advance(frameMillis = 5_000.0)
        assertNull(effects.ownCutPose)
    }

    @Test
    fun theCutOfAnotherSnailIsNotTheOwnOne() {
        assertNull(effectsAfterCutOf(OTHER_SLOT).ownCutPose)
    }
}
