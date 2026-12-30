package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerRoad
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerShortcuts
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.TightBend
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.railX
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage

private const val SIGN_EVERY = 22.0

/** A sharp one has bigger ones, closer together. */
private const val SHARP_SIGN_EVERY = 12.0
private const val SHARP_SIGN_SIZE = 1.9f

/** Of [bendSign] with size 1. */
private const val HALF_SIGN = 0.75f
private const val MOST_SIGNS = 48

/** In meters, from the followed car. */
private const val SHOWN_BEHIND = 40.0
private const val SHOWN_AHEAD = 420.0

/** Red arrows on the rail outside of every tight bend, so that everybody sees early where the road turns. */
internal class BendSigns(stage: RunnerStage, private val road: RacerRoad, private val shortcuts: RacerShortcuts, lanes: Int) {
    private class Sign(val place: Double, val side: Int, val size: Float)

    private val aside = pavedHalf(lanes)
    private val rail = railX(lanes)

    /** By the side they point to. */
    private val crowds = listOf(-1, 1).associateWith { side -> stage.addCrowd(stage.mesh(bendSign(side)), MOST_SIGNS, stage.plainLacquer) }
    private var shownFrom: List<Double> = emptyList()

    /**
     * Puts the signs at the bends around [place] that are seen with this [reach]. They end at the edge of the road: beside a car at the rail the camera would be
     * inside of them otherwise.
     * Keywords: bend, sign, arrow, show, place, visible
     */
    fun show(place: Double, reach: ViewReach) {
        val bends = bendsWithin(reach.around(place, far = SHOWN_AHEAD, near = SHOWN_BEHIND))
        val from = bends.map { it.from }
        if (from == shownFrom) return
        shownFrom = from
        val signs = bends.flatMap(::signsOf)
        crowds.forEach { (side, crowd) ->
            val those = signs.filter { it.side == side }.take(crowd.size)
            for (index in 0 until crowd.size) {
                val sign = those.getOrNull(index)
                if (sign == null) crowd.hide(index) else crowd.place(index, -side * (aside + HALF_SIGN * sign.size), 0f, toWorldZ(sign.place), scale = sign.size)
            }
            crowd.commit()
            crowd.thing.isShown = those.isNotEmpty()
        }
    }

    /** Those that begin somewhere there. A long one is still shown while somebody is in it. */
    private fun bendsWithin(seen: ClosedFloatingPointRange<Double>): List<TightBend> {
        val first = seen.start - LONGEST_BEND
        val within = seen.endInclusive - first
        return generateSequence(road.nextTightBend(first, within)) { last -> road.nextTightBend(last.from + 1, within) }
            .takeWhile { it.from < seen.endInclusive }.filter { it.to > seen.start }.toList()
    }

    /** Not where the rail is open for a shortcut. */
    private fun signsOf(bend: TightBend): List<Sign> {
        val every = if (bend.isSharp) SHARP_SIGN_EVERY else SIGN_EVERY
        val count = ((bend.to - bend.from) / every).toInt()
        return (1 until count).map { bend.from + it * every }
            .filter { place -> shortcuts.at(place)?.roomAt(place, x = 0.0).let { it == null || if (bend.side > 0) it.left >= -rail else it.right <= rail } }
            .map { Sign(it, bend.side, if (bend.isSharp) SHARP_SIGN_SIZE else 1f) }
    }

    private companion object {
        const val LONGEST_BEND = 500.0
    }
}
