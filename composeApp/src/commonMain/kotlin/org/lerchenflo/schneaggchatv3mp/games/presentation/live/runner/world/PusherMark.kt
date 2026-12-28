package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import kotlin.math.sin

/** Of the race. */
private const val STAYS_MILLIS = 1_300L

/** An arrow over whoever pushed the followed snail a moment ago, so one knows whom to push back. Like [FollowedMark], which is over the pushed one. */
internal class PusherMark(stage: RunnerStage) {
    private val arrow = stage.add(stage.mesh(arrowShape(WorldColors.pusher)), castsShadow = false)
    private var pusherId: String? = null
    private var until = 0L

    /**
     * From [now] of the race on the arrow is over [byUserId] for a moment.
     * Keywords: pushed, pusher, start, arrow
     */
    fun onPushed(byUserId: String, now: Long) {
        pusherId = byUserId
        until = now + STAYS_MILLIS
    }

    /**
     * Follows the pusher as long as it is seen. [now] of the race, [find]: the snail of a user.
     * Keywords: pusher, arrow, mark, show, who
     */
    fun show(now: Long, find: (String) -> SnailFigure?) {
        val pusher = pusherId?.takeIf { now < until }?.let(find)?.takeUnless { it.isInTheWay }
        arrow.isShown = pusher != null
        if (pusher != null) arrow.moveTo(pusher.x, pusher.y + 2.3f + 0.2f * sin(now / 70f), pusher.z, turn = now / 200f, scaleX = 1.8f)
    }
}
