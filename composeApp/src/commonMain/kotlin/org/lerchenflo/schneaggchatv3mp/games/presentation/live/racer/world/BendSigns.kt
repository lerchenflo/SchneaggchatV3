package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerRoad
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerShortcuts
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.TightBend
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.railX
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage

private const val SIGN_EVERY = 22.0
private const val MOST_SIGNS = 48

/** In meters, from the followed car. */
private const val SHOWN_BEHIND = 40.0
private const val SHOWN_AHEAD = 420.0

/** Red arrows on the rail outside of every tight bend, so that everybody sees early where the road turns. */
internal class BendSigns(stage: RunnerStage, private val road: RacerRoad, private val shortcuts: RacerShortcuts, lanes: Int) {
    private class Sign(val place: Double, val side: Int)

    private val aside = pavedHalf(lanes)
    private val rail = railX(lanes)

    /** By the side they point to. */
    private val crowds = listOf(-1, 1).associateWith { side -> stage.addCrowd(stage.mesh(bendSign(side)), MOST_SIGNS, stage.plainLacquer) }
    private var shownFrom: List<Double> = emptyList()

    fun show(place: Double) {
        val bends = bendsAround(place)
        val from = bends.map { it.from }
        if (from == shownFrom) return
        shownFrom = from
        val signs = bends.flatMap(::signsOf)
        crowds.forEach { (side, crowd) ->
            val those = signs.filter { it.side == side }.take(crowd.size)
            for (index in 0 until crowd.size) {
                val sign = those.getOrNull(index)
                if (sign == null) crowd.hide(index) else crowd.place(index, -side * aside, 0f, toWorldZ(sign.place))
            }
            crowd.commit()
            crowd.thing.isShown = those.isNotEmpty()
        }
    }

    /** Those that begin somewhere there. A long one is still shown while somebody is in it. */
    private fun bendsAround(place: Double): List<TightBend> {
        val first = place - SHOWN_BEHIND - LONGEST_BEND
        return generateSequence(road.nextTightBend(first, SHOWN_AHEAD)) { last -> road.nextTightBend(last.from + 1, SHOWN_AHEAD) }
            .takeWhile { it.from < place + SHOWN_AHEAD }.filter { it.to > place - SHOWN_BEHIND }.toList()
    }

    /** Not where the rail is open for a shortcut. */
    private fun signsOf(bend: TightBend): List<Sign> {
        val count = ((bend.to - bend.from) / SIGN_EVERY).toInt()
        return (1 until count).map { bend.from + it * SIGN_EVERY }
            .filter { place -> shortcuts.roomAt(place, x = 0.0).let { if (bend.side > 0) it.left >= -rail else it.right <= rail } }
            .map { Sign(it, bend.side) }
    }

    private companion object {
        const val LONGEST_BEND = 500.0
    }
}
