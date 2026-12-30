package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.ENTRY_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.FENCE_AT
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Obstacle
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.ObstacleKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerCourse
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerRace
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerRoad
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerShortcuts
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Shortcut
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.railX
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LitThings
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageCourse
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageCrowd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageThing
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.VehicleLights
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.switchLights
import kotlin.concurrent.Volatile
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.sin
import kotlin.random.Random

/** In meters before it begins. It takes a few seconds on a slow phone, and it should be there before anybody sees it. */
private const val ORDERED_BEFORE = 1_300.0
private const val SHOWN_BEFORE = 620.0

/** Without the surroundings only as early as one has to see where it goes. */
private const val SHOWN_BEFORE_PLAIN = 180.0
private const val SHOWN_AFTER = 130.0
private const val SIGN_BEFORE = 75.0

/** Between two hairpins there is less room. */
private const val SIGN_BEFORE_ON_PASS = 25.0
private const val SIGN_ASIDE = 2.2
private const val LAMPS = 5f
private const val FALLS_SECONDS = 0.8f

/** In the tunnel nothing hides the light at its end. */
private const val HAZE_IN_TUNNEL = 0.3f

internal fun RacerRoad.toCourse(shortcuts: RacerShortcuts) = StageCourse(RacerCourse(this, shortcuts.all))

/** From post to post of the rails beside a way it is twice as far. A bit outside of the edge that holds a car, so that no car stands in them. */
private const val RAIL_STEP = 2.0
private const val RAIL_BEHIND_EDGE = 0.1f

/**
 * Where a way has rails, in meters along it: everywhere but on a bridge, inside of a tunnel and over a gap.
 * Keywords: rail, way, shortcut, ranges, bridge, tunnel, gap
 */
private fun Shortcut.railedParts(): List<ClosedFloatingPointRange<Double>> {
    return listOfNotNull(bridge, tunnel, jump?.let { it.from..it.to }).fold(listOf(0.0..length)) { parts, open ->
        parts.flatMap { listOf(it.start..minOf(it.endInclusive, open.start), maxOf(it.start, open.endInclusive)..it.endInclusive) }.filter { it.endInclusive > it.start }
    }
}

/**
 * The rails on both sides of a [shortcut], at the edges that hold a car, so that everybody sees where one can drive. They begin at the rail of the road.
 * [isOpenAt]: at a place of the map one drives over the edge, so there is no rail.
 * Keywords: rail, shortcut, way, edge, mesh, both sides
 */
private fun railsBeside(shortcut: Shortcut, course: StageCourse, origin: Point3, isOpenAt: (Point3) -> Boolean): MeshShape = meshShape {
    fun steps(range: ClosedFloatingPointRange<Double>): List<Double> {
        val count = ceil((range.endInclusive - range.start) / RAIL_STEP).toInt().coerceAtLeast(1)
        return (0..count).map { range.start + (range.endInclusive - range.start) * it / count }
    }
    fun onWay(along: Double, isOuter: Boolean): RailFoot {
        val inner = shortcut.innerEdgeAt(along)
        val across = if (isOuter) inner + shortcut.widthAt(along) else inner
        val inwards = course.directionOn(shortcut, along, right = (if (isOuter) -shortcut.side else shortcut.side).toFloat(), ahead = 0f)
        return RailFoot(course.beside(shortcut, along, shortcut.side * (across - ENTRY_WIDTH / 2).toFloat()) - origin - inwards * RAIL_BEHIND_EDGE, inwards)
    }
    // There the way still lies beside the road. Its outer edge has a rail, the inner one begins at the rail of the road
    fun atRoad(place: Double, isOuter: Boolean): RailFoot {
        fun at(aside: Double) = course.carry(Point3((shortcut.side * aside).toFloat(), 0f, toWorldZ(place)), aside = 0f) - origin
        val edge = if (isOuter) maxOf(shortcut.rail, shortcut.outerEdgeAt(place)) else shortcut.rail
        val inwards = (at(edge - 1) - at(edge)) * if (isOuter) 1f else -1f
        return RailFoot(at(edge) - inwards * RAIL_BEHIND_EDGE, inwards)
    }
    // The end of the way is not cut as the road is, but across itself: its outer edge begins earlier
    fun outerEndsEarlier(angle: Double) = ENTRY_WIDTH / 2 * abs(sin(angle)) + RAIL_STEP / 4
    for (isOuter in listOf(false, true)) for (part in shortcut.railedParts()) {
        val into = if (isOuter) steps(shortcut.from..shortcut.leaves - outerEndsEarlier(shortcut.angle)) else listOf(shortcut.leaves)
        val out = if (isOuter) steps(shortcut.joins + outerEndsEarlier(shortcut.angleAtEnd)..shortcut.to) else listOf(shortcut.joins)
        val feet = into.filter { part.start == 0.0 }.map { atRoad(it, isOuter) } + steps(part).map { onWay(it, isOuter) } + out.filter { part.endInclusive == shortcut.length }.map { atRoad(it, isOuter) }
        // Seen from the way the right one goes back from left to right
        (if (isOuter == shortcut.side > 0) feet.reversed() else feet).splitAt { isOpenAt(it.at + origin) }.forEach(::wayRail)
    }
}

/**
 * What is left of a list without everything that [isGone], one list for each stretch in between.
 * Keywords: split, parts, stretches, gaps, filter
 */
private fun <Item> List<Item>.splitAt(isGone: (Item) -> Boolean): List<List<Item>> =
    fold(mutableListOf(mutableListOf<Item>())) { parts, item -> parts.apply { if (isGone(item)) add(mutableListOf()) else last() += item } }

/** The land around all shortcuts of a race, what stands in the way there, and the signs before them. */
internal class ShortcutView(private val stage: RunnerStage, private val race: RacerRace, private val workshop: CoroutineScope, daytime: Daytime) {
    private val shortcuts = race.rules.shortcuts
    private val paint = stage.createLacquer(LightColor(1f, 1f, 1f)).apply { switchLights(VehicleLights.Off.copy(front = daytime.windows, rear = LAMPS)) }
    /** A house stands on the land, never on a way. */
    private val obstacleMeshes by lazy { (ObstacleKind.entries - ObstacleKind.HOUSE).associateWith { stage.mesh(obstacleShape(it)) } }
    private val scenes = shortcuts.all.map(::Scene)

    fun show(place: Double, reach: ViewReach, seconds: Float) = scenes.forEach { it.show(place, reach, seconds) }

    fun find(obstacleId: Int): Obstacle? = shortcuts.all.firstNotNullOfOrNull { shortcut -> shortcut.obstacles.find { it.id == obstacleId } }

    /** Somebody drove into a tree. [turns] as in [Crash]. */
    fun fell(obstacle: Obstacle, turns: Float) = scenes.forEach { it.fell(obstacle, turns) }

    /** Of the usual one. */
    fun hazeAt(place: Double, x: Double): Float {
        val shortcut = shortcuts.at(place)?.takeIf { it.isOnWay(place, x) } ?: return 1f
        val tunnel = shortcut.tunnel ?: return 1f
        return if (shortcut.alongAt(place) in tunnel) HAZE_IN_TUNNEL else 1f
    }

    private inner class Scene(private val shortcut: Shortcut) {
        private var isOrdered = false

        @Volatile
        private var land: Land? = null
        private val lands = mutableListOf<StageThing>()
        private var obstacles: List<ObstacleCrowd>? = null
        private var sign: StageThing? = null

        /**
         * Everything of this shortcut, as long as it is near enough to [place] to be seen.
         * Keywords: shortcut, land, obstacles, sign, show, near
         */
        fun show(place: Double, reach: ViewReach, seconds: Float) {
            if (place < shortcut.from - ORDERED_BEFORE) return
            if (!isOrdered) order()
            val seen = reach.around(place, far = if (stage.isPlain) SHOWN_BEFORE_PLAIN else SHOWN_BEFORE, near = SHOWN_AFTER)
            val isNear = shortcut.from < seen.endInclusive && shortcut.to > seen.start
            land?.let { uploadNext(it, isNear) }
            lands.forEachIndexed { index, thing -> thing.isShown = isNear && (!stage.isPlain || index < (land?.shownWhenPlain ?: 0)) }
            if (isNear && obstacles == null) prepareThings()
            obstacles?.forEach { it.show(isNear, seconds) }
            sign?.isShown = isNear
        }

        private fun order() {
            isOrdered = true
            workshop.launch(Dispatchers.Default) {
                land = landOf(StageCourse(RacerCourse(race.road, listOf(shortcut))), Random(shortcut.from.toInt()))
            }
        }

        private fun landOf(course: StageCourse, random: Random): Land {
            val way = PassWayLand(shortcut, course)
            return Land(way.origin, listOf(way.way(), railsBeside(shortcut, course, way.origin, ::isOpenAt), way.surroundings(random)), shownWhenPlain = 2)
        }

        private val roadCourse by lazy { RacerCourse(race.road) }

        /**
         * Whether a car gets over the edge of the way at this place of the map: without rails, as far as there is land beside the road.
         * Keywords: open, edge, rail, land, fence, way
         */
        private fun isOpenAt(at: Point3): Boolean =
            !race.rules.hasRails && abs(roadCourse.toRoad(at.x.toDouble(), -at.z.toDouble(), around = (shortcut.from + shortcut.to) / 2).x) < railX(race.rules.lanes) + FENCE_AT

        /** Only one in every picture, or it would stutter. */
        private fun uploadNext(land: Land, isNear: Boolean) {
            val shape = land.shapes.getOrNull(lands.size)?.takeIf { it.cornerCount > 0 } ?: return
            lands += stage.add(stage.mesh(shape), paint, litAs = LitThings.ROAD).also {
                it.stand(land.origin)
                it.isShown = isNear
            }
        }

        private fun prepareThings() {
            obstacles = shortcut.obstacles.groupBy { it.kind }.map { (kind, those) -> ObstacleCrowd(stage.addCrowd(obstacleMeshes.getValue(kind), those.size, paint), those) }
            sign = stage.add(stage.mesh(shortcutSign(shortcut.kind, shortcut.side, hasJump = shortcut.jump != null)), paint, litAs = LitThings.ROAD).also {
                it.moveTo((shortcut.side * (shortcut.rail + SIGN_ASIDE)).toFloat(), 0f, toWorldZ(shortcut.from - if (shortcut.kind.isOnPass) SIGN_BEFORE_ON_PASS else SIGN_BEFORE))
            }
        }

        fun fell(obstacle: Obstacle, turns: Float) {
            obstacles?.forEach { it.fell(obstacle, turns) }
        }
    }

    /** [shownWhenPlain]: so many of the [shapes] a slow device shows too. */
    private class Land(val origin: Point3, val shapes: List<MeshShape>, val shownWhenPlain: Int)
}

/** All [obstacles] of one kind on one shortcut. */
private class ObstacleCrowd(private val crowd: StageCrowd, private val obstacles: List<Obstacle>) {
    private class Fall(val index: Int, val turn: Float, var passed: Float = 0f)

    private val falling = mutableListOf<Fall>()

    init {
        obstacles.indices.forEach { place(it, turn = it * 1.7f, pitch = 0f) }
        crowd.commit()
    }

    private fun place(index: Int, turn: Float, pitch: Float) {
        val obstacle = obstacles[index]
        // A log lies across the way
        crowd.place(index, obstacle.x.toFloat(), 0f, toWorldZ(obstacle.place), turn = if (obstacle.kind == ObstacleKind.TREE) turn else 0f, pitch = pitch)
    }

    /** Away from the car, and to the side it was hit on. */
    fun fell(obstacle: Obstacle, turns: Float) {
        val index = obstacles.indexOf(obstacle).takeIf { it >= 0 } ?: return
        if (falling.none { it.index == index }) falling += Fall(index, turn = turns * 0.9f)
    }

    fun show(isNear: Boolean, seconds: Float) {
        crowd.thing.isShown = isNear
        val moving = falling.filter { it.passed < FALLS_SECONDS }
        if (moving.isEmpty()) return
        moving.forEach {
            it.passed += seconds
            val share = (it.passed / FALLS_SECONDS).coerceAtMost(1f)
            place(it.index, it.turn, pitch = -share * share * LIES_AT)
        }
        crowd.commit()
    }

    private companion object {
        const val LIES_AT = 0.47f * PI.toFloat()
    }
}
