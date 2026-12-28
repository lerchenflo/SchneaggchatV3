package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerRoad
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerShortcuts
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LitThings
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageCourse
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageThing
import kotlin.math.abs

/** In slopes, see [SLOPE_DEPTH]: so many are seen, and so many more are worked out before they are needed. */
private const val SHOWN_BELOW = 4
private const val SHOWN_ABOVE = 5
private const val ORDERED_ABOVE = 8

/** The [PassMountain] around the followed car. It is worked out beside the pictures. */
internal class PassView(private val stage: RunnerStage, road: RacerRoad, shortcuts: RacerShortcuts, lanes: Int, workshop: CoroutineScope) {
    private class Finished(val number: Int, val mountain: PassMountain, val slope: PassMountain.Slope)

    private class Shown(val ground: StageThing) {
        var trees: StageThing? = null
    }

    private val paint = stage.createLacquer(LightColor(1f, 1f, 1f))
    private val places = Channel<Double>(Channel.CONFLATED)
    private val finished = Channel<Finished>(Channel.UNLIMITED)
    private val shown = HashMap<Int, Shown>()
    private var mountain: PassMountain? = null

    /** The trees of a slope whose ground is there already. */
    private var next: Pair<Shown, MeshShape>? = null

    init {
        workshop.launch(Dispatchers.Default) {
            val course = StageCourse(road::bendAt, road::heightAt, road::slopeAt)
            val made = PassMountain(road, pavedHalf(lanes), course, ways = shortcuts.all.map { PassWayLand(it, it.toSideWay(), course) })
            val done = HashSet<Int>()
            for (place in places) {
                val here = made.slopeAt(place)
                (here - SHOWN_BELOW..here + ORDERED_ABOVE).filter { it in made.slopes && done.add(it) }.sortedBy { abs(it - here) }
                    .forEach { finished.send(Finished(it, made, made.slope(it))) }
            }
        }
    }

    fun show(place: Double) {
        places.trySend(place)
        uploadNext()
        val here = mountain?.slopeAt(place) ?: return
        shown.forEach { (number, slope) ->
            val isNear = !stage.isPlain && number in here - SHOWN_BELOW..here + SHOWN_ABOVE
            slope.ground.isShown = isNear
            slope.trees?.isShown = isNear && stage.quality.surroundings == Surroundings.EVERYTHING
        }
    }

    /** Only one in every picture, or it would stutter. */
    private fun uploadNext() {
        next?.let { (slope, trees) ->
            slope.trees = add(trees)
            next = null
            return
        }
        val made = finished.tryReceive().getOrNull() ?: return
        mountain = made.mountain
        val slope = Shown(add(made.slope.ground))
        shown[made.number] = slope
        if (made.slope.trees.cornerCount > 0) next = slope to made.slope.trees
    }

    private fun add(shape: MeshShape): StageThing = stage.add(stage.mesh(shape), paint, litAs = LitThings.ROAD).also { it.stand(0f, 0f, 0f) }
}
