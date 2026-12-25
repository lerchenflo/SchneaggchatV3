package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.PushSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.BLOCK_HEIGHT
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.ObjectKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerHappening
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StageCamera
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StageShow

/** After a break, e.g. in the background, nothing should fly through the picture. */
private const val LONGEST_PICTURE_SECONDS = 0.1f
private const val BEND_ASIDE = 0.0007f
private const val BEND_DOWN = -0.0009f

private const val HOLD_AT_HIT_MILLIS = 70
private const val HOLD_AT_SLIP_MILLIS = 30
private const val CRASH_STARS = 14
private const val PUSH_STARS = 9

/** Where two snails touch, over the ground. */
private const val TOUCH_HEIGHT = 0.8f

/** The whole picture of the race: moves on the race itself and everything that is seen of it. */
internal class RunnerShow(stage: RunnerStage, private val input: RunnerWorldInput) : StageShow {
    private val race = input.race
    private val happenings = race.happenings.reader()
    private val clock = HitClock()

    private val ground = GroundView(stage)
    private val things = ThingsView(stage, race.pace)
    private val coins = CoinsView(stage)
    private val snails = SnailsView(stage, input)
    private val stars = StarsView(stage)
    private val camera = ChaseCamera()

    private var lastNanos: Long? = null
    private var hazyCamera: StageCamera? = null

    /** Of the race, as it is shown. */
    private var now = race.now

    init {
        stage.light(WorldColors.day)
        stage.bend(BEND_ASIDE, BEND_DOWN)
    }

    override fun play(nanos: Long, camera: StageCamera) {
        val seconds = lastNanos?.let { ((nanos - it) / 1e9f).coerceIn(0f, LONGEST_PICTURE_SECONDS) } ?: 0f
        lastNanos = nanos
        if (camera !== hazyCamera) camera.haze(WorldColors.day)
        hazyCamera = camera

        race.advance(input.serverTimeAt(nanos))
        happenings.readNew(::react)
        now = clock.shownAt(race.now, seconds)
        val followed = input.followedId()?.let(race::find) ?: race.runs.firstOrNull() ?: return
        val distance = followed.distanceAt(now)
        ground.showAround(distance)
        if (followed.isRunning && followed.isProtected(now) && followed.heightAt(now) < BLOCK_HEIGHT) {
            things.clearWay(followed.body.laneAt(now), distance, now)
        }
        things.show(race.match.objects, distance, toWorldX(followed.xAt(now)), now)
        coins.show(race.match.objects, distance, now)
        snails.show(race, followed, now, seconds)
        stars.show(seconds)
        snails.find(followed.userId)?.let { this.camera.follow(it, shareOfTopSpeed(distance), seconds, camera) }
    }

    /** From 0 at the start of the run to 1. */
    private fun shareOfTopSpeed(distance: Double): Float {
        val speed = race.match.speed
        return ((race.pace.speedAt(distance) - speed.start) / (speed.top - speed.start)).toFloat()
    }

    private fun react(happening: RunnerHappening) {
        when (happening) {
            is RunnerHappening.Pickup -> if (happening.thing.kind == ObjectKind.COIN) coins.take(happening.thing) else things.take(happening.thing)
            is RunnerHappening.Crash -> showCrash(happening)
            is RunnerHappening.Slip -> if (happening.userId == input.followedId()) {
                camera.shake(0.4f)
                clock.hold(HOLD_AT_SLIP_MILLIS)
            }
            is RunnerHappening.Push -> showPush(happening)
            is RunnerHappening.EdgeTouched, is RunnerHappening.ItemTaken, is RunnerHappening.Out, is RunnerHappening.SlimeThrown -> Unit
        }
    }

    private fun showCrash(crash: RunnerHappening.Crash) {
        snails.find(crash.userId)?.let {
            it.onCrash(now, crash.isSaved)
            burstStars(CRASH_STARS, it.x, it.y, it.z)
        }
        if (crash.userId != input.followedId()) return
        camera.shake(if (crash.isSaved) 0.5f else 1f)
        clock.hold(HOLD_AT_HIT_MILLIS)
        crash.thing?.let { things.knockAway(it, now) }
    }

    private fun showPush(push: RunnerHappening.Push) {
        val side = if (push.side == PushSide.LEFT) -1 else 1
        val from = snails.find(push.fromId)?.also { it.onPush(side) }
        val to = push.toId?.let(snails::find) ?: return
        if (!push.isBlocked) to.onPushed(now, side)
        burstStars(PUSH_STARS, x = from?.let { (it.x + to.x) / 2 } ?: to.x, to.y, to.z)
        if (input.followedId() != push.fromId && input.followedId() != push.toId) return
        clock.hold(HOLD_AT_HIT_MILLIS)
        camera.shake(if (push.toId == input.followedId()) 0.7f else 0.3f)
        if (push.toId == input.followedId()) snails.onFollowedPushed(now)
    }

    private fun burstStars(count: Int, x: Float, y: Float, z: Float) = stars.burst(count, x, y + TOUCH_HEIGHT, z, forwardSpeed = race.pace.speedAt(-z.toDouble()).toFloat())
}
