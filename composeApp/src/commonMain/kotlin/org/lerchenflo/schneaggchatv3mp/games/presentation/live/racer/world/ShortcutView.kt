package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Obstacle
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.ObstacleKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerRace
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerRoad
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerShortcuts
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Shortcut
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.ShortcutKind
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LitThings
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.SideWay
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageCourse
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageCrowd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageThing
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.VehicleLights
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.switchLights
import kotlin.concurrent.Volatile
import kotlin.math.PI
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

internal fun RacerRoad.toCourse(shortcuts: RacerShortcuts) = StageCourse(::bendAt, ::heightAt, ::slopeAt, shortcuts.all.map { it.toSideWay() })

internal fun Shortcut.toSideWay() = SideWay(leaves, joins, side, rail.toFloat(), middle.toFloat(), length, angle, angleAtEnd, ::heightAt, { slopeAt(it) ?: 0.0 }, ::wayBendAt)

/** The land around all shortcuts of a race, what stands in the way there, and the signs before them. */
internal class ShortcutView(private val stage: RunnerStage, private val race: RacerRace, private val workshop: CoroutineScope, daytime: Daytime) {
    private val shortcuts = race.rules.shortcuts
    private val paint = stage.createLacquer(LightColor(1f, 1f, 1f)).apply { switchLights(VehicleLights.Off.copy(front = daytime.windows, rear = LAMPS)) }
    private val obstacleMeshes by lazy { ObstacleKind.entries.associateWith { stage.mesh(obstacleShape(it)) } }
    private val scenes = shortcuts.all.map(::Scene)

    fun show(place: Double, reach: ViewReach, seconds: Float) = scenes.forEach { it.show(place, reach, seconds) }

    fun find(obstacleId: Int): Obstacle? = shortcuts.all.firstNotNullOfOrNull { shortcut -> shortcut.obstacles.find { it.id == obstacleId } }

    /** Somebody drove into a tree. [turns] as in [Crash]. */
    fun fell(obstacle: Obstacle, turns: Float) = scenes.forEach { it.fell(obstacle, turns) }

    /** Of the usual one. */
    fun hazeAt(place: Double, x: Double): Float {
        val shortcut = shortcuts.at(place)?.takeIf { it.isOnWay(place, x) } ?: return 1f
        val tunnel = when (shortcut.kind) {
            ShortcutKind.TUNNEL -> shortcut.inTunnel
            ShortcutKind.DARK_TUNNEL -> shortcut.inDarkTunnel
            else -> return 1f
        }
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
                val way = shortcut.toSideWay()
                val course = StageCourse(race.road::bendAt, race.road::heightAt, race.road::slopeAt, listOf(way))
                land = landOf(way, course, Random(shortcut.from.toInt()))
            }
        }

        private fun landOf(way: SideWay, course: StageCourse, random: Random): Land {
            if (shortcut.kind.isOnPass) return PassWayLand(shortcut, way, course).let { Land(it.origin, listOf(it.way(), it.surroundings(random)), shownWhenPlain = 1) }
            return ShortcutLand(shortcut, way, course).let { made -> made.shapes(random).let { Land(made.origin, it, shownWhenPlain = it.size) } }
        }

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
