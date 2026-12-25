package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import io.github.erkko68.filament.MaterialInstance
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.Run
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerRace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StageMesh
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StagePicture
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StageThing
import kotlin.math.abs
import kotlin.math.sin

private const val TUMBLE_SECONDS = 1.2f
private const val TUMBLE_UP = 8f
private const val GRAVITY = 18f
private const val TUMBLE_SPIN = 11f

/** Long enough to be seen, short enough to never lose the own snail. */
private const val BLINK_MILLIS = 170L
private const val BLINK_AWAY_MILLIS = 60L
private const val DUCKED_HEIGHT = 0.5f

/** Radians per meter and second to the side. */
private const val LEAN_PER_SPEED = 0.03f
private const val MOST_LEAN = 0.42f
private const val TURN_PER_SPEED = 0.028f
private const val PITCH_PER_SPEED = 0.045f

/** Two in one lane at the same place stand side by side, for the rules they are in the same one. */
private const val SHARED_LANE_REACH = 1.9
private const val SHARED_LANE_ASIDE = 0.68f
private const val SHARED_LANE_AHEAD = 0.5f

/** Whoever is this many meters behind the followed snail runs right in front of the camera, so they get smaller until they are gone. */
private const val STARTS_TO_SHRINK_BEHIND = 2.4f
private const val GONE_BEHIND = 3.6f

/** All runners, each on their board with their picture on the shell. */
internal class SnailsView(private val stage: RunnerStage, private val input: RunnerWorldInput) {
    private val boardMesh = stage.mesh(boardShape())
    private val disc = pictureDisc()
    private val discMesh = stage.pictureMesh(disc.shape, disc.pictureCorners)
    private val target = stage.add(stage.mesh(targetShape()), castsShadow = false)
    private val snails = LinkedHashMap<String, SnailFigure>()

    /** [followedZ]: where the snail is that the camera runs behind. */
    fun show(race: RunnerRace, followedZ: Float, seconds: Float) {
        race.runs.forEach { run ->
            val snail = snails.getOrPut(run.userId) { newSnail(run, number = snails.size) }
            snail.showPicture()
            snail.show(run, race.now, seconds, shareLane(run, race), followedZ)
        }
        showTarget(race)
    }

    private fun newSnail(run: Run, number: Int): SnailFigure {
        val mesh = stage.mesh(snailShape(WorldColors.shells[number % WorldColors.shells.size]))
        return SnailFigure(stage, boardMesh, mesh, discMesh, picture = { input.pictureOf(run.userId) })
    }

    /** Which place next to each other: 0 in the middle, 1 right of it, 2 left of it and so on. The own runner never moves aside. */
    private fun shareLane(run: Run, race: RunnerRace): Int {
        if (!run.isRunning || run === race.own) return 0
        val distance = run.distanceAt(race.now)
        var place = 0
        var isBefore = true
        race.runs.forEach { other ->
            if (other === run) isBefore = false
            val isFirst = other === race.own || isBefore
            val isSamePlace = other !== run && other.isRunning && other.body.lane == run.body.lane && abs(other.distanceAt(race.now) - distance) < SHARED_LANE_REACH
            if (isFirst && isSamePlace) place++
        }
        return place
    }

    private fun showTarget(race: RunnerRace) {
        val aimed = race.pushTarget()?.let { snails[it.userId] }
        target.isShown = aimed != null
        if (aimed == null) return
        val bounce = 0.12f * sin(race.now / 90f)
        target.moveTo(aimed.x, aimed.y + 2.15f + bounce, aimed.z, turn = race.now / 400f)
    }
}

/** One runner. It only shows, everything that counts is in the [Run]. */
internal class SnailFigure(
    private val stage: RunnerStage,
    boardMesh: StageMesh,
    snailMesh: StageMesh,
    private val discMesh: StageMesh,
    private val picture: () -> StagePicture?,
) {
    private val board = stage.add(boardMesh)
    private val snail = stage.add(snailMesh).also { it.attachTo(board) }
    private var disc: StageThing? = null
    private var picturePaint: MaterialInstance? = null
    private var shownPicture: StagePicture? = null

    private val lean = Follower(seconds = 0.05f)
    private val climb = Follower(seconds = 0.05f)
    private val tallness = Follower(seconds = 0.045f, start = 1f)
    private val aside = Follower(seconds = 0.12f)
    private val ahead = Follower(seconds = 0.12f)
    private var lastX: Float? = null
    private var lastY = 0f

    var x = 0f
        private set
    var y = 0f
        private set
    var z = 0f
        private set

    /** The first one is often only a placeholder. */
    fun showPicture() {
        val loaded = picture() ?: return
        if (loaded === shownPicture) return
        shownPicture = loaded
        picturePaint?.let { stage.changePicture(it, loaded) } ?: addDisc(loaded)
    }

    private fun addDisc(picture: StagePicture) {
        val paint = stage.createPicturePaint(picture).also { picturePaint = it }
        disc = stage.add(discMesh, paint).also {
            it.attachTo(snail)
            it.moveTo(PicturePlace.x, PicturePlace.y, PicturePlace.z, pitch = PICTURE_PITCH)
        }
    }

    /** [lanePlace]: how many others already stand at the same place. */
    fun show(run: Run, now: Long, seconds: Float, lanePlace: Int, followedZ: Float) {
        val side = if (lanePlace % 2 == 1) 1 else -1
        val row = (lanePlace + 1) / 2
        x = toWorldX(run.xAt(now)) + aside.follow(side * row * SHARED_LANE_ASIDE, seconds)
        y = run.heightAt(now).toFloat()
        z = toWorldZ(run.distanceAt(now)) - ahead.follow(row * SHARED_LANE_AHEAD, seconds)
        val outAt = run.outAt
        val size = 1f - shareBetween(z - followedZ, STARTS_TO_SHRINK_BEHIND, GONE_BEHIND)
        if (outAt == null) roll(run, now, seconds, size) else tumble((now - outAt) / 1000f, size)
        lastX = x
        lastY = y
    }

    private fun roll(run: Run, now: Long, seconds: Float, size: Float) {
        val sideways = if (seconds > 0f) (x - (lastX ?: x)) / seconds else 0f
        val upwards = if (seconds > 0f) (y - lastY) / seconds else 0f
        val leaning = lean.follow(sideways, seconds)
        val rising = if (run.body.isInAir()) climb.follow(upwards, seconds) else climb.follow(0f, seconds)
        board.moveTo(
            x, y, z,
            turn = -leaning * TURN_PER_SPEED,
            pitch = rising * PITCH_PER_SPEED,
            roll = (-leaning * LEAN_PER_SPEED).coerceIn(-MOST_LEAN, MOST_LEAN),
            scaleX = size,
        )
        val isDucking = now >= 0 && run.body.isDucking(now)
        val tall = tallness.follow(if (isDucking) DUCKED_HEIGHT else 1f, seconds)
        snail.moveTo(0f, BOARD_TOP, 0f, scaleX = 1f + (1f - tall) * 0.3f, scaleY = tall)
        val isBlinkedAway = run.isProtected(now) && now.mod(BLINK_MILLIS) < BLINK_AWAY_MILLIS
        setShown(isBoardShown = size > 0f, isSnailShown = size > 0f && !isBlinkedAway)
    }

    /** Off the track for good. */
    private fun tumble(seconds: Float, size: Float) {
        val isStillSeen = seconds < TUMBLE_SECONDS && size > 0f
        setShown(isBoardShown = isStillSeen, isSnailShown = isStillSeen)
        if (!isStillSeen) return
        board.moveTo(
            x, y + TUMBLE_UP * seconds - GRAVITY / 2 * seconds * seconds, z,
            pitch = -TUMBLE_SPIN * seconds,
            roll = TUMBLE_SPIN / 3 * seconds,
            scaleX = size,
        )
    }

    private fun setShown(isBoardShown: Boolean, isSnailShown: Boolean) {
        board.isShown = isBoardShown
        snail.isShown = isSnailShown
        disc?.isShown = isSnailShown
    }
}
