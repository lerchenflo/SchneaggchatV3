package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import kotlinx.coroutines.CoroutineScope
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarLook
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CAR_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Drive
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.HitKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RAIL_X
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RAM_MOST
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerHappening
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.ConfettiRain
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

/** At the most, for every look at the lasting effects. */
private const val ENGINE_SMOKE = 0.55f

/** Of the health. */
private const val SMOKES_BELOW = 0.4f

/** In meters, farther away nobody sees the smoke of a wreck. */
private const val WRECK_SMOKES_WITHIN = 200.0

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
    private val effects = RacerEffects(stage)
    private val slowMotion = SlowMotion()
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
        happenings.readNew(::react)
        val pictureSeconds = slowMotion.slowed(seconds)
        val followed = (if (race.isOver) race.ranked().firstOrNull() else input.followedId()?.let(race::find) ?: race.ranked().firstOrNull()) ?: return
        val place = followed.shown.place
        road.show(place)
        if (race.isOver) traffic.clear() else traffic.show(race, place, seconds, pictureSeconds)
        race.drives.forEach { drive ->
            val figure = figureOf(drive)
            figure.detailFor(distance = abs(drive.shown.place - place).toFloat())
            figure.show(drive, race.now, seconds, pictureSeconds, chosen = drive.blinker.toSignal(), wreck = drive.status.wreckId?.let(race.traffic::find))
            if (race.isOver && drive !== followed) figure.hide()
        }
        if (!race.isOver) showLastingEffects(pictureSeconds, place)
        effects.show(pictureSeconds, camera.eye)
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
            is RacerHappening.Out -> if (happening.userId == input.followedId()) camera.hit(strength = 1.6f)
            is RacerHappening.Ram -> showRam(happening)
            is RacerHappening.CloseCall -> camera.hit(strength = 0.12f)
            is RacerHappening.LightHorn -> showLightHorn(happening.userId)
            is RacerHappening.Boost -> if (happening.userId == input.followedId()) camera.hit(strength = 0.35f)
            is RacerHappening.Finished, RacerHappening.BoostReady -> Unit
        }
    }

    private fun showHit(hit: RacerHappening.Hit) {
        val figure = findFigure(hit.userId) ?: return
        val vehicle = hit.vehicleId?.let(race.traffic::find)
        val crash = crashOf(hit, before = figure.lastState ?: return, vehicle, race.now)
        figure.crash(crash)
        figure.hurt { take(crash) }
        effects.crash(crash, figure, speedOf(hit.userId))
        vehicle?.let { traffic.shove(it, crash) }
        if (hit.userId != input.followedId()) return
        camera.hit(strength = if (crash.isAlongSide) 0.2f + 0.4f * crash.strength else 0.3f + 1.1f * crash.strength)
        if (crash.isHard) slowMotion.begin()
    }

    private fun showRam(ram: RacerHappening.Ram) {
        val from = findFigure(ram.fromId) ?: return
        val to = findFigure(ram.toId) ?: return
        val strength = (maxOf(abs(ram.sideways), abs(ram.forward)) / RAM_MOST).toFloat().coerceIn(0f, 1f)
        val turns = if (to.x < from.x) -1f else 1f
        val aside = asideOf(from.x, to.x, CAR_WIDTH.toFloat())
        effects.ram(from, to, strength, speedOf(ram.toId))
        from.motion.kick(-turns, strength = 0.2f + 0.4f * strength)
        from.hurt { takeRam(ram, aside, isRammed = false) }
        to.crash(Crash(HitKind.SCRAPE, strength, turns))
        to.hurt { takeRam(ram, -aside, isRammed = true) }
        when (input.followedId()) {
            ram.toId -> camera.hit(strength = 0.3f + 0.6f * strength)
            ram.fromId -> camera.hit(strength = 0.2f + 0.3f * strength)
        }
    }

    private fun showLightHorn(userId: String) {
        findFigure(userId)?.flashedAt = race.now
        race.find(userId)?.let { traffic.answer(race, it.state.place) }
    }

    /** As dense on every display, however many pictures there are in a second. */
    private fun showLastingEffects(seconds: Float, place: Double) {
        sinceEffect += seconds
        if (sinceEffect < EFFECT_PAUSE) return
        sinceEffect = 0f
        race.drives.filter { race.now > 0 && (it.outAt == null || abs(it.state.place - place) < WRECK_SMOKES_WITHIN) }.forEach { drive ->
            val figure = figureOf(drive)
            val speed = drive.state.speed.toFloat()
            if (Random.nextFloat() < smokeOf(drive, figure) * ENGINE_SMOKE) effects.smokeFromEngine(figure, if (drive.outAt == null) speed else 0f)
            if (drive.outAt != null) return@forEach
            if (leansOnRail(drive)) effects.scrape(figure, side = if (figure.x < 0) -1f else 1f, count = 2, speed)
            if (figure.isSliding) effects.smokeFromTires(figure, speed)
            if (drive.isBoosting(race.now)) effects.boost(figure, speed)
        }
    }

    /** From 0 to 1. It comes from a bent front, and from whatever else has used up the health. */
    private fun smokeOf(drive: Drive, figure: DriverFigure): Float = maxOf(figure.smoke, 1f - drive.healthShare / SMOKES_BELOW)

    private fun leansOnRail(drive: Drive): Boolean =
        abs(drive.state.x) + CAR_WIDTH / 2 >= RAIL_X - 0.02 && drive.controls.steer * drive.state.x > 0
}
