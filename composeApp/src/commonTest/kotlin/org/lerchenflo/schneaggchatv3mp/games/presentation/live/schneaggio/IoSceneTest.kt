package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoFeedEvent
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoFeedType

private const val OWN_SLOT = 0
private const val WATCHED_SLOT = 1
private const val FRAME_MILLIS = 16.0

class IoSceneTest {
    private val match = previewIoState().match!!
    private val ownSnail = match.snail(OWN_SLOT)!!
    private val watchedSnail = match.snail(WATCHED_SLOT)!!

    private fun IoScene.advance(millis: Double) = repeat((millis / FRAME_MILLIS).toInt()) {
        advance(FRAME_MILLIS, steerAngle = null, isDriving = false, hasLantern = false, watchedSlot = WATCHED_SLOT)
    }

    private fun sceneAfterOwnCut() = IoScene(match.round!!, OWN_SLOT).apply {
        onMatch(match)
        advance(millis = 100.0)
        val cut = IoFeedEvent(match.feed.last().id + 1, IoFeedType.SELF_CRASH, slot = OWN_SLOT, by = null, team = null)
        onMatch(match.copy(tick = match.tick + 1, snails = match.snails - ownSnail, feed = match.feed + cut))
    }

    @Test
    fun cameraStaysAtTheOwnCutWhileItsCubesFly() {
        val scene = sceneAfterOwnCut()
        scene.advance(millis = 500.0)
        assertTrue(scene.effects.bursts.isNotEmpty())
        assertTrue(abs(scene.cameraX - ownSnail.x) < 0.1)
    }

    @Test
    fun cameraGoesOnToTheWatchedSnailAfterwards() {
        val scene = sceneAfterOwnCut()
        scene.advance(millis = 2_500.0)
        assertTrue(scene.effects.bursts.isEmpty())
        assertTrue(abs(scene.cameraX - watchedSnail.x) < 0.1)
    }
}
