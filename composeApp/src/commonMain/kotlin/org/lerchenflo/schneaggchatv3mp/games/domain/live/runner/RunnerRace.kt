package org.lerchenflo.schneaggchatv3mp.games.domain.live.runner

import org.lerchenflo.schneaggchatv3mp.games.domain.live.HappeningLog
import org.lerchenflo.schneaggchatv3mp.games.domain.live.PushSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerEvent
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerStatus
import kotlin.math.abs

private const val TARGET_STAYS_METERS = 0.8

/** Without a top speed. Longer ones would miss the last meter of a ramp, where somebody is high enough for the platform behind it. */
private const val LONGEST_STEP_METERS = 0.75

/** What can be chosen in the lobby. */
const val FEWEST_LANES = 2
const val MOST_LANES = 7

/** Whom a push would hit, and to which side. */
data class PushTarget(val userId: String, val side: PushSide)

/**
 * The running match as this phone shows it, going on between the server's frames. Knows nothing about how it is
 * drawn. All from one thread.
 */
class RunnerRace(match: RunnerMatch, private val ownUserId: String, serverNow: Long, private val send: (RunnerMove) -> Unit) {
    val startsAt: Long = match.startsAt
    val pace = RunnerPace(match.speed)
    val lanes: Int = match.lanes

    /** Since the start of the run, before it negative. */
    var now = serverNow - match.startsAt
        private set

    val happenings = HappeningLog<RunnerHappening> { now }

    private val window = TrackWindow()
    private val runsById = LinkedHashMap<String, Run>()
    val runs: Collection<Run> get() = runsById.values

    /** Null for who only watches. */
    val own: OwnRun? get() = runsById[ownUserId] as? OwnRun

    var match: RunnerMatch = match
        private set
    val isOver: Boolean get() = match.end != null
    private var seenEvents = match.events.count

    /** Whom a push would hit now. */
    var pushTarget: PushTarget? = null
        private set

    init {
        window.follow(match.objects)
        window.moveTo(pace.distanceAt(now))
        match.runners.forEach(::enter)
    }

    fun find(userId: String): Run? = runsById[userId]

    private fun enter(status: RunnerStatus) {
        runsById[status.userId] = if (status.userId == ownUserId) {
            OwnRun(status, startsAt, pace, lanes, now, window.grounds, match.epoch, send, happenings::add)
        } else {
            OtherRun(status, startsAt, pace, lanes, now, window.grounds)
        }
    }

    /** How far somebody has come. */
    fun metresOf(run: Run): Int = run.distanceAt(now).toInt().coerceAtLeast(0)

    /**
     * What decides in the end: in a match for points every metre counts one, for who joined late only those since then.
     * Keywords: points, score, metres, total, join, late
     */
    fun pointsOf(run: Run): Int = run.status.points + if (match.mode == RunnerMode.POINTS) (metresOf(run) - run.status.metresFrom).coerceAtLeast(0) else 0

    // ── From the server ──

    fun follow(next: RunnerMatch) {
        match = next
        window.follow(next.objects)
        next.runners.forEach { status -> runsById[status.userId]?.status = status }
        next.events.after(seenEvents).forEach(::show)
        seenEvents = next.events.count
    }

    private fun show(event: RunnerEvent) {
        when (event) {
            is RunnerEvent.Stepped -> other(event.userId)?.step(event.step)
            is RunnerEvent.Crashed -> showCrash(event)
            is RunnerEvent.Slipped -> showSlip(event)
            is RunnerEvent.Pushed -> showPush(event)
            is RunnerEvent.Took -> showTaken(event)
            is RunnerEvent.Threw -> happenings.add(RunnerHappening.SlimeThrown(event.userId, event.slime))
            is RunnerEvent.StepRefused -> own?.onRefused(event, now)
            RunnerEvent.Renewed -> renew()
        }
    }

    private fun other(userId: String): OtherRun? = runsById[userId] as? OtherRun

    private fun showTaken(event: RunnerEvent.Took) {
        if (event.item == RunnerItem.PROPELLER) when (val run = runsById[event.userId]) {
            is OwnRun -> run.startFlight(at = now, now)
            is OtherRun -> run.fly()
            null -> Unit
        }
        happenings.add(RunnerHappening.ItemTaken(event.userId, event.item))
    }

    private fun showCrash(event: RunnerEvent.Crashed) {
        val thing = event.thingId?.let(window::find)
        when (val run = runsById[event.userId]) {
            is OwnRun -> run.onCrash(event, thing)
            is OtherRun -> {
                run.crash(event.at - startsAt, thing, event.isSaved, event.isOut)
                happenings.add(RunnerHappening.Crash(event.userId, thing, event.isSaved))
            }
            null -> return
        }
        if (event.isOut) happenings.add(RunnerHappening.Out(event.userId))
    }

    private fun showSlip(event: RunnerEvent.Slipped) {
        val thing = window.find(event.thingId)
        when (val run = runsById[event.userId]) {
            is OwnRun -> run.onSlip(event, thing)
            is OtherRun -> {
                run.slip(event.at - startsAt, event.lane, isSlime = thing?.kind == ObjectKind.SLIME)
                happenings.add(RunnerHappening.Slip(event.userId, thing))
            }
            null -> Unit
        }
    }

    private fun showPush(event: RunnerEvent.Pushed) {
        if (event.fromId == ownUserId) own?.onPushCounted(event) else happenings.add(RunnerHappening.Swing(event.fromId, event.side))
        when (val run = runsById[event.toId]) {
            is OwnRun -> run.onPush(event, now)
            is OtherRun -> if (!event.isBlocked) run.getPushed(event.at - startsAt, event.toLane, event.isHit)
            null -> Unit
        }
        happenings.add(RunnerHappening.Push(event.fromId, event.toId, event.side, event.isBlocked))
    }

    private fun renew() {
        runsById.keys.retainAll(match.runners.mapTo(HashSet()) { it.userId })
        match.runners.forEach { status ->
            when (val run = runsById[status.userId]) {
                is OwnRun -> if (!run.isRunning && status.outAt == null) enter(status) else run.onRenewed(match.epoch, now)
                is OtherRun -> run.restart(now, window.grounds)
                null -> enter(status)
            }
        }
    }

    /** Null in the air, on the road and on a platform. */
    fun rampUnder(run: Run, at: Long): RunnerObject? {
        if (run.body.isInAir()) return null
        val lane = run.body.laneAt(at)
        val distance = run.distanceAt(at)
        return window.grounds.firstOrNull { it.kind == ObjectKind.RAMP && it.lane == lane && distance in it.at..it.at + (it.length ?: 0.0) }
    }

    /** It never reached the server. */
    fun onLost(move: RunnerMove) {
        own?.onLost(move)
    }

    // ── Running ──

    /**
     * Runs on to [serverNow]. Without a top speed in short steps, so that at any speed and after a hanging picture nothing on the way is left out.
     * Keywords: advance, tick, run, step, time, collision
     */
    fun advance(serverNow: Long) {
        val until = maxOf(now, serverNow - startsAt)
        do {
            now = if (match.speed.top.isInfinite()) minOf(until, now + longestStepMillis()) else until
            runOn()
        } while (now < until)
    }

    /**
     * How long the pack needs for [LONGEST_STEP_METERS] now.
     * Keywords: step, duration, speed, meters, milliseconds
     */
    private fun longestStepMillis(): Long = (LONGEST_STEP_METERS / pace.speedAt(pace.distanceAt(now)) * 1000).toLong().coerceAtLeast(1)

    /**
     * Brings everybody to [now].
     * Keywords: run, step, move, runners, window
     */
    private fun runOn() {
        if (now < 0) return
        window.moveTo(pace.distanceAt(now))
        runs.forEach { run ->
            if (!run.isRunning) return@forEach
            when (run) {
                is OwnRun -> if (isOver) run.coast(now, window.grounds) else run.advance(now, window.things)
                is OtherRun -> run.advance(now, window.grounds)
            }
        }
        pushTarget = findPushTarget()
    }

    // ── Inputs of the own runner ──

    private val steerable: OwnRun? get() = own?.takeIf { it.isRunning && now >= 0 && !isOver }

    fun changeLane(side: Int) {
        steerable?.changeLane(side, now)
    }

    fun jump() {
        steerable?.jump(now)
    }

    fun duck() {
        steerable?.duck(now)
    }

    /**
     * Swings also when nobody is there, but not in a match without pushing.
     * Keywords: push, shove, swing, button
     */
    fun push() {
        if (!match.hasPushing) return
        steerable?.push(pushTarget?.side ?: PushSide.LEFT, pushTarget?.userId, now)
    }

    fun pushWhoIsNear() {
        pushTarget?.let { steerable?.push(it.side, it.userId, now) }
    }

    fun throwSlime() {
        steerable?.throwSlime(now)
    }

    /** The one before stays until somebody else is clearly nearer, so it doesn't jump between two who run side by side. */
    private fun findPushTarget(): PushTarget? {
        val own = steerable?.takeUnless { it.body.isFlying() || !match.hasPushing } ?: return null
        val reach = if (own.status.held == RunnerItem.STRONG_PUSH) STRONG_PUSH_REACH else PUSH_REACH
        val nearest = runs.filter { it !== own && canBePushed(own, it, reach) }
            .minByOrNull { abs(aheadOf(own, it)) - if (it.userId == pushTarget?.userId) TARGET_STAYS_METERS else 0.0 } ?: return null
        val side = sideOf(own, nearest)
        return pushTarget?.takeIf { it.userId == nearest.userId && it.side == side } ?: PushTarget(nearest.userId, side)
    }

    private fun canBePushed(own: OwnRun, other: Run, reach: Double): Boolean {
        val lanesAside = abs(other.body.lane - own.body.lane)
        val farthestBehind = if (lanesAside == 0) PUSH_FARTHEST_BEHIND_IN_LANE else PUSH_FARTHEST_BEHIND
        return other.isRunning && !other.isProtected(now) && !other.isSafeFromPush(now) && lanesAside <= 1 && aheadOf(own, other) in -minOf(reach, farthestBehind)..minOf(reach, PUSH_FARTHEST_AHEAD)
    }

    private fun aheadOf(own: OwnRun, other: Run): Double = other.distanceAt(now) - own.distanceAt(now)

    /** Somebody in the own lane goes the shorter way to the edge. */
    private fun sideOf(own: OwnRun, other: Run): PushSide {
        val lanesAside = other.body.lane - own.body.lane
        val isToTheLeft = if (lanesAside != 0) lanesAside < 0 else own.body.lane < lanes / 2
        return if (isToTheLeft) PushSide.LEFT else PushSide.RIGHT
    }
}
