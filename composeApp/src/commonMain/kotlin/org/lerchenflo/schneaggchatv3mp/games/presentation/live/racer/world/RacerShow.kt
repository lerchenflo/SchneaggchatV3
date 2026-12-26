package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import kotlinx.coroutines.CoroutineScope
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarLook
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CAR_LENGTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CAR_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Drive
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.HitKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RAIL_X
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerHappening
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.ConfettiRain
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.ParticlesView
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageCamera
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageShow
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.WindView
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.shareBetween
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.smooth
import kotlin.math.abs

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
private const val HALF_LENGTH = (CAR_LENGTH / 2).toFloat()

private const val SMOKES_BELOW = 0.4f
private const val SMOKES_MORE_BELOW = 0.2f
private const val HOOD_HEIGHT = 0.95f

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
                sparks.burst(16, figure.x, DOOR_HEIGHT, figure.z - HALF_LENGTH, speedOf(hit.userId))
                smoke.burst(8, figure.x, DOOR_HEIGHT, figure.z - HALF_LENGTH, speedOf(hit.userId))
                figure.motion.dive(strength = 1.4f)
            }
            HitKind.SCRAPE, HitKind.RAIL -> {
                sparkAtSide(hit.userId, side, count = 12)
                figure.motion.kick(-side, strength = 0.7f)
            }
        }
        if (hit.userId == input.followedId()) camera.hit(strength = if (hit.kind == HitKind.REAR || hit.kind == HitKind.HEAD_ON) 1f else 0.35f)
    }

    private fun sideOfHit(hit: RacerHappening.Hit, figure: DriverFigure): Int {
        val otherX = hit.vehicleId?.let(race.traffic::find)?.xAt(race.now)?.toFloat() ?: return if (figure.x < 0) -1 else 1
        return if (otherX < figure.x) -1 else 1
    }

    private fun showOut(userId: String) {
        val figure = findFigure(userId) ?: return
        sparks.burst(30, figure.x, DOOR_HEIGHT, figure.z - HALF_LENGTH, forwardSpeed = 0f)
        smoke.burst(20, figure.x, DOOR_HEIGHT, figure.z, forwardSpeed = 0f)
        if (userId == input.followedId()) camera.hit(strength = 1.6f)
    }

    private fun showRam(ram: RacerHappening.Ram) {
        val from = findFigure(ram.fromId) ?: return
        val to = findFigure(ram.toId) ?: return
        sparks.burst(14, (from.x + to.x) / 2, DOOR_HEIGHT, (from.z + to.z) / 2, speedOf(ram.toId))
        val side = if (to.x < from.x) -1 else 1
        from.motion.kick(-side, strength = 0.5f)
        to.motion.kick(side, strength = 1f)
        when (input.followedId()) {
            ram.toId -> camera.hit(strength = 0.7f)
            ram.fromId -> camera.hit(strength = 0.4f)
        }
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
            smokeOf(drive).let { if (it > 0) smoke.burst(it, figure.x, HOOD_HEIGHT, figure.z - HALF_LENGTH * 0.7f, speed * 0.6f) }
            if (drive.isSpinning(race.now)) smoke.burst(1, figure.x, 0.1f, figure.z + HALF_LENGTH / 2, speed * 0.4f)
            if (drive.isBoosting(race.now)) for (side in listOf(-1, 1)) {
                flames.burst(1, figure.x + side * EXHAUST_ASIDE, EXHAUST_HEIGHT, figure.z + HALF_LENGTH, speed)
            }
        }
    }

    /** How many puffs come out of a damaged car each time. */
    private fun smokeOf(drive: Drive): Int = when {
        drive.healthShare < SMOKES_MORE_BELOW -> 2
        drive.healthShare < SMOKES_BELOW -> 1
        else -> 0
    }

    private fun leansOnRail(drive: Drive): Boolean =
        abs(drive.state.x) + CAR_WIDTH / 2 >= RAIL_X - 0.02 && drive.controls.steer * drive.state.x > 0

    private fun sparkAtSide(userId: String, side: Int, count: Int) {
        val figure = findFigure(userId) ?: return
        sparks.burst(count, figure.x + side * HALF_WIDTH, DOOR_HEIGHT, figure.z, speedOf(userId))
    }
}
