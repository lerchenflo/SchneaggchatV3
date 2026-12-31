package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CAR_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.ParticlesView
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import kotlin.math.sign

private const val DOOR_HEIGHT = 0.55f
private const val EXHAUST_HEIGHT = 0.32f
private const val EXHAUST_ASIDE = 0.55f
private const val HALF_WIDTH = (CAR_WIDTH / 2).toFloat()
private const val BONNET_HEIGHT = 0.9f

/** Of the length of a car, from its middle. */
private const val ENGINE_AHEAD = 0.34f

/** Almost as fast as the car, so that it stays around it. */
private const val SMOKE_DRIVES_ALONG = 0.93f

/** Of the speed of the car: whatever flies off is slowed down by the air at once. */
private const val PARTS_KEEP_SPEED = 0.45f

/** How much hay flies out of a bale, and how much of the speed of the car it gets. */
private const val HAY_PARTS = 48
private const val HAY_KEEPS_SPEED = 0.6f

/** Everything that flies around the cars. */
internal class RacerEffects(stage: RunnerStage) {
    private val sparks = ParticlesView(stage, stage.mesh(sparkShape()), MetalSparks)
    private val smoke = ParticlesView(stage, stage.mesh(smokeShape()), Smoke, stage.glass)
    private val engineSmoke = ParticlesView(stage, stage.mesh(smokeShape(EngineSmokeColor)), Smoke, stage.glass)
    private val flames = ParticlesView(stage, stage.mesh(flameShape()), Flames)
    private val parts = ParticlesView(stage, stage.mesh(partShape()), BrokenParts)
    private val straw = ParticlesView(stage, stage.mesh(strawShape()), Straw)
    private val splinters = ParticlesView(stage, stage.mesh(splinterShape()), Splinters)

    /** [seconds]: with slow motion. */
    fun show(seconds: Float, eye: Point3) {
        listOf(sparks, smoke, flames, parts, straw, splinters).forEach { it.show(seconds) }
        engineSmoke.show(seconds, clearAround = eye)
    }

    /** [speed]: of the car right after it. */
    fun crash(crash: Crash, car: DriverFigure, speed: Float) {
        if (crash.isAlongSide) return scrape(car, side = -sign(crash.turns), count = 4 + (14 * crash.strength).toInt(), speed)
        val (x, ground, z) = car.placeOn(aside = -crash.turns * HALF_WIDTH, ahead = car.length / 2)
        val y = ground + DOOR_HEIGHT
        sparks.burst(4 + (30 * crash.strength).toInt(), x, y, z, speed)
        smoke.burst((14 * crash.strength).toInt(), x, y, z, speed)
        if (crash.strength < MIDDLE_FROM) return
        parts.burst((14 * crash.strength).toInt(), x, y, z, speed * PARTS_KEEP_SPEED)
        splinters.burst((26 * crash.strength).toInt(), x, y, z, speed * PARTS_KEEP_SPEED)
    }

    /**
     * A bale of hay bursts at the front of a [car].
     * Keywords: hay, straw, bale, burst, particles, front
     */
    fun hay(car: DriverFigure, speed: Float) = car.placeOn(aside = 0f, ahead = car.length / 2).let { straw.burst(HAY_PARTS, it.x, it.y + BONNET_HEIGHT, it.z, speed * HAY_KEEPS_SPEED) }

    /** [side]: 1 along its right one. */
    fun scrape(car: DriverFigure, side: Float, count: Int, speed: Float) =
        car.placeOn(aside = side * HALF_WIDTH, ahead = 0f).let { sparks.burst(count, it.x, it.y + DOOR_HEIGHT, it.z, speed) }

    fun ram(from: DriverFigure, to: DriverFigure, strength: Float, speed: Float) =
        sparks.burst(6 + (18 * strength).toInt(), (from.x + to.x) / 2, (from.ground + to.ground) / 2 + DOOR_HEIGHT, (from.z + to.z) / 2, speed)

    fun smokeFromTires(car: DriverFigure, speed: Float) = car.placeOn(aside = 0f, ahead = -car.length / 4).let { smokeAt(it, speed) }

    /**
     * Both rear wheels smoke in a drift.
     * Keywords: drift, smoke, tires, rear, wheels
     */
    fun smokeFromDrift(car: DriverFigure, speed: Float) {
        for (side in listOf(-1, 1)) car.placeOn(aside = side * HALF_WIDTH, ahead = -car.length / 3).let { smokeAt(it, speed) }
    }

    /**
     * From a vehicle on the road.
     * Keywords: smoke, tires, traffic, road, slide
     */
    fun smokeFromTires(x: Float, z: Float, speed: Float) = smokeAt(Point3(x, 0f, z), speed)

    private fun smokeAt(ground: Point3, speed: Float) = smoke.burst(1, ground.x, ground.y + 0.1f, ground.z, speed * 0.4f)

    fun smokeFromEngine(car: DriverFigure, speed: Float) =
        car.placeOn(aside = 0f, ahead = car.length * ENGINE_AHEAD).let { engineSmoke.burst(1, it.x, car.y + BONNET_HEIGHT, it.z, speed * SMOKE_DRIVES_ALONG) }

    fun boost(car: DriverFigure, speed: Float) {
        for (side in listOf(-1, 1)) car.placeOn(aside = side * EXHAUST_ASIDE, ahead = -car.length / 2).let { flames.burst(1, it.x, it.y + EXHAUST_HEIGHT, it.z, speed) }
    }
}
