package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import kotlinx.coroutines.CoroutineScope
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarLook
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.FIRST_MOTORCYCLE
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.FIRST_TREE
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.FENCE_AT
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RoomAcross
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerCourse
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.groundOf
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.isDirtAt
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerLand
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CarState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CarGround
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CAR_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Drive
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.HitKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RAM_MOST
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RAMP_SLOPE
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerHappening
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RoadCurves
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.ShortcutKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.carsBehind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Trick
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.treesNear
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.ConfettiRain
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageCamera
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageShow
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.WindView
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.shareBetween
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.asideOf
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

/** After a break, e.g. in the background, nothing should fly through the picture. */
private const val LONGEST_PICTURE_SECONDS = 0.1f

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

/** Of the light on the road, so that the rear of the followed car lights up. */
private const val ON_CAR_AHEAD = 0.06f

/** In radians: the wind blows along the road, across it nothing of it would be seen. */
private const val WIND_WITHIN = 0.6f

/** In meters per second: from here on streaks of wind rush past, with a boost all of them and without one only this share. */
private const val STREAKS_FROM = 60f / 3.6f
private const val STREAKS_FULL = 205f / 3.6f
private const val STREAKS_WITHOUT_BOOST = 0.45f

/** In meters per second. */
private const val SPARKS_FROM = 3.0

/** No car is so far aside of another one: beyond it the numbers of a way are meant. In meters. */
private const val FAR_ASIDE = 500f

/** The whole picture of the race: moves on the race itself and everything that is seen of it. */
internal class RacerShow(private val stage: RunnerStage, private val input: RacerWorldInput, workshop: CoroutineScope) : StageShow {
    private class Driver(val look: CarLook, val figure: DriverFigure)

    private val race = input.race
    private val happenings = race.happenings.reader()
    private val daytime = Daytime.of(race.startsAt)
    private val course = race.road.takeIf { it.curves != RoadCurves.NONE }?.toCourse(race.rules.shortcuts).also { stage.course = it }
    private val garage = Garage(stage, workshop)
    private val road = RoadView(stage, seed = race.startsAt, race.finish, daytime, race.rules.lanes, race.rules.shortcuts, isPass = race.road.hairpins.isNotEmpty(), isDirtAt = race.rules::isDirtAt, hasLot = race.rules.hasLot, hasRails = race.rules.hasRails)
    private val land = LandView(stage, race.road, race.rules.shortcuts.all, race.rules.lanes, workshop, race.rules.hasLot, hasFence = !race.rules.hasRails)
    private val shortcuts = ShortcutView(stage, race, workshop, daytime)
    private val bendSigns = BendSigns(stage, race.road, race.rules.shortcuts, race.rules.lanes)
    private val chaser = race.chaser?.let { ChaserLine(stage, it, race.rules.lanes) }
    private val traffic = TrafficView(garage, daytime)
    private val drivers = HashMap<String, Driver>()
    private val effects = RacerEffects(stage)
    private val slowMotion = SlowMotion()
    private val confetti = ConfettiRain(stage)
    private val film = CrashFilm(stage, hasAirbag = race.own?.let(race::lookOf)?.hasAirbag == true)
    private val lightFromBehind = HeadBeams(stage, daytime, ON_CAR_AHEAD)
    private val streaks = WindView(stage, RoadWind, streakShape())
    private val signs = DriverSigns(stage, input.pictureOf)
    private val healthBars = CarHealthSigns(stage)
    private val camera = RacerCamera(course)

    /** Only without rails: the height of the land that cars stand on there. The one that they drive on too, the [LandView] is built in another thread and has its own. */
    private val ground: RacerLand get() = race.rules.land

    /** Where cars are on the map, and what stands on the land there. */
    private val map by lazy { RacerCourse(race.road, race.rules.shortcuts.all) }

    /**
     * How high the open land is above the road, in meters, at an [x] and a [z] of the picture. 0 on the road and on a way.
     * Keywords: ground, height, land, offroad, lift, car
     */
    private fun landAt(x: Float, z: Float): Float {
        if (race.rules.hasRails) return 0f
        val state = CarState(x.toDouble(), place = -z.toDouble(), speed = 0.0, sideways = 0.0)
        return if (race.rules.groundOf(state) == CarGround.LAND) ground.liftAt(state.place, state.x).toFloat() else 0f
    }

    /**
     * How the ground under the car of a [drive] rises: the land, the road or way it is on, or a ramp truck.
     * Keywords: slope, ground, land, road, mountain, ramp, tilt, car
     */
    private fun slopeUnder(drive: Drive): SlopeUnder {
        val state = drive.shown
        val spot = map.toMap(state.place, state.x)
        val road = map.slope.toFloat()
        val height = map.height.toFloat()
        if (race.rules.hasRails || race.rules.groundOf(state) != CarGround.LAND) return SlopeUnder(ahead = road + if (drive.rampHeight > 0) RAMP_SLOPE.toFloat() else 0f, right = 0f, road, height)
        val heading = map.heading
        return SlopeUnder(ground.slopeTowards(spot, heading).toFloat(), ground.slopeTowards(spot, heading + PI / 2).toFloat(), road, height) { right, ahead -> landBelow(state, right, ahead) }
    }

    private fun isInTunnel(state: CarState): Boolean =
        race.rules.shortcuts.at(state.place)?.let { it.isOnWay(state.place, state.x) && it.tunnel?.contains(it.alongAt(state.place)) == true } == true

    /**
     * How high the land is above the road at a car with this [state], [right] of the car and [ahead] of it along the road, in meters. Endlessly low with rails and in a tunnel, the land there is a hill over it.
     * Keywords: land, height, camera, below, ground, map
     */
    private fun landBelow(state: CarState, right: Float, ahead: Float): Float {
        if (race.rules.hasRails || isInTunnel(state)) return Float.NEGATIVE_INFINITY
        val spot = map.toMap(state.place, state.x)
        return (ground.heightAt(spot.east + map.aheadNorth * right + map.aheadEast * ahead, spot.north - map.aheadEast * right + map.aheadNorth * ahead) - map.height).toFloat()
    }

    private var lastNanos: Long? = null
    private var lastFollowed: String? = null
    private var sinceEffect = 0f
    private var aroundWinner = WINNER_FROM

    /** The own crash is shown to its end first. */
    private val isOver: Boolean get() = race.isOver && !film.isRunning

    init {
        stage.light(daytime.mood)
        stage.bend(0f, 0f, heading = 0f)
    }

    /** At the end the road belongs to the winner, so nobody drives through the picture while the camera goes around them. */
    override fun play(nanos: Long, camera: StageCamera) {
        val seconds = lastNanos?.let { ((nanos - it) / 1e9f).coerceIn(0f, LONGEST_PICTURE_SECONDS) } ?: 0f
        lastNanos = nanos
        camera.course = course
        stage.showSky(!stage.isPlain)

        race.control(input.controls())
        race.advance(input.serverTimeAt(nanos))
        happenings.readNew(::react)
        val pictureSeconds = slowMotion.slowed(seconds)
        if (input.followedId() == race.own?.userId) film.advance(seconds) else film.stop()
        val followed = (if (isOver) race.ranked().firstOrNull() else input.followedId()?.let(race::find) ?: race.ranked().firstOrNull()) ?: return
        val place = followed.shown.place
        val looksBack = input.looksBack() && followed === race.own && followed.isDriving && !isOver
        if (lastFollowed != followed.userId) this.camera.jump()
        lastFollowed = followed.userId
        this.camera.aim(followed.shown, looksBack, seconds)
        // Around the winner and in the film it looks everywhere
        val reach = if (isOver || film.isRunning) ViewReach.BOTH else this.camera.reach
        road.show(place, reach)
        land.show(place, followed.shown.x)
        val isOpen = !race.rules.hasRails
        land.showFields(place, followed.shown.x, cars = if (isOpen) race.drives.map { it.shown } else emptyList(), ground = if (isOpen) ground else null, pictureSeconds)
        shortcuts.show(place, reach, pictureSeconds)
        bendSigns.show(place, reach)
        chaser?.show(place, race.now)
        camera.haze(daytime.mood, shortcuts.hazeAt(place, followed.shown.x))
        // The film shows only the cabin, nothing may drive through it
        val isAlone = isOver || film.isInside
        if (isAlone) traffic.clear() else traffic.show(race, place, pictureSeconds, reach)
        race.drives.forEach { drive ->
            val figure = figureOf(drive)
            // On a way x counts from far off without rails, that is no distance
            val aside = abs(drive.shown.x - followed.shown.x).toFloat().let { if (it > FAR_ASIDE) 0f else it }
            figure.detailFor(distance = abs(drive.shown.place - place).toFloat() + aside, stage.quality)
            figure.show(drive, race.now, lift = drive.liftAt(race.now, race.rules.shortcuts).toFloat(), seconds, pictureSeconds, chosen = drive.blinker.toSignal(), wreck = drive.status.wreckId?.let(race.traffic::find), slope = slopeUnder(drive), landAt = ::landAt)
            // Through the rider's eyes the own motorcycle would turn right through the picture in a trick
            val isInTheWay = input.isFromInside() && drive === followed && drive.shown.trick != Trick.NONE
            if (isAlone && drive !== followed || film.isInside || isInTheWay) figure.hide()
        }
        // Who has left a free ride
        drivers.forEach { (userId, driver) -> if (race.find(userId) == null) driver.figure.hide() }
        if (!isAlone) showLastingEffects(pictureSeconds, place)
        showLightFromBehind(followed)
        effects.show(pictureSeconds, camera.eye)
        showFrom(followed, seconds, camera)
        if (isOver) figureOf(followed).let { confetti.rainOver(it.x, it.z, seconds, camera.eye) }
    }

    /** Who drives behind is never in the picture, but the light falls past the followed car onto the road. Whoever flashes goes before the nearest one. */
    private fun showLightFromBehind(followed: Drive) {
        val behind = if (isOver || film.isRunning || stage.isPlain) emptyList() else race.carsBehind(followed).filter { it.gap < FLASH_REACH }
        val flasher = behind.lastOrNull { it.driver?.isFlashing(race.now) == true }
        val car = (flasher ?: behind.lastOrNull())?.takeIf { it.driver == null || it.driver !== race.own } ?: return lightFromBehind.switch(isOn = false)
        val figure = figureOf(followed)
        val isTurnedAround = abs(followed.state.turn) > PI / 2
        val direction = if (isTurnedAround) -1 else 1
        lightFromBehind.moveTo(figure.x + direction * car.sideways.toFloat(), figure.z + direction * car.gap.toFloat(), turn = if (isTurnedAround) PI.toFloat() else 0f, y = figure.ground)
        lightFromBehind.switch(isOn = true, isFlashing = flasher != null)
    }

    private fun showFrom(followed: Drive, seconds: Float, camera: StageCamera) {
        val figure = figureOf(followed)
        // Nothing holds the camera back where the land is open, also while the car only crosses the road or a way
        val isOpen = !race.rules.hasRails && !isInTunnel(followed.shown)
        val room = if (isOpen) RoomAcross(-FENCE_AT, FENCE_AT) else race.rules.shortcuts.roomAt(followed.shown.place, followed.shown.x)
        this.camera.follow(figure, followed.state, room, isInDarkTunnel(followed), followed.isBoosting(race.now), around(followed, seconds), untilStart = -race.now / 1000f, isFromInside = input.isFromInside() && followed.isDriving && !film.isRunning, seconds, camera, slopeUnder(followed)) { right, ahead -> landBelow(followed.shown, right, ahead) }
        if (film.isInside) film.showInside(figure, camera)
        stage.turnSky(camera.heading)
        val watched = Point3(figure.x, figure.ground, figure.z)
        traffic.showTo(camera.eye, watched)
        race.drives.forEach { figureOf(it).showTo(camera.eye, watched) }
        streaks.show(windOf(followed), seconds, from = Point3(figure.x, figure.ground, camera.eye.z))
        showSigns(followed, camera.eye)
    }

    /**
     * Whether the car of [drive] is on the way through a dark tunnel, also right before and after it.
     * Keywords: tunnel, dark, shortcut, inside, camera
     */
    private fun isInDarkTunnel(drive: Drive): Boolean =
        race.rules.shortcuts.at(drive.shown.place)?.let { it.kind == ShortcutKind.DARK_TUNNEL && it.isOnWay(drive.shown.place, drive.shown.x) } == true

    /**
     * From 0 to 1, how much of the wind is seen around the [followed] car.
     * Keywords: wind, streaks, speed, boost, fast
     */
    private fun windOf(followed: Drive): Float = when {
        stage.isPlain || !followed.isDriving || abs(camera.angle) >= WIND_WITHIN -> 0f
        followed.isBoosting(race.now) -> 1f
        else -> STREAKS_WITHOUT_BOOST * shareBetween(followed.state.pace.toFloat(), STREAKS_FROM, STREAKS_FULL)
    }

    /**
     * The picture and the health bar over everybody but the [followed] one, turned to the [eye].
     * Keywords: sign, picture, health, bar, name, billboard, camera
     */
    private fun showSigns(followed: Drive, eye: Point3) {
        val angle = this.camera.angle
        race.drives.forEach { drive ->
            val figure = figureOf(drive)
            val isShown = drive !== followed && drive.outAt == null && !isOver && !film.isInside
            val size = signSize(distance = (figure.x - eye.x) * sin(angle) - (figure.z - eye.z) * cos(angle))
            if (isShown) signs.show(drive.userId, figure, size, turn = -angle) else signs.hide(drive.userId)
            if (isShown && drive.healthShare < 1f) healthBars.show(drive.userId, figure, size, drive.healthShare, turn = -angle) else healthBars.hide(drive.userId)
        }
    }

    /** At the end the camera goes around the winner. */
    private fun around(followed: Drive, seconds: Float): Float {
        if (film.isRunning) return film.aroundFor(figureOf(followed))
        if (!isOver) return 0f
        aroundWinner = (aroundWinner + seconds / WINNER_ROUND_SECONDS) % 1f
        return aroundWinner
    }

    /** Before the start somebody can still choose another car. */
    private fun figureOf(drive: Drive): DriverFigure {
        val look = race.lookOf(drive)
        drivers[drive.userId]?.let { if (it.look == look) return it.figure else it.figure.hide() }
        return DriverFigure(stage, garage.driverCar(look), look.model, daytime, race.rules.lanes, isOwn = drive === race.own).also { drivers[drive.userId] = Driver(look, it) }
    }

    private fun findFigure(userId: String): DriverFigure? = drivers[userId]?.figure

    private fun speedOf(userId: String): Float = race.find(userId)?.state?.speed?.toFloat() ?: 0f

    private fun react(happening: RacerHappening) {
        when (happening) {
            is RacerHappening.Hit -> showHit(happening)
            is RacerHappening.Out -> {
                if (happening.userId == input.followedId() && !happening.isCaught) camera.hit(strength = 1.6f)
                if (happening.userId == race.own?.userId && !happening.isCaught && race.own?.fellAt == null && race.own?.let { race.lookOf(it).model < FIRST_MOTORCYCLE } == true) film.start()
            }
            is RacerHappening.Fell -> if (happening.userId == input.followedId()) camera.hit(strength = 0.8f)
            is RacerHappening.Ram -> showRam(happening)
            is RacerHappening.CloseCall -> camera.hit(strength = 0.12f)
            is RacerHappening.LightHorn -> race.find(happening.userId)?.let { traffic.answer(race, it.state.place) }
            is RacerHappening.Boost -> if (happening.userId == input.followedId()) camera.hit(strength = 0.35f)
            is RacerHappening.Finished, is RacerHappening.TrickDone, RacerHappening.BoostReady -> Unit
        }
    }

    /**
     * Hay flies around the car, but nothing of it breaks.
     * Keywords: hay, bale, burst, car, hit, straw
     */
    private fun showHay(hit: RacerHappening.Hit, figure: DriverFigure) {
        effects.hay(figure, speedOf(hit.userId))
        if (hit.userId == input.followedId()) camera.hit(strength = 0.25f + 0.4f * hit.strength.toFloat())
    }

    private fun showHit(hit: RacerHappening.Hit) {
        val figure = findFigure(hit.userId) ?: return
        if (hit.kind == HitKind.HAY) return showHay(hit, figure)
        val before = figure.lastState ?: return
        val isObstacle = hit.kind == HitKind.TREE || hit.kind == HitKind.LOG
        val obstacle = hit.id?.takeIf { isObstacle }?.let { id -> if (id >= FIRST_TREE) treesNear(before, map, ground).find { it.id == id } else shortcuts.find(id) }
        val vehicle = hit.id?.takeUnless { isObstacle }?.let(race.traffic::find)
        val crash = crashOf(hit, before, vehicle, obstacle, race.now)
        if (hit.kind == HitKind.TREE) obstacle?.let { shortcuts.fell(it, crash.turns) }
        val impact = race.rules.impact
        val felt = crash.weakenedTo(impact.share)
        figure.crash(felt)
        figure.hurt { take(crash.weakenedTo(impact.damageShare)) }
        effects.crash(crash, figure, speedOf(hit.userId))
        vehicle?.let { traffic.shove(it, crash) }
        if (hit.userId != input.followedId()) return
        camera.hit(strength = if (felt.isAlongSide) 0.2f + 0.4f * felt.strength else 0.3f + 1.1f * felt.strength)
        if (felt.isHard) slowMotion.begin()
    }

    private fun Crash.weakenedTo(share: Double) = Crash(kind, strength * share.toFloat(), turns)

    private fun showRam(ram: RacerHappening.Ram) {
        val from = findFigure(ram.fromId) ?: return
        val to = findFigure(ram.toId) ?: return
        val strength = (maxOf(abs(ram.sideways), abs(ram.forward)) / RAM_MOST).toFloat().coerceIn(0f, 1f)
        val turns = if (to.x < from.x) -1f else 1f
        val aside = asideOf(from.x, to.x, CAR_WIDTH.toFloat())
        effects.ram(from, to, strength, speedOf(ram.toId))
        // Cars that only lean on each other stay calm
        if (!ram.isReal) return
        from.motion.kick(-turns, strength = 0.2f + 0.4f * strength)
        from.hurt { takeRam(ram, aside, isRammed = false) }
        // Then the car itself turns
        if (!ram.startsSlide) to.crash(Crash(HitKind.SCRAPE, strength, turns))
        to.hurt { takeRam(ram, -aside, isRammed = true) }
        when (input.followedId()) {
            ram.toId -> camera.hit(strength = 0.3f + 0.6f * strength)
            ram.fromId -> camera.hit(strength = 0.2f + 0.3f * strength)
        }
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
            if (leansOnRail(drive)) effects.scrape(figure, side = sign(drive.controls.steer).toFloat(), count = 2, speed)
            if (drive.state.isDrifting) effects.smokeFromDrift(figure, speed) else if (figure.isSliding) effects.smokeFromTires(figure, speed)
            if (drive.isBoosting(race.now)) effects.boost(figure, speed)
        }
        traffic.forEachSliding(race, effects::smokeFromTires)
    }

    /** From 0 to 1. It comes from a bent front, and from whatever else has used up the health. */
    private fun smokeOf(drive: Drive, figure: DriverFigure): Float = maxOf(figure.smoke, 1f - drive.healthShare / SMOKES_BELOW)

    /**
     * Whether its driver steers into the rail that the car touches: then sparks fly.
     * Keywords: rail, sparks, touch, edge, steer, scrape
     */
    private fun leansOnRail(drive: Drive): Boolean {
        val state = drive.state
        if (abs(state.pace) < SPARKS_FROM) return false
        val room = race.rules.shortcuts.roomAt(state.place, state.x)
        val half = state.widthOf(drive.values) / 2 + 0.02
        val steersTo = drive.controls.steer * cos(state.turn)
        return state.x - half <= room.left && steersTo < 0 || state.x + half >= room.right && steersTo > 0
    }
}
