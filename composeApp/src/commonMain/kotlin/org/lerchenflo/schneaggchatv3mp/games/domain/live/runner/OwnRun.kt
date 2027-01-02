package org.lerchenflo.schneaggchatv3mp.games.domain.live.runner

import org.lerchenflo.schneaggchatv3mp.games.domain.live.PushSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerEvent
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerStatus
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerStep
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerStepKind
import kotlin.math.abs

/** Pressed this shortly before the landing, a jump is still meant: it is done as soon as the ground is there. */
private const val EARLY_JUMP_MILLIS = 260L
private const val COINS_EVERY_MILLIS = 250L

/** More is no steering any more, and the server hangs up on somebody who sends too much. */
private const val MOST_STEPS = 10
private const val MOST_STEPS_WITHIN_MILLIS = 500L

/** Who moves only this shortly before an obstacle hardly made it. */
private const val CLOSE_CALL_MILLIS = 200L
private const val OWN_MOVE_MILLIS = 250L
internal val Obstacles = setOf(ObjectKind.BLOCK, ObjectKind.LOW, ObjectKind.HIGH)

/**
 * The own run is decided on this phone: inputs, crashes and coins count at once and are then told to the server
 * with [send]. Only what others do to the runner comes from there.
 */
class OwnRun(
    status: RunnerStatus,
    startsAt: Long,
    private val pace: RunnerPace,
    private val lanes: Int,
    now: Long,
    grounds: List<RunnerObject>,
    private var epoch: Int,
    private val send: (RunnerMove) -> Unit,
    private val tell: (RunnerHappening) -> Unit,
) : Run(status, startsAt) {

    override val body = status.toBody(pace, lanes, startsAt, now, grounds)

    private val ownCoins = OwnCoins(counted = status.coins)
    val coins: Int get() = ownCoins.count
    private var coinsToldAt = now

    var pushReadyAt = 0L
        private set

    private var stepNumber = status.lastStep?.number ?: 0
    private val lastStepsAt = ArrayDeque<Long>()
    private var earlyJumpAt: Long? = null

    /** The last move, and out of which lane or over what in it. */
    private var movedAt = 0L
    private var movedInLane = body.lane

    /** By their ids, as they were the last time. */
    private var obstaclesAhead: Set<Int> = emptySet()

    /** What the server will confirm, it is already done here. */
    private val toldCrashes = HashSet<Int>()
    private val toldSlips = HashSet<Int>()

    /** Until when the shield would have lasted that is used up, but not yet for the server. */
    private var usedShieldUntil = 0L

    override fun isShielded(now: Long): Boolean = super.isShielded(now) && status.shieldUntil != usedShieldUntil

    // ── Inputs ──

    fun changeLane(side: Int, now: Long) {
        val lane = body.lane + side
        if (lane !in 0 until lanes) return tell(RunnerHappening.EdgeTouched(side))
        if (isTooHasty(now)) return
        rememberMove(now)
        body.changeLane(now, lane, isSlow = isSlow(now))
        step(RunnerStepKind.LANE, now)
    }

    fun jump(now: Long) {
        if (body.isInAir()) {
            earlyJumpAt = now
            return
        }
        rememberMove(now)
        body.jump(now, isHigh = jumpsHigh(now))
        step(RunnerStepKind.JUMP, now)
    }

    fun duck(now: Long) {
        if (body.isFlying() || isTooHasty(now)) return
        earlyJumpAt = null
        rememberMove(now)
        body.duck(now)
        step(RunnerStepKind.DUCK, now)
    }

    /** The last thing the finger told is still under way. */
    fun isMoving(now: Long): Boolean = now - movedAt < OWN_MOVE_MILLIS

    private fun rememberMove(now: Long) {
        movedAt = now
        movedInLane = body.laneAt(now)
    }

    private fun isTooHasty(now: Long): Boolean = lastStepsAt.size == MOST_STEPS && now - lastStepsAt.first() < MOST_STEPS_WITHIN_MILLIS

    private fun step(kind: RunnerStepKind, now: Long) {
        if (lastStepsAt.size == MOST_STEPS) lastStepsAt.removeFirst()
        lastStepsAt += now
        tell(RunnerHappening.OwnMove(kind))
        send(RunnerMove.Step(epoch, RunnerStep(++stepNumber, startsAt + now, kind, body.lane)))
    }

    fun canPush(now: Long): Boolean = isRunning && !body.isFlying() && now >= pushReadyAt

    fun push(side: PushSide, targetId: String?, now: Long) {
        if (!canPush(now)) return
        pushReadyAt = now + PUSH_PAUSE_MS
        tell(RunnerHappening.Swing(userId, side))
        send(RunnerMove.Push(side, startsAt + now, targetId))
    }

    fun throwSlime(now: Long) {
        if (isRunning && status.held == RunnerItem.SLIME) send(RunnerMove.ThrowSlime(startsAt + now))
    }

    // ── Running ──

    fun advance(now: Long, things: List<RunnerObject>) {
        val wasInAir = body.isInAir()
        body.advance(now, things, hasMagnet = hasMagnet(now)).forEach(::meet)
        if (wasInAir && !body.isInAir()) land(now)
        tellPassedObstacles(now, things)
        ownCoins.follow(status.coins, now)
        if (now - coinsToldAt >= COINS_EVERY_MILLIS) tellCoins(now)
    }

    /** The match is over: the runner goes on, but nothing counts any more. */
    fun coast(now: Long, grounds: List<RunnerObject>) {
        body.advance(now, grounds, isJudged = false)
    }

    private fun land(now: Long) {
        val isJumpMeant = earlyJumpAt?.let { now - it <= EARLY_JUMP_MILLIS } == true
        earlyJumpAt = null
        if (isJumpMeant) jump(now)
    }

    private fun tellPassedObstacles(now: Long, things: List<RunnerObject>) {
        val here = distanceAt(now)
        val (ahead, behind) = things.filter { it.kind in Obstacles }.partition { it.placeAt(now, pace) > here }
        behind.filter { it.id in obstaclesAhead }.forEach { passed ->
            if (passed.kind == ObjectKind.HIGH && passed.lane == body.laneAt(now) && body.isDucking(now)) tell(RunnerHappening.DuckedUnder(passed))
            if (isCloseCall(passed, now)) tell(RunnerHappening.CloseCall(passed))
        }
        obstaclesAhead = ahead.mapTo(HashSet()) { it.id }
    }

    private fun isCloseCall(passed: RunnerObject, now: Long): Boolean =
        passed.lane == movedInLane && now - movedAt <= CLOSE_CALL_MILLIS && !isProtected(now) && body.lagAt(now) == 0.0

    private fun meet(contact: Contact) {
        val thing = contact.what
        when (contact.kind) {
            ContactKind.CRASH -> if (!isProtected(contact.at)) crash(contact.at, thing)
            ContactKind.BUMP, ContactKind.SLIP -> slip(contact.at, thing)
            ContactKind.PICKUP -> pickUp(thing)
        }
    }

    /**
     * The coins go out first: once the runner is out, no more are counted.
     * Keywords: crash, obstacle, out, shield, coins, send
     */
    private fun crash(at: Long, thing: RunnerObject) {
        tellCoins(at)
        val isSaved = isShielded(at)
        toldCrashes += thing.id
        send(RunnerMove.Crash(epoch, startsAt + at, thing.id))
        takeCrash(at, thing, isSaved)
    }

    private fun takeCrash(at: Long, thing: RunnerObject?, isSaved: Boolean) {
        protectedFrom = at
        if (isSaved) usedShieldUntil = status.shieldUntil else body.stumble(at)
        tell(RunnerHappening.Crash(userId, thing, isSaved))
    }

    private fun slip(at: Long, thing: RunnerObject) {
        toldSlips += thing.id
        send(RunnerMove.Slip(epoch, startsAt + at, thing.id))
        takeSlip(at, thing)
    }

    private fun takeSlip(at: Long, thing: RunnerObject?) {
        body.stumble(at)
        if (thing?.kind == ObjectKind.SLIME) slowUntil = at + SLOW_MS
        tell(RunnerHappening.Slip(userId, thing))
    }

    private fun pickUp(thing: RunnerObject) {
        if (thing.kind == ObjectKind.COIN) {
            ownCoins.add(thing.id)
        } else {
            send(RunnerMove.TakeItem(thing.id))
        }
        tell(RunnerHappening.Pickup(thing))
    }

    /**
     * Sends the coins that were collected since the last time, if there are any.
     * Keywords: coins, collect, send, report, points
     */
    private fun tellCoins(now: Long) {
        if (!ownCoins.hasUntold) return
        coinsToldAt = now
        send(RunnerMove.CollectCoins(ownCoins.tell(now)))
    }

    /** There was no connection. Coins are told again, everything else is too old by then. */
    internal fun onLost(move: RunnerMove) {
        if (move is RunnerMove.CollectCoins) ownCoins.onLost(move.coinIds)
    }

    // ── From the server ──

    internal fun onCrash(event: RunnerEvent.Crashed, thing: RunnerObject?) {
        epoch = event.epoch
        val at = event.at - startsAt
        if (event.isOut) outAt = at
        if (event.thingId != null && toldCrashes.remove(event.thingId)) return
        if (thing?.kind == ObjectKind.PLATFORM) body.putOnPlatform()
        takeCrash(at, thing, event.isSaved)
    }

    internal fun onSlip(event: RunnerEvent.Slipped, thing: RunnerObject?) {
        if (toldSlips.remove(event.thingId)) return
        val at = event.at - startsAt
        if (event.lane != body.lane) body.changeLane(at, event.lane)
        takeSlip(at, thing)
    }

    internal fun onPush(event: RunnerEvent.Pushed, now: Long) {
        val at = event.at - startsAt
        if (event.isBlocked) {
            protectedFrom = at
            return
        }
        epoch = event.epoch ?: epoch
        event.toLane?.takeIf { it != body.lane }?.let { body.changeLane(now, it) }
        if (!event.isHit) body.stumble(at)
    }

    /** The server counts the pause from the moment the push arrived there. */
    internal fun onPushCounted(event: RunnerEvent.Pushed) {
        pushReadyAt = maxOf(pushReadyAt, event.at - startsAt + PUSH_PAUSE_MS)
    }

    internal fun onRefused(event: RunnerEvent.StepRefused, now: Long) {
        // What came after the refused step went out with the new epoch and counts
        val isAnswered = event.number < stepNumber && epoch == event.epoch
        epoch = event.epoch
        if (!isAnswered && event.lane != body.lane) body.changeLane(now, event.lane)
    }

    internal fun onRenewed(newEpoch: Int, now: Long) {
        epoch = newEpoch
        outAt = status.outAt?.minus(startsAt)
        ownCoins.restart(status.coins)
        if (!body.isFlying()) startFlight(at = now, now)
        val serverStepNumber = status.lastStep?.number ?: 0
        val hasLostSteps = serverStepNumber < stepNumber
        // Somebody else may have steered this runner in the meantime
        stepNumber = maxOf(stepNumber, serverStepNumber)
        when {
            status.lane == body.lane -> Unit
            hasLostSteps && abs(status.lane - body.lane) == 1 -> step(RunnerStepKind.LANE, now)
            else -> body.changeLane(now, status.lane)
        }
    }
}
