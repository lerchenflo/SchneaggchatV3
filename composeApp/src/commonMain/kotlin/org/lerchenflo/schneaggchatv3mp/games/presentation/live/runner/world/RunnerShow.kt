package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.PushSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.BLOCK_HEIGHT
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.ObjectKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerHappening
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerObject
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerSpeed
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery.look
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Follower
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.ParticlesView
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageCamera
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageShow
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.WindView
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.flash
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.shareBetween
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.smooth
import kotlin.math.abs

/** After a break, e.g. in the background, nothing should fly through the picture. */
private const val LONGEST_PICTURE_SECONDS = 0.1f

private const val HOLD_AT_HIT_MILLIS = 70
private const val HOLD_AT_SLIP_MILLIS = 30

/** In milliseconds of the race, it starts at 0. */
private const val FLIGHT_BEGINS_AT = -1900f
private const val FLIGHT_ENDS_AT = -500f

private const val CRASH_STARS = 14
private const val PUSH_STARS = 9
private const val STUMBLE_STARS = 5
private const val COIN_GLINTS = 2
private const val GLINT_AHEAD = 0.5f
private const val PUFFS_PER_LANDING_SPEED = 0.55f

/** How much dust looks like the road it comes from. */
private const val DUST_OF_ROAD_SHARE = 0.7f
private const val DUST_ROUGHNESS = 1f
private const val DUSTY_SIDE_SPEED = 5f
private const val DUST_CARRIED_ALONG = 0.45f
private const val TRAIN_PUFFS = 5
private const val TRAIN_SHAKE = 0.45f
private const val TRAIN_FELT_WITHIN_LANES = 1.5f

private const val SLAM_PUFFS = 12
private const val SLAM_RING_SPEED = 5f
private const val SLAM_SHAKE = 0.45f
private const val GATE_SHAKE = 0.3f
private const val GATE_PUFFS = 3
private const val TRAIL_PAUSE = 0.08f
private const val SPARKS_IN_TRAIL = 2
private const val GROUND_WIND_SECONDS = 0.05f

/** Of the way from the first to the top speed: below that no wind is seen at the edges. */
private const val EDGE_WIND_FROM = 0.08f
private const val EDGE_WIND_ALL_FROM = 0.7f

/** The wind over the ground is still seen this far behind the snail. */
private const val WIND_ENDS_BEHIND = 3f

/** Where two snails touch, over the ground. */
private const val TOUCH_HEIGHT = 0.8f

/** The whole picture of the race: moves on the race itself and everything that is seen of it. */
internal class RunnerShow(private val stage: RunnerStage, private val input: RunnerWorldInput) : StageShow {
    private val race = input.race
    private val happenings = race.happenings.reader()
    private val clock = HitClock()

    private val landscape = LandscapeView(stage, input.workshop, input.track.lanes)
    private val sky = SkyView(stage)
    private val course = RoadCourse(stage)
    private val things = ThingsView(stage, race.pace, input.track)
    private val coins = CoinsView(stage, input.track)
    private val snails = SnailsView(stage, input)
    private val stars = ParticlesView(stage, stage.mesh(starShape()), Stars)
    private val dustPaint = stage.createPaint(DUST_ROUGHNESS)
    private val dust = ParticlesView(stage, stage.mesh(dustShape()), Dust, dustPaint)
    private val sparks = ParticlesView(stage, stage.mesh(starShape()), Sparks)
    private val edgeWind = WindView(stage, EdgeWind, windShape())
    private val groundWind = WindView(stage, GroundWind, windShape())
    private val groundWindStrength = Follower(GROUND_WIND_SECONDS)
    private val slimeThrows = SlimeThrows(stage)
    private val runningItems = RunningItemsView(stage)
    private val camera = ChaseCamera()

    private var finale: Finale? = null
    private var lastNanos: Long? = null
    private var sinceTrail = 0f
    private var isTrailDue = false

    /** Of the race, as it is shown. */
    private var exactNow = race.now.toDouble()
    private val now: Long get() = exactNow.toLong()

    override fun play(nanos: Long, camera: StageCamera) {
        val seconds = lastNanos?.let { ((nanos - it) / 1e9f).coerceIn(0f, LONGEST_PICTURE_SECONDS) } ?: 0f
        lastNanos = nanos

        val serverTime = input.serverTimeAt(nanos)
        race.advance(serverTime.toLong())
        happenings.readNew(::react)
        val finale = finale ?: race.match.end?.let { Finale(stage, it, endedAt = now) }?.also { finale = it }
        exactNow = finale?.slowedDown(seconds) ?: clock.shownAt(maxOf(serverTime - race.startsAt, race.now.toDouble()), seconds)
        val followed = (finale?.winnerId ?: input.followedId())?.let(race::find) ?: race.runs.firstOrNull() ?: return
        val distance = exactlyAt(exactNow, followed::distanceAt)
        landscape.show(race.match.sections, distance)
        val scene = race.match.sections.sceneAt(distance)
        sky.show(scene, seconds, camera)
        dustPaint.flash(LightColor(scene.look.ground.road), DUST_OF_ROAD_SHARE)
        waitForTrail(seconds)
        course.bend(distance)
        if (followed.isRunning && followed.isProtected(now) && followed.heightAt(now) < BLOCK_HEIGHT) {
            things.clearWay(followed.body.laneAt(now), distance, now)
        }
        if (finale != null) things.sinkAll(seconds)
        things.findRushingVehicles(distance, input.track.toWorldX(followed.xAt(now)), now, ::rushPast)
        things.show(race.match.objects, distance, input.track.toWorldX(followed.xAt(now)), cameraX = camera.eye.x, exactNow)
        finale?.show(toWorldZ(distance), seconds, camera.eye)
        snails.show(race, followed, finale?.podium, exactNow, seconds)
        val speedShare = shareOfTopSpeed(distance)
        snails.find(followed.userId)?.let {
            this.camera.follow(it, speedShare, finale?.frontShare ?: startFlight(), seconds, camera)
            if (finale == null) raiseDust(it, race.pace.speedAt(distance).toFloat())
            showGroundWind(it, seconds)
        }
        showTuckedSnails(race.pace.speedAt(distance).toFloat())
        coins.show(if (finale == null) race.match.objects else emptyList(), distance, now, seconds, camera)
        runningItems.show(if (finale == null) race.runs else emptyList(), now) { snails.find(it.userId) }
        stars.show(seconds)
        dust.show(seconds)
        sparks.show(seconds)
        slimeThrows.show(now, seconds)
        edgeWind.show(if (finale == null) shareBetween(speedShare, EDGE_WIND_FROM, EDGE_WIND_ALL_FROM) else 0f, seconds, camera.eye)
    }

    /** Before the start the camera flies around the own snail: 1 in front of it, 0 at its place behind it. */
    private fun startFlight(): Float = smooth(1f - shareBetween(now.toFloat(), FLIGHT_BEGINS_AT, FLIGHT_ENDS_AT))

    /**
     * From 0 at the start of the run to 1, without a top speed at that of a normal match: a wider picture than that would be distorted.
     * Keywords: speed, share, top, camera, wind
     */
    private fun shareOfTopSpeed(distance: Double): Float {
        val speed = race.match.speed
        val top = if (speed.top.isInfinite()) RunnerSpeed.NORMAL.top else speed.top
        return ((race.pace.speedAt(distance) - speed.start) / (top - speed.start)).toFloat().coerceAtMost(1f)
    }

    private fun react(happening: RunnerHappening) {
        when (happening) {
            is RunnerHappening.Pickup -> showPickup(happening.thing)
            is RunnerHappening.Crash -> showCrash(happening)
            is RunnerHappening.Slip -> showStumble(happening.userId)
            is RunnerHappening.Swing -> snails.find(happening.userId)?.onPush(happening.side.towards)
            is RunnerHappening.Push -> showPush(happening)
            is RunnerHappening.OwnMove -> clock.goOn()
            is RunnerHappening.SlimeThrown -> showThrow(happening.userId, happening.slime)
            is RunnerHappening.DuckedUnder -> showDuckedUnder(happening.bar)
            is RunnerHappening.CloseCall, is RunnerHappening.EdgeTouched, is RunnerHappening.ItemTaken, is RunnerHappening.Out -> Unit
        }
    }

    private fun showPickup(thing: RunnerObject) {
        if (thing.kind != ObjectKind.COIN) return things.take(thing)
        coins.take(thing)
        val snail = snails.find(input.followedId()) ?: return
        sparks.burst(COIN_GLINTS, snail.x, snail.y + TOUCH_HEIGHT, snail.z - GLINT_AHEAD, forwardSpeed = race.pace.speedAt(thing.at).toFloat())
    }

    /** Not in the middle of an own move, that would look as if the finger was not noticed. */
    private fun holdAtHit(millis: Int) {
        if (race.own?.isMoving(race.now) != true) clock.hold(millis)
    }

    private fun showStumble(userId: String) {
        val snail = snails.find(userId) ?: return
        snail.onStumble()
        burstStars(STUMBLE_STARS, snail.x, snail.y, snail.z)
        if (userId != input.followedId()) return
        camera.hit(side = 0, strength = 0.4f)
        holdAtHit(HOLD_AT_SLIP_MILLIS)
    }

    private fun showCrash(crash: RunnerHappening.Crash) {
        snails.find(crash.userId)?.let {
            it.onCrash(now, crash.isSaved)
            burstStars(CRASH_STARS, it.x, it.y, it.z)
        }
        if (crash.userId != input.followedId()) return
        camera.hit(side = 0, strength = if (crash.isSaved) 0.5f else 1f)
        holdAtHit(HOLD_AT_HIT_MILLIS)
        crash.thing?.let { things.knockAway(it, now) }
    }

    private fun showPush(push: RunnerHappening.Push) {
        val side = push.side.towards
        val from = snails.find(push.fromId)
        val to = push.toId?.let(snails::find) ?: return
        if (!push.isBlocked) to.onPushed(now, side)
        burstStars(PUSH_STARS, x = from?.let { (it.x + to.x) / 2 } ?: to.x, to.y, to.z)
        if (input.followedId() != push.fromId && input.followedId() != push.toId) return
        holdAtHit(HOLD_AT_HIT_MILLIS)
        camera.hit(side, strength = if (push.toId == input.followedId()) 0.8f else 0.35f)
        if (push.toId == input.followedId()) snails.onFollowedPushed(push.fromId, now)
    }

    /** Closely over the shell and right after that over the camera. */
    private fun showDuckedUnder(bar: RunnerObject) {
        things.openGate(bar)
        camera.shake(GATE_SHAKE)
        val snail = snails.find(input.followedId()) ?: return
        dust.burst(GATE_PUFFS, snail.x, snail.y + TOUCH_HEIGHT, snail.z, forwardSpeed = 0f)
    }

    /** An oncoming truck tears at the camera and at the dust. */
    private fun rushPast(aside: Float) {
        val snail = snails.find(input.followedId()) ?: return
        if (snail.isFlying || abs(aside) > LANE * TRAIN_FELT_WITHIN_LANES) return
        camera.shake(TRAIN_SHAKE)
        dust.burst(TRAIN_PUFFS, snail.x + aside / 2, snail.y + TOUCH_HEIGHT, snail.z, forwardSpeed = 0f)
    }

    private fun showThrow(userId: String, slime: RunnerObject) {
        val thrower = snails.find(userId) ?: return
        things.landAt(slime, now + THROW_MILLIS)
        slimeThrows.start(
            from = Point3(thrower.x, thrower.y + TOUCH_HEIGHT, thrower.z),
            to = Point3(input.track.middleOf(slime.lane), 0f, toWorldZ(slime.at)),
            now,
        )
    }

    private fun burstStars(count: Int, x: Float, y: Float, z: Float) =
        stars.burst(count, x, y + TOUCH_HEIGHT, z, forwardSpeed = race.pace.speedAt(-z.toDouble()).toFloat())

    /** At a landing all around the board, in a lane change behind the wheels. It stays back. */
    private fun raiseDust(snail: SnailFigure, speed: Float) {
        if (snail.hasSlammed) return camera.shake(SLAM_SHAKE)
        val puffs = (snail.landingSpeed * PUFFS_PER_LANDING_SPEED).toInt() + if (isTrailDue && abs(snail.sideSpeed) > DUSTY_SIDE_SPEED && !snail.isInAir) 1 else 0
        if (puffs > 0) dust.burst(puffs, snail.x, snail.groundY + 0.1f, snail.z + 0.4f, forwardSpeed = speed * DUST_CARRIED_ALONG)
    }

    /** A trail is equally dense, however many pictures there are in a second. */
    private fun waitForTrail(seconds: Float) {
        sinceTrail += seconds
        isTrailDue = sinceTrail >= TRAIL_PAUSE
        if (isTrailDue) sinceTrail = 0f
    }

    /** A ring around whoever dives onto the ground, and a trail behind every shell. */
    private fun showTuckedSnails(speed: Float) {
        snails.all.forEach { snail ->
            val y = snail.groundY + 0.1f
            if (snail.hasSlammed) dust.burstRing(SLAM_PUFFS, snail.x, y, snail.z, SLAM_RING_SPEED, forwardSpeed = speed)
            if (!isTrailDue || !snail.isTucked || snail.isInAir || snail.isInTheWay) return@forEach
            dust.burst(1, snail.x, y, snail.z + 0.7f, forwardSpeed = speed * DUST_CARRIED_ALONG)
            sparks.burst(SPARKS_IN_TRAIL, snail.x, y, snail.z + AXLE_AT, forwardSpeed = speed * DUST_CARRIED_ALONG)
        }
    }

    private fun showGroundWind(snail: SnailFigure, seconds: Float) {
        val strength = groundWindStrength.follow(if (snail.isTucked && !snail.isInAir) 1f else 0f, seconds)
        groundWind.show(strength, seconds, from = Point3(snail.x, snail.groundY, snail.z + WIND_ENDS_BEHIND))
    }
}

/** On the x axis. */
private val PushSide.towards: Int get() = if (this == PushSide.LEFT) -1 else 1
