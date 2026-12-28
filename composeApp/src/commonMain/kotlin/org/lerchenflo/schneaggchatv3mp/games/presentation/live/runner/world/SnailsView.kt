package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.PUSH_FARTHEST_BEHIND
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.PUSH_FARTHEST_BEHIND_IN_LANE
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.PushTarget
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.Run
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerRace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Follower
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.mix
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.shareBetween
import kotlin.math.abs
import kotlin.math.sin

/** Two in one lane this near to each other stand side by side. */
private const val SHARED_LANE_REACH = 1.9

/** Whoever was in the way of the camera is only shown again this much further ahead, else they would flicker. */
private const val COMES_BACK_METERS = 0.3f

/** From that far beside the followed snail nobody hides it any more. */
private const val HARDLY_ASIDE = 0.7f
private const val CLEARLY_ASIDE = 1.6f

/** From one snail to the next the arrow flies instead of jumping. */
private const val ARROW_SECONDS = 0.06f

/** All runners, each on their board with their picture on the shell. */
internal class SnailsView(private val stage: RunnerStage, private val input: RunnerWorldInput) {
    private val meshes = SnailMeshes(stage)
    private val target = stage.add(stage.mesh(arrowShape(WorldColors.target)), castsShadow = false)
    private val targetX = Follower(ARROW_SECONDS)
    private val targetY = Follower(ARROW_SECONDS)
    private val targetAhead = Follower(ARROW_SECONDS)
    private val followedMark = FollowedMark(stage)
    private val pusherMark = PusherMark(stage)
    private val snails = LinkedHashMap<String, SnailFigure>()

    /** Of runners who gave their place to somebody else. */
    private val freeSnails = ArrayDeque<SnailFigure>()

    fun find(userId: String?): SnailFigure? = snails[userId]

    val all: Collection<SnailFigure> get() = snails.values

    /** At [exactNow] of the race. The camera runs behind [followed]. With a [podium] only the best are left. */
    fun show(race: RunnerRace, followed: Run, podium: Podium?, exactNow: Double, seconds: Float) {
        val now = exactNow.toLong()
        freeWhoeverIsGone(race)
        race.runs.forEach { run ->
            val snail = snails.getOrPut(run.userId) { freeSnails.removeFirstOrNull() ?: newSnail(number = snails.size) }
            snail.showPicture(input.pictureOf(run.userId))
            val step = podium?.stepOf(run.userId)
            val ramp = if (podium == null) race.rampUnder(run, now) else null
            val isInTheWay = if (podium == null) isInTheWay(run, snail, followed, now) else step == null
            snail.show(run, exactNow, seconds, ramp, shareLane(run, race, now), isInTheWay, step)
        }
        val leading = find(followed.userId) ?: return
        followedMark.show(leading, followed.isRunning && podium == null, now)
        pusherMark.show(if (podium == null) now else Long.MAX_VALUE, ::find)
        showTarget(race.pushTarget.takeIf { podium == null }, now, leading.z, seconds)
    }

    /**
     * Afterwards the followed snail isn't where one last looked, and one wants to know who it was.
     * Keywords: pushed, pusher, mark, arrow
     */
    fun onFollowedPushed(byUserId: String, now: Long) {
        followedMark.onPushed(now)
        pusherMark.onPushed(byUserId, now)
    }

    private fun newSnail(number: Int): SnailFigure {
        val shell = stage.mesh(shellShape(WorldColors.shells[number % WorldColors.shells.size]))
        return SnailFigure(stage, input.track, meshes, shell)
    }

    private fun freeWhoeverIsGone(race: RunnerRace) {
        val left = snails.iterator()
        while (left.hasNext()) {
            val (userId, snail) = left.next()
            if (race.find(userId) != null) continue
            left.remove()
            snail.hide()
            freeSnails += snail
        }
    }

    /** Whoever is behind the followed snail runs right in front of the camera. */
    private fun isInTheWay(run: Run, snail: SnailFigure, followed: Run, now: Long): Boolean {
        val aside = abs(run.xAt(now) - followed.xAt(now)).toFloat()
        val asideShare = shareBetween(aside, HARDLY_ASIDE, CLEARLY_ASIDE)
        val startsBehind = mix(PUSH_FARTHEST_BEHIND_IN_LANE.toFloat(), PUSH_FARTHEST_BEHIND.toFloat(), asideShare)
        val behind = (followed.distanceAt(now) - run.distanceAt(now)).toFloat()
        return behind > startsBehind - (if (snail.isInTheWay) COMES_BACK_METERS else 0f)
    }

    /** Which place next to each other: 0 in the middle, 1 right of it, 2 left of it and so on. The own runner never moves aside. */
    private fun shareLane(run: Run, race: RunnerRace, now: Long): Int {
        if (!run.isRunning || run === race.own) return 0
        val distance = run.distanceAt(now)
        var place = 0
        var isBefore = true
        race.runs.forEach { other ->
            if (other === run) isBefore = false
            val isFirst = other === race.own || isBefore
            val isSamePlace = other !== run && other.isRunning && other.body.lane == run.body.lane && abs(other.distanceAt(now) - distance) < SHARED_LANE_REACH
            if (isFirst && isSamePlace) place++
        }
        return place
    }

    private fun showTarget(aimedAt: PushTarget?, now: Long, followedZ: Float, seconds: Float) {
        val aimed = aimedAt?.let { find(it.userId) }
        if (aimed == null) {
            target.isShown = false
            return
        }
        if (target.isShown) {
            targetX.follow(aimed.x, seconds)
            targetY.follow(aimed.y, seconds)
            targetAhead.follow(aimed.z - followedZ, seconds)
        } else {
            targetX.jumpTo(aimed.x)
            targetY.jumpTo(aimed.y)
            targetAhead.jumpTo(aimed.z - followedZ)
        }
        target.isShown = true
        val bounce = 0.12f * sin(now / 90f)
        target.moveTo(targetX.value, targetY.value + 2.15f + bounce, followedZ + targetAhead.value, turn = now / 400f)
    }
}
