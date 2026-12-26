package org.lerchenflo.schneaggchatv3mp.games.domain.live.elements

import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsBoxPlace
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsPlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsSample
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsStage
import kotlin.math.abs
import kotlin.math.exp

/** Whoever comes back from the background goes on from now instead of catching up. */
private const val MOST_STEPS_AT_ONCE = 60L

/** A mover's news are late by the way through the net. It makes up for that this fast instead of jumping. */
private const val MOVER_CATCH_UP_MILLIS = 120.0

/** So long the last push of somebody else counts, then the box falls and stands by itself here too. */
private const val BOX_FOLLOW_MILLIS = 350L
private const val BOX_APPROACH = 0.15

private const val RESPAWN_MILLIS = 1_000L
private const val MOST_HAPPENINGS = 32

/** A moment worth showing. */
sealed interface ElementsHappening {
    data class GemTaken(val gem: Int, val userId: String) : ElementsHappening
    data class Died(val userId: String, val x: Double, val y: Double) : ElementsHappening
}

/**
 * One start of a level as it runs on this device: the own figure moves at once and the server hears of it through [send],
 * the others are shown a moment late. Everything is moved on by [advance], with every picture.
 */
class ElementsPlay(match: ElementsMatch, stage: ElementsStage, private val ownUserId: String, private val send: (ElementsMove) -> Unit) {
    private class LateRun(val run: ElementsRun, val seenAt: Double, val lateBy: Double)

    /** Only its players can change, when somebody takes over a seat. */
    var stage = stage
        private set
    val level: ElementsLevel get() = stage.level
    val world = ElementsWorld(level, stage.startsAt.toDouble())
    val own: OwnElementsFigure? = stage.ownTeam.find { it.userId == ownUserId }?.let { OwnElementsFigure(it, stage, world, send) }

    private var match = match
    private val others = OtherElementsFigures(stage, world)
    private val lateRuns = arrayOfNulls<LateRun>(level.movers.size)
    private val happenings = ArrayDeque<ElementsHappening>()

    // Made once, a step comes 120 times a second
    private val isGemFree: (Int) -> Boolean = { !isGemTaken(it) }
    private val tellHappening: (ElementsHappening) -> Unit = ::happen

    /** Since [ElementsStage.startsAt]. */
    private var steps = 0L

    /** What the own player wants right now. */
    var input = ElementsInput()
        set(value) {
            if (value.isJumpPressed && !field.isJumpPressed) isJumpWaiting = true
            field = value
        }

    /** A tap may be over before the next step, it is a jump all the same. */
    private var isJumpWaiting = false

    /** How far [advance] has come, on the server's clock. */
    var now = stage.startsAt
        private set

    /** From the last step to the next one, for a picture in between. */
    var stepShare = 0.0
        private set

    val isRunning: Boolean get() = steps > 0 && match.stageEnd == null && match.end == null
    val activeSwitchIds: Set<String> get() = match.activeSwitchIds
    val stoneIds: Set<String> get() = match.stoneIds

    init {
        putBoxes(match.boxes)
        match.samples[ownUserId]?.lastOrNull()?.let { own?.continueAt(it) }
        startRuns(match)
        turnFans(match)
    }

    /** False when the level starts again, another one does, or the own user has only now got a seat. */
    fun isStillOf(next: ElementsStage): Boolean {
        val isSameStart = next.epoch == stage.epoch && next.startsAt == stage.startsAt
        return isSameStart && next.ownTeam.find { it.userId == ownUserId } == own?.player
    }

    /** Only news of the same start of the level. */
    fun follow(next: ElementsMatch) {
        val before = match
        match = next
        stage = next.stage ?: stage
        if (next.runs !== before.runs) startRuns(next, known = before)
        if (next.activeSwitchIds !== before.activeSwitchIds) turnFans(next)
        if (next.boxes !== before.boxes) putBoxes(next.boxes)
        (next.takenGems - before.takenGems.keys).filterValues { it != ownUserId }.forEach { (gem, userId) -> happen(ElementsHappening.GemTaken(gem, userId)) }
        next.lastDeath?.takeIf { it != before.lastDeath && it.userId != ownUserId }?.let { happen(ElementsHappening.Died(it.userId, it.x, it.y)) }
    }

    fun isGemTaken(gem: Int): Boolean = gem in match.takenGems || own?.hasTaken(gem) == true

    /** Rivals are only somewhere in this level while they play it too. */
    fun isSomewhere(player: ElementsPlayer): Boolean = player.team == stage.team || match.samples[player.userId] != null && !isThroughLevel(player.team)

    private fun isThroughLevel(team: Int): Boolean = match.progress.any { it.team == team && it.number >= stage.number }

    /** The server didn't agree with a gem. */
    fun giveGemsBack() = own?.giveGemsBack(isGemKnown = { it in match.takenGems })

    /** After a lost connection: what the server may never have heard. */
    fun tellAgain() = own?.tellAgain(isGemKnown = { it in match.takenGems })

    fun poseOf(player: ElementsPlayer, now: Long, pose: ElementsPose) {
        val figure = own.takeIf { player.userId == ownUserId }
        if (figure != null) figure.show(pose, stepShare) else others.show(player, match.samples[player.userId].orEmpty(), now, pose)
        val isDead = figure?.isDead ?: (match.lastDeath?.userId == player.userId && now - (match.lastDeath?.at ?: 0) < RESPAWN_MILLIS)
        pose.isVisible = !isDead
    }

    fun readHappenings(show: (ElementsHappening) -> Unit) {
        while (happenings.isNotEmpty()) show(happenings.removeFirst())
    }

    /** [now] on the server's clock. */
    fun advance(now: Long) {
        this.now = maxOf(this.now, now)
        val passed = (now - stage.startsAt) / ELEMENTS_STEP_MILLIS
        if (passed < 0) return
        val wanted = passed.toLong()
        steps = maxOf(steps, wanted - MOST_STEPS_AT_ONCE)
        while (steps < wanted) {
            steps++
            step(stage.startsAt + steps * ELEMENTS_STEP_MILLIS)
        }
        stepShare = (passed - steps).coerceIn(0.0, 1.0)
    }

    private fun step(at: Double) {
        catchUpRuns(at)
        world.moveMachines(at)
        for (index in world.boxes.indices) moveBox(world.boxes[index], at.toLong())
        own?.step(at.toLong(), if (isRunning) nextInput() else ElementsInput(), isGemFree = isGemFree, happen = tellHappening)
    }

    private fun nextInput(): ElementsInput {
        val isShortTap = isJumpWaiting && !input.isJumpPressed
        isJumpWaiting = false
        return if (isShortTap) input.copy(isJumpPressed = true) else input
    }

    private fun happen(happening: ElementsHappening) {
        happenings.addLast(happening)
        if (happenings.size > MOST_HAPPENINGS) happenings.removeFirst()
    }

    // ── Machines ──

    private fun startRuns(next: ElementsMatch, known: ElementsMatch? = null) = level.movers.forEachIndexed { index, mover ->
        val run = next.runs[mover.id] ?: return@forEachIndexed
        if (known?.runs?.get(mover.id) == run) return@forEachIndexed
        val now = stage.startsAt + steps * ELEMENTS_STEP_MILLIS
        val lateBy = if (known == null) 0.0 else maxOf(now - run.startedAt, 0.0)
        lateRuns[index] = LateRun(run, seenAt = now, lateBy = lateBy)
        world.start(index, run.copy(startedAt = run.startedAt + lateBy))
    }

    private fun catchUpRuns(at: Double) {
        for (index in lateRuns.indices) {
            val late = lateRuns[index] ?: continue
            val stillLateBy = late.lateBy * exp(-(at - late.seenAt) / MOVER_CATCH_UP_MILLIS)
            world.start(index, late.run.copy(startedAt = late.run.startedAt + stillLateBy))
            if (stillLateBy < 1) lateRuns[index] = null
        }
    }

    private fun turnFans(next: ElementsMatch) = level.fans.forEachIndexed { index, fan -> world.turnFan(index, fan.trigger.isOn(next.activeSwitchIds)) }

    // ── Boxes ──

    /** While the connection was gone, others may have pushed them. */
    private fun putBoxes(places: List<ElementsBoxPlace>) = places.forEach { place ->
        world.boxes.find { it.start.id == place.id }?.takeUnless { own?.isPushing(it) == true }?.moveTo(place.x, place.y)
    }

    private fun moveBox(box: ElementsBox, at: Long) {
        val pushed = lastPushOfOthers(box.start.id, at)
        if (pushed?.box == null || pushed.at < (own?.touchedAt(box) ?: 0)) {
            box.step(world)
            return
        }
        val target = pushed.box
        box.moveTo(box.body.x + (target.x - box.body.x) * BOX_APPROACH, box.body.y + (target.y - box.body.y) * BOX_APPROACH)
    }

    private fun lastPushOfOthers(boxId: String, at: Long): ElementsSample? {
        var last: ElementsSample? = null
        for (player in stage.players) {
            if (player.team != stage.team || player.userId == ownUserId) continue
            val sample = match.samples[player.userId]?.lastOrNull() ?: continue
            if (sample.box?.id == boxId && at - sample.at < BOX_FOLLOW_MILLIS && sample.at > (last?.at ?: 0)) last = sample
        }
        return last
    }
}

/** How a figure looks at a moment; the same one is filled again for every picture. */
class ElementsPose {
    var x = 0.0
    var y = 0.0
    var speedX = 0.0
    var speedY = 0.0
    var isGrounded = true
    var isVisible = true
}

/** The own figure: what it does counts at once, and goes to the server from here. */
class OwnElementsFigure(
    val player: ElementsPlayer,
    private val stage: ElementsStage,
    private val world: ElementsWorld,
    private val send: (ElementsMove) -> Unit,
) {
    private val figure = ElementsFigure(player.element)
    private val body = figure.body
    private val level = stage.level
    private val takenGems = mutableSetOf<Int>()

    private var lastX = 0.0
    private var lastY = 0.0
    private var diedAt: Long? = null
    private var lastPool: ElementsPool? = null
    private var now = 0L
    private var noGemsUntil = 0L
    private var isInDoor = false

    private var pushedBox: ElementsBox? = null
    private var pushedAt = 0L

    private var lastSent: ElementsSample? = null

    val isDead: Boolean get() = diedAt != null

    init {
        toStart()
    }

    fun hasTaken(gem: Int): Boolean = gem in takenGems

    fun touchedAt(box: ElementsBox): Long = if (box === pushedBox) pushedAt else 0

    /** Or it is still falling from the last push. */
    fun isPushing(box: ElementsBox): Boolean = box === pushedBox && now - pushedAt < BOX_TOLD_MILLIS

    internal fun continueAt(sample: ElementsSample) = placeAt(sample.x, sample.y)

    internal fun giveGemsBack(isGemKnown: (Int) -> Boolean) {
        takenGems.retainAll(isGemKnown)
        noGemsUntil = now + GEM_PAUSE_MILLIS
    }

    internal fun tellAgain(isGemKnown: (Int) -> Boolean) {
        val dead = diedAt
        if (dead != null && !stage.isRespawning) lastPool?.let { send(ElementsMove.Die(stage.epoch, dead, it.name)) }
        takenGems.filterNot(isGemKnown).forEach { send(ElementsMove.TakeGem(stage.epoch, it)) }
        send(ElementsMove.AtDoor(stage.epoch, isInDoor))
    }

    private fun toStart() {
        val start = level.starts.find { it.element == player.element } ?: return
        placeAt(start.x, start.y)
    }

    private fun placeAt(x: Double, y: Double) {
        figure.placeAt(x, y)
        lastX = x
        lastY = y
    }

    internal fun show(pose: ElementsPose, stepShare: Double) {
        pose.x = lastX + (body.x - lastX) * stepShare
        pose.y = lastY + (body.y - lastY) * stepShare
        pose.speedX = body.speedX
        pose.speedY = body.speedY
        pose.isGrounded = body.isGrounded
    }

    internal fun step(at: Long, input: ElementsInput, isGemFree: (Int) -> Boolean, happen: (ElementsHappening) -> Unit) {
        now = at
        val dead = diedAt
        if (dead != null) {
            if (!stage.isRespawning || at - dead < RESPAWN_MILLIS) return
            diedAt = null
            toStart()
        }
        lastX = body.x
        lastY = body.y
        figure.step(world, input)
        notePush(at, input)
        turnLevers(at)
        if (at >= noGemsUntil) takeGems(isGemFree, happen)
        noticeDoor()
        tellPlace(at)
        figure.deadlyPool(level)?.let { die(at, it, happen) }
    }

    private fun die(at: Long, pool: ElementsPool, happen: (ElementsHappening) -> Unit) {
        diedAt = at
        lastPool = pool
        send(ElementsMove.Die(stage.epoch, at, pool.name))
        happen(ElementsHappening.Died(player.userId, body.x, body.y))
    }

    private fun notePush(at: Long, input: ElementsInput) {
        val box = body.stoppedBy?.let(world::boxOf) ?: return
        if (input.direction == 0) return
        pushedBox = box
        pushedAt = at
    }

    private fun turnLevers(at: Long) {
        for (lever in level.levers) lever.turnedBy(lastX, body.x, body.y)?.let { send(ElementsMove.TurnLever(stage.epoch, lever.id, at, it)) }
    }

    private fun takeGems(isGemFree: (Int) -> Boolean, happen: (ElementsHappening) -> Unit) {
        for (index in level.gems.indices) {
            val gem = level.gems[index]
            val isForMe = gem.element == null || gem.element == player.element
            if (!isForMe || !gem.isGemTouchedBy(body.x, body.y) || !isGemFree(index)) continue
            takenGems += index
            send(ElementsMove.TakeGem(stage.epoch, index))
            happen(ElementsHappening.GemTaken(index, player.userId))
        }
    }

    private fun noticeDoor() {
        val isInside = level.doors.any { it.isDoorOf(player.element, body.x, body.y) }
        if (isInside == isInDoor) return
        isInDoor = isInside
        send(ElementsMove.AtDoor(stage.epoch, isInside))
    }

    // ── What the others see ──

    private fun tellPlace(at: Long) {
        val last = lastSent
        val sinceLast = if (last == null) IDLE_INTERVAL_MILLIS else at - last.at
        val isDue = last == null || sinceLast >= IDLE_INTERVAL_MILLIS || sinceLast >= MOVE_INTERVAL_MILLIS && hasMoved(last) || sinceLast >= TURN_INTERVAL_MILLIS && hasTurned(last)
        if (!isDue) return
        val sample = sampleAt(at)
        lastSent = sample
        send(ElementsMove.Move(stage.epoch, sample))
    }

    private fun hasTurned(last: ElementsSample): Boolean = last.isGrounded != body.isGrounded || directionOf(last.speedX) != directionOf(body.speedX)

    private fun hasMoved(last: ElementsSample): Boolean =
        abs(last.x - body.x) > STILL || abs(last.y - body.y) > STILL || abs(last.speedX - body.speedX) > STILL_SPEED || boxToTell() != last.box

    private fun directionOf(speed: Double): Int = if (speed > STILL_SPEED) 1 else if (speed < -STILL_SPEED) -1 else 0

    private fun boxToTell(): ElementsBoxPlace? =
        pushedBox?.takeIf(::isPushing)?.let { ElementsBoxPlace(it.start.id, it.body.x, it.body.y) }

    private fun sampleAt(at: Long) = ElementsSample(
        at = at,
        x = body.x,
        y = body.y,
        speedX = body.speedX,
        speedY = body.speedY,
        isGrounded = body.isGrounded,
        liftId = body.support?.let { support -> level.movers.indices.find { world.solidOf(it) === support } }?.let { level.movers[it].id },
        box = boxToTell(),
    )

    private companion object {
        const val MOVE_INTERVAL_MILLIS = 66L
        const val IDLE_INTERVAL_MILLIS = 1_000L

        /** The server hangs up on who sends more than 30 a second for a while. */
        const val TURN_INTERVAL_MILLIS = 45L
        const val STILL = 0.02

        /** Who walks against a wall gets a little speed and loses it again with every step. */
        const val STILL_SPEED = 1.0

        /** Else a refused gem would be asked for again with every step. */
        const val GEM_PAUSE_MILLIS = 700L

        /** A box that was pushed over an edge is still falling. */
        const val BOX_TOLD_MILLIS = 1_500L
    }
}

/** The figures of the others, a moment late, so that news which take a bit longer are still there in time. */
internal class OtherElementsFigures(private val stage: ElementsStage, private val world: ElementsWorld) {

    fun show(player: ElementsPlayer, samples: List<ElementsSample>, now: Long, pose: ElementsPose) {
        val start = stage.level.starts.find { it.element == player.element }
        if (samples.isEmpty()) {
            pose.showAt(x = start?.x ?: 0.0, y = start?.y ?: 0.0)
            return
        }
        val shownAt = now - LATE_MILLIS
        val next = samples.firstOrNull { it.at > shownAt }
        val before = samples.lastOrNull { it.at <= shownAt } ?: samples.first()
        if (next == null || next === before) showAlone(before, shownAt, now, pose) else showBetween(before, next, shownAt, now, pose)
    }

    private fun ElementsPose.showAt(x: Double, y: Double) {
        this.x = x
        this.y = y
        speedX = 0.0
        speedY = 0.0
        isGrounded = true
    }

    private fun showAlone(sample: ElementsSample, shownAt: Long, now: Long, pose: ElementsPose) {
        val seconds = (shownAt - sample.at).coerceIn(0, MOST_GUESSED_MILLIS) / 1000.0
        pose.x = sample.x + shiftX(sample, now) + sample.speedX * seconds
        pose.y = sample.y + shiftY(sample, now) + if (sample.isGrounded) 0.0 else sample.speedY * seconds
        pose.speedX = sample.speedX
        pose.speedY = sample.speedY
        pose.isGrounded = sample.isGrounded
    }

    private fun showBetween(before: ElementsSample, next: ElementsSample, shownAt: Long, now: Long, pose: ElementsPose) {
        val share = ((shownAt - before.at).toDouble() / (next.at - before.at)).coerceIn(0.0, 1.0)
        val x = before.x + shiftX(before, now)
        val y = before.y + shiftY(before, now)
        pose.x = x + (next.x + shiftX(next, now) - x) * share
        pose.y = y + (next.y + shiftY(next, now) - y) * share
        pose.speedX = before.speedX + (next.speedX - before.speedX) * share
        pose.speedY = before.speedY + (next.speedY - before.speedY) * share
        pose.isGrounded = before.isGrounded
    }

    /** Whoever stands on a lift is shown on it where it is now, not where it was. */
    private fun shiftX(sample: ElementsSample, now: Long): Double = liftWay(sample, now) { it.wayX }

    private fun shiftY(sample: ElementsSample, now: Long): Double = liftWay(sample, now) { it.wayY }

    private inline fun liftWay(sample: ElementsSample, now: Long, wayOf: (ElementsMover) -> Double): Double {
        if (sample.liftId == null) return 0.0
        val index = stage.level.movers.indexOfFirst { it.id == sample.liftId }
        if (index < 0) return 0.0
        return wayOf(stage.level.movers[index]) * (world.shareAt(index, now.toDouble()) - world.shareAt(index, sample.at.toDouble()))
    }

    private companion object {
        const val LATE_MILLIS = 100L
        const val MOST_GUESSED_MILLIS = 150L
    }
}
