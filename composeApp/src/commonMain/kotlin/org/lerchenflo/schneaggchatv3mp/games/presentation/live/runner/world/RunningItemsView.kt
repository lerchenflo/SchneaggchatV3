package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.Run
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerItem
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.RunnerStage
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val MOST_RUNNERS = 8
private const val AROUND_EACH = 2
private const val SIZE = 0.42f
private const val ASIDE = 0.95f
private const val HEIGHT = 0.55f
private const val MILLIS_PER_ROUND = 1300
private const val FULL_ROUND = 2 * PI.toFloat()

/** An item that is at work circles around its snail, so everybody sees who is protected. */
internal class RunningItemsView(stage: RunnerStage) {
    private class Circling(val item: RunnerItem, stage: RunnerStage, val isAtWork: Run.(Long) -> Boolean) {
        val crowd = stage.addCrowd(stage.mesh(itemShape(item)), MOST_RUNNERS * AROUND_EACH, castsShadow = false)
    }

    private val kinds = listOf(
        Circling(RunnerItem.SHIELD, stage, Run::isShielded),
        Circling(RunnerItem.MAGNET, stage, Run::hasMagnet),
        Circling(RunnerItem.HIGH_JUMP, stage, Run::jumpsHigh),
    )

    fun show(runs: Collection<Run>, now: Long, snailOf: (Run) -> SnailFigure?) = kinds.forEachIndexed { number, kind ->
        val begin = (now % MILLIS_PER_ROUND).toFloat() / MILLIS_PER_ROUND + number.toFloat() / kinds.size / AROUND_EACH
        var used = 0
        runs.forEach { run ->
            val snail = snailOf(run)?.takeIf { run.isRunning && !it.isInTheWay && kind.isAtWork(run, now) } ?: return@forEach
            repeat(AROUND_EACH) { place ->
                val angle = (begin + place.toFloat() / AROUND_EACH) * FULL_ROUND
                kind.crowd.place(
                    used++,
                    snail.x + ASIDE * cos(angle), snail.y + HEIGHT + number * 0.25f, snail.z + ASIDE * sin(angle),
                    turn = -angle,
                    scale = SIZE,
                )
            }
        }
        kind.crowd.thing.isShown = used > 0
        if (used == 0) return@forEachIndexed
        for (free in used until kind.crowd.size) kind.crowd.hide(free)
        kind.crowd.commit()
    }
}
