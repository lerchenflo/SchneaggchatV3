package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.BLOCK_HEIGHT
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.ObjectKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.Run
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerHappening
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StageCamera
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StageShow

/** After a break, e.g. in the background, nothing should fly through the picture. */
private const val LONGEST_PICTURE_SECONDS = 0.1f
private const val BEND_ASIDE = 0.0007f
private const val BEND_DOWN = -0.0009f

/** The whole picture of the race: moves on the race itself and everything that is seen of it. */
internal class RunnerShow(stage: RunnerStage, private val input: RunnerWorldInput) : StageShow {
    private val race = input.race
    private val happenings = race.happenings.reader()

    private val ground = GroundView(stage)
    private val things = ThingsView(stage, race.pace)
    private val coins = CoinsView(stage)
    private val snails = SnailsView(stage, input)
    private val camera = ChaseCamera()

    private var lastNanos: Long? = null
    private var hazyCamera: StageCamera? = null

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
        val followed = input.followedId()?.let(race::find) ?: race.runs.firstOrNull() ?: return
        val distance = followed.distanceAt(race.now)
        ground.showAround(distance)
        if (followed.isRunning && followed.isProtected(race.now) && followed.heightAt(race.now) < BLOCK_HEIGHT) {
            things.clearWay(followed.body.laneAt(race.now), distance, race.now)
        }
        things.show(race.match.objects, distance, toWorldX(followed.xAt(race.now)), race.now)
        coins.show(race.match.objects, distance, race.now)
        snails.show(race, toWorldZ(distance), seconds)
        follow(followed, distance, seconds, camera)
    }

    private fun follow(run: Run, distance: Double, seconds: Float, view: StageCamera) = camera.follow(
        snailX = toWorldX(run.xAt(race.now)),
        height = run.heightAt(race.now).toFloat(),
        isInAir = run.body.isInAir(),
        z = toWorldZ(distance),
        speedShare = shareOfTopSpeed(distance),
        passedSeconds = seconds,
        camera = view,
    )

    /** From 0 at the start of the run to 1. */
    private fun shareOfTopSpeed(distance: Double): Float {
        val speed = race.match.speed
        return ((race.pace.speedAt(distance) - speed.start) / (speed.top - speed.start)).toFloat()
    }

    private fun react(happening: RunnerHappening) {
        when (happening) {
            is RunnerHappening.Pickup -> if (happening.thing.kind == ObjectKind.COIN) coins.take(happening.thing) else things.take(happening.thing)
            is RunnerHappening.Crash -> if (happening.userId == input.followedId()) {
                camera.shake(if (happening.isSaved) 0.5f else 1f)
                happening.thing?.let { things.knockAway(it, race.now) }
            }
            is RunnerHappening.Slip -> if (happening.userId == input.followedId()) camera.shake(0.4f)
            is RunnerHappening.Push -> if (happening.toId == input.followedId()) {
                camera.shake(0.7f)
                snails.onFollowedPushed(race.now)
            }
            is RunnerHappening.EdgeTouched, is RunnerHappening.ItemTaken, is RunnerHappening.Out, is RunnerHappening.SlimeThrown -> Unit
        }
    }
}
