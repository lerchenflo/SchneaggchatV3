package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import kotlinx.coroutines.CoroutineScope
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarLook
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CAR_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Drive
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.HitKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RAIL_X
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerHappening
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.REAR_HARDEST
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.ConfettiRain
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.ParticlesView
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageCamera
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageShow
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.WindView
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.shareBetween
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.smooth
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.asideOf
import kotlin.math.abs
import kotlin.random.Random

/** After a break, e.g. in the background, nothing should fly through the picture. */
private const val LONGEST_PICTURE_SECONDS = 0.1f

/** In milliseconds of the race, it starts at 0. */
private const val FLIGHT_BEGINS_AT = -3_600f
private const val FLIGHT_ENDS_AT = -700f

/** From its front around to behind it. */
private const val FLIGHT_FROM = 0.5f

/** Once around the winner in this many seconds. */
private const val WINNER_ROUND_SECONDS = 11f
private const val WINNER_FROM = 0.42f

private const val EFFECT_PAUSE = 0.035f
private const val DOOR_HEIGHT = 0.55f
private const val EXHAUST_HEIGHT = 0.32f
private const val EXHAUST_ASIDE = 0.55f
private const val HALF_WIDTH = (CAR_WIDTH / 2).toFloat()
private const val BONNET_HEIGHT = 0.9f

/** Of the length of a car, from its middle. */
private const val ENGINE_AHEAD = 0.34f

/** At the most, for every look at the lasting effects. */
private const val ENGINE_SMOKE = 0.55f

/** Almost as fast as the car, so that it stays around it. */
private const val SMOKE_DRIVES_ALONG = 0.93f

/** As a crash from behind that is this much faster, in meters per second. */
private const val HEAD_ON_DENT = 40f

/** How deep a car is dented, in meters. */
private const val SCRAPE_DENT = 0.05f
private const val RAIL_DENT = 0.03f

/** For each meter per second that a ram pushes aside. */
private const val RAM_DENT = 0.012f

/** A ram from behind passes on this much of the difference of the speeds, see ram in RacerHits.kt. */
private const val RAM_PASSED_ON = 0.7f

/** Of the health. */
private const val SMOKES_BELOW = 0.4f

/** The whole picture of the race: moves on the race itself and everything that is seen of it. */
internal class RacerShow(private val stage: RunnerStage, private val input: RacerWorldInput, workshop: CoroutineScope) : StageShow {
    private class Driver(val look: CarLook, val figure: DriverFigure)

    private val race = input.race
    private val happenings = race.happenings.reader()
    private val daytime = Daytime.of(race.startsAt)
    private val garage = Garage(stage, workshop)
    private val road = RoadView(stage, seed = race.startsAt, race.finish, daytime)
    private val traffic = TrafficView(garage, daytime)
    private val drivers = HashMap<String, Driver>()
    private val sparks = ParticlesView(stage, stage.mesh(sparkShape()), MetalSparks)
    private val smoke = ParticlesView(stage, stage.mesh(smokeShape()), Smoke, stage.glass)
    private val engineSmoke = ParticlesView(stage, stage.mesh(smokeShape(EngineSmokeColor)), Smoke, stage.glass)
    private val flames = ParticlesView(stage, stage.mesh(flameShape()), Flames)
    private val confetti = ConfettiRain(stage)
    private val streaks = WindView(stage, RoadWind, streakShape())
    private val signs = DriverSigns(stage, input.pictureOf)
    private val healthBars = CarHealthSigns(stage)
    private val camera = RacerCamera()

    private var lastNanos: Long? = null
    private var lastFollowed: String? = null
    private var sinceEffect = 0f
    private var aroundWinner = WINNER_FROM

    init {
        stage.light(daytime.mood)
        stage.bend(0f, 0f, heading = 0f)
    }

    /** At the end the road belongs to the winner, so nobody drives through the picture while the camera goes around them. */
    override fun play(nanos: Long, camera: StageCamera) {
        val seconds = lastNanos?.let { ((nanos - it) / 1e9f).coerceIn(0f, LONGEST_PICTURE_SECONDS) } ?: 0f
        lastNanos = nanos
        camera.haze(daytime.mood)

        race.control(input.controls())
        race.advance(input.serverTimeAt(nanos))
        val followed = (if (race.isOver) race.ranked().firstOrNull() else input.followedId()?.let(race::find) ?: race.ranked().firstOrNull()) ?: return
        val place = followed.shown.place
        road.show(place)
        if (race.isOver) traffic.clear() else traffic.show(race, place, seconds)
        race.drives.forEach { drive ->
            val figure = figureOf(drive)
            figure.detailFor(distance = abs(drive.shown.place - place).toFloat())
            figure.show(drive, race.now, seconds, chosen = drive.blinker.toSignal())
            if (race.isOver && drive !== followed) figure.hide()
        }
        happenings.readNew(::react)
        if (!race.isOver) showLastingEffects(seconds)
        sparks.show(seconds)
        smoke.show(seconds)
        engineSmoke.show(seconds, clearAround = camera.eye)
        flames.show(seconds)
        showFrom(followed, seconds, camera)
        if (race.isOver) figureOf(followed).let { confetti.rainOver(it.x, it.z, seconds, camera.eye) }
    }

    private fun showFrom(followed: Drive, seconds: Float, camera: StageCamera) {
        if (lastFollowed != followed.userId) this.camera.jump()
        lastFollowed = followed.userId
        val speed = followed.state.speed
        val figure = figureOf(followed)
        this.camera.follow(figure, speed, followed.isBoosting(race.now), around(seconds), seconds, camera)
        traffic.showTo(camera.eye, figure.z)
        race.drives.forEach { figureOf(it).showTo(camera.eye, figure.z) }
        streaks.show(if (followed.isBoosting(race.now)) 1f else 0f, seconds, from = Point3(figure.x, 0f, camera.eye.z))
        showSigns(followed, from = camera.eye.z)
    }

    private fun showSigns(followed: Drive, from: Float) = race.drives.forEach { drive ->
        val isShown = drive !== followed && drive.outAt == null && !race.isOver
        val size = signSize(distance = from - figureOf(drive).z)
        if (isShown) signs.show(drive.userId, figureOf(drive), size) else signs.hide(drive.userId)
        if (isShown && drive.healthShare < 1f) healthBars.show(drive.userId, figureOf(drive), size, drive.healthShare) else healthBars.hide(drive.userId)
    }

    /** Before the start the camera goes from the front of the car to its place, at the end around the winner. */
    private fun around(seconds: Float): Float {
        if (!race.isOver) return FLIGHT_FROM * smooth(1f - shareBetween(race.now.toFloat(), FLIGHT_BEGINS_AT, FLIGHT_ENDS_AT))
        aroundWinner = (aroundWinner + seconds / WINNER_ROUND_SECONDS) % 1f
        return aroundWinner
    }

    /** Before the start somebody can still choose another car. */
    private fun figureOf(drive: Drive): DriverFigure {
        val look = race.lookOf(drive)
        drivers[drive.userId]?.let { if (it.look == look) return it.figure else it.figure.hide() }
        return DriverFigure(stage, garage.driverCar(look), daytime, hasBeam = drive === race.own).also { drivers[drive.userId] = Driver(look, it) }
    }

    private fun findFigure(userId: String): DriverFigure? = drivers[userId]?.figure

    private fun speedOf(userId: String): Float = race.find(userId)?.state?.speed?.toFloat() ?: 0f

    private fun react(happening: RacerHappening) {
        when (happening) {
            is RacerHappening.Hit -> showHit(happening)
            is RacerHappening.Out -> showOut(happening.userId)
            is RacerHappening.Ram -> showRam(happening)
            is RacerHappening.CloseCall -> camera.hit(strength = 0.12f)
            is RacerHappening.LightHorn -> showLightHorn(happening.userId)
            is RacerHappening.Boost -> if (happening.userId == input.followedId()) camera.hit(strength = 0.35f)
            is RacerHappening.Finished, RacerHappening.BoostReady -> Unit
        }
    }

    private fun showHit(hit: RacerHappening.Hit) {
        val figure = findFigure(hit.userId) ?: return
        val side = sideOfHit(hit, figure)
        when (hit.kind) {
            HitKind.HEAD_ON, HitKind.REAR -> {
                // Its end has a picture of its own
                if (race.find(hit.userId)?.outAt != null) return
                dentFront(figure, hit)
                sparks.burst(16, figure.x, DOOR_HEIGHT, figure.z - figure.length / 2, speedOf(hit.userId))
                smoke.burst(8, figure.x, DOOR_HEIGHT, figure.z - figure.length / 2, speedOf(hit.userId))
                figure.motion.dive(strength = 1.4f)
            }
            HitKind.SCRAPE, HitKind.RAIL -> {
                figure.hurt { hitSide(side, if (hit.kind == HitKind.RAIL) RAIL_DENT else SCRAPE_DENT) }
                sparkAtSide(hit.userId, side, count = 12)
                figure.motion.kick(-side, strength = 0.7f)
            }
        }
        if (hit.userId == input.followedId()) camera.hit(strength = if (hit.kind == HitKind.REAR || hit.kind == HitKind.HEAD_ON) 1f else 0.35f)
    }

    /** The harder the hit, the deeper. A HEAD_ON that is not the end is always fast, but only hits an edge. */
    private fun dentFront(figure: DriverFigure, hit: RacerHappening.Hit) {
        val vehicle = hit.vehicleId?.let(race.traffic::find) ?: return
        val speed = if (hit.kind == HitKind.HEAD_ON) HEAD_ON_DENT else (hit.strength * REAR_HARDEST).toFloat()
        figure.hurt { hitFront(speed, aside = asideOf(figure.x, vehicle.xAt(race.now).toFloat(), CAR_WIDTH.toFloat())) }
    }

    private fun sideOfHit(hit: RacerHappening.Hit, figure: DriverFigure): Int {
        val otherX = hit.vehicleId?.let(race.traffic::find)?.xAt(race.now)?.toFloat() ?: return if (figure.x < 0) -1 else 1
        return if (otherX < figure.x) -1 else 1
    }

    private fun showOut(userId: String) {
        val figure = findFigure(userId) ?: return
        sparks.burst(30, figure.x, DOOR_HEIGHT, figure.z - figure.length / 2, forwardSpeed = 0f)
        smoke.burst(20, figure.x, DOOR_HEIGHT, figure.z, forwardSpeed = 0f)
        if (userId == input.followedId()) camera.hit(strength = 1.6f)
    }

    private fun showRam(ram: RacerHappening.Ram) {
        val from = findFigure(ram.fromId) ?: return
        val to = findFigure(ram.toId) ?: return
        sparks.burst(14, (from.x + to.x) / 2, DOOR_HEIGHT, (from.z + to.z) / 2, speedOf(ram.toId))
        val side = if (to.x < from.x) -1 else 1
        dentBoth(ram, from, to, side)
        from.motion.kick(-side, strength = 0.5f)
        to.motion.kick(side, strength = 1f)
        when (input.followedId()) {
            ram.toId -> camera.hit(strength = 0.7f)
            ram.fromId -> camera.hit(strength = 0.4f)
        }
    }

    private fun dentBoth(ram: RacerHappening.Ram, from: DriverFigure, to: DriverFigure, side: Int) {
        val faster = ram.forward.toFloat() / RAM_PASSED_ON
        val sideways = abs(ram.sideways).toFloat() * RAM_DENT
        val aside = asideOf(from.x, to.x, CAR_WIDTH.toFloat())
        from.hurt { if (faster > 0f) hitFront(faster, aside) else hitSide(side, sideways) }
        to.hurt { if (faster > 0f) hitRear(faster, -aside) else hitSide(-side, sideways) }
    }

    private fun showLightHorn(userId: String) {
        findFigure(userId)?.flashedAt = race.now
        race.find(userId)?.let { traffic.answer(race, it.state.place) }
    }

    /** As dense on every display, however many pictures there are in a second. */
    private fun showLastingEffects(seconds: Float) {
        sinceEffect += seconds
        if (sinceEffect < EFFECT_PAUSE) return
        sinceEffect = 0f
        race.drives.filter { it.outAt == null && race.now > 0 }.forEach { drive ->
            val figure = figureOf(drive)
            val speed = drive.state.speed.toFloat()
            if (leansOnRail(drive)) sparkAtSide(drive.userId, side = if (figure.x < 0) -1 else 1, count = 2)
            if (drive.isSpinning(race.now)) smoke.burst(1, figure.x, 0.1f, figure.z + figure.length / 4, speed * 0.4f)
            if (Random.nextFloat() < smokeOf(drive, figure) * ENGINE_SMOKE) {
                engineSmoke.burst(1, figure.x, BONNET_HEIGHT, figure.z - figure.length * ENGINE_AHEAD, speed * SMOKE_DRIVES_ALONG)
            }
            if (drive.isBoosting(race.now)) for (side in listOf(-1, 1)) {
                flames.burst(1, figure.x + side * EXHAUST_ASIDE, EXHAUST_HEIGHT, figure.z + figure.length / 2, speed)
            }
        }
    }

    /** From 0 to 1. It comes from a bent front, and from whatever else has used up the health. */
    private fun smokeOf(drive: Drive, figure: DriverFigure): Float = maxOf(figure.smoke, 1f - drive.healthShare / SMOKES_BELOW)

    private fun leansOnRail(drive: Drive): Boolean =
        abs(drive.state.x) + CAR_WIDTH / 2 >= RAIL_X - 0.02 && drive.controls.steer * drive.state.x > 0

    private fun sparkAtSide(userId: String, side: Int, count: Int) {
        val figure = findFigure(userId) ?: return
        sparks.burst(count, figure.x + side * HALF_WIDTH, DOOR_HEIGHT, figure.z, speedOf(userId))
    }
}
