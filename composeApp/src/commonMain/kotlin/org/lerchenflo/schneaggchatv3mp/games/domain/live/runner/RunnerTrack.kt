package org.lerchenflo.schneaggchatv3mp.games.domain.live.runner

import org.lerchenflo.schneaggchatv3mp.games.domain.chance
import kotlin.math.round
import kotlin.math.sqrt
import kotlin.random.Random

/** What is new on the track between [from] and [to]. */
class TrackPiece(val from: Double, val to: Double, val sections: List<RunnerSection>, val objects: List<RunnerObject>)

/**
 * How the track gets harder. The patterns are drawn in time, so more meters per second alone change nothing about it.
 * [beats]: seconds per line of a pattern, at the start and from [hardestAfter] seconds on. [easySeconds]: only easy
 * patterns so long, then fewer and fewer. [mostHard]: share of the hard ones in the end.
 */
class RunnerDifficulty(
    val beats: Pair<Double, Double>,
    val hardestAfter: Double,
    val easySeconds: Double,
    val mostHard: Double,
    val restChance: Double,
    val momentPause: IntRange,
) {
    companion object {
        fun of(speed: RunnerSpeed): RunnerDifficulty = when (speed) {
            RunnerSpeed.EASY -> RunnerDifficulty(beats = 0.48 to 0.38, hardestAfter = 180.0, easySeconds = 25.0, mostHard = 0.3, restChance = 0.2, momentPause = 35..45)
            RunnerSpeed.NORMAL -> RunnerDifficulty(beats = 0.38 to 0.31, hardestAfter = 60.0, easySeconds = 5.0, mostHard = 0.6, restChance = 0.1, momentPause = 30..40)
            RunnerSpeed.HARD -> RunnerDifficulty(beats = 0.31 to 0.28, hardestAfter = 20.0, easySeconds = 0.0, mostHard = 0.9, restChance = 0.0, momentPause = 25..35)
        }
    }
}

/**
 * Puts the track together from the [RUNNER_PATTERNS]. They are drawn in time, not in meters, so a jump or a change
 * fits at every speed. What is hard comes later and more often, with a rest behind it, and every half a minute there
 * is a big moment.
 */
class RunnerTrack(
    speed: SpeedCurve,
    private val items: List<RunnerItem>,
    private val random: Random,
    private val lanes: Int,
    private val difficulty: RunnerDifficulty,
) {

    constructor(speed: RunnerSpeed, items: List<RunnerItem>, random: Random, lanes: Int = LANES) : this(speed, items, random, lanes, RunnerDifficulty.of(speed))

    private val pace = RunnerPace(speed)
    private val all = ArrayDeque<RunnerObject>()

    /** Placed, but behind [until]. */
    private var planned = listOf<RunnerObject>()
    private var pieceSections = mutableListOf<RunnerSection>()
    private var lastId = 0

    /** Everything up to here is built. */
    var until = 0.0
        private set
    private var sectionUntil = 0.0

    /** Seconds of running until the last pattern is over, its last obstacle and its last coin. */
    private var patternsUntil = 0.0
    private var freeSince = 0.0
    private var coinsUntil = 0.0
    private var lastPattern: RunnerPattern? = null
    private var nextMomentAt = FIRST_MOMENT_AT
    private var nextItemAt = FIRST_ITEM_AT
    private val itemBag = ArrayDeque<RunnerItem>()
    private var lastItem: RunnerItem? = null

    /** By lane: up to there something comes towards the runners. */
    private val trafficUntil = DoubleArray(lanes)

    val objects: List<RunnerObject> get() = all
    val sections = ArrayDeque<RunnerSection>()

    init {
        val beat = beatAt(0.0)
        placeCells(RUNNER_PATTERNS.first { it.kind == PatternKind.REST }.shapes(lanes).random(random), pace.secondsAt(COIN_START), beat)
        patternsUntil = pace.secondsAt(START_FREE)
        coinsUntil = pace.secondsAt(COIN_START) + 4 * beat
    }

    fun find(id: Int): RunnerObject? = all.find { it.id == id }

    fun build(): TrackPiece {
        val from = until
        val to = from + PIECE_LENGTH
        while (sectionUntil < to) addSection()
        while (pace.metersAfter(patternsUntil) < to) addPattern()
        until = to
        val (piece, later) = planned.partition { it.at < to }
        planned = later
        all += piece
        return TrackPiece(from, to, pieceSections, piece).also { pieceSections = mutableListOf() }
    }

    /** A puddle somebody threw. */
    fun addSlime(lane: Int, at: Double, by: String): RunnerObject = newObject(ObjectKind.SLIME, lane, at, length = SLIME_LENGTH, by = by).also { all += it }

    fun forgetBefore(distance: Double) {
        all.removeAll { it.at + (it.length ?: 0.0) < distance }
        while (sections.size > 1 && sections[1].from <= distance) sections.removeFirst()
    }

    private fun addSection() {
        val next = if (sections.isEmpty()) RunnerScene.MEADOW else RunnerScene.entries.filter { it != sections.last().scene }.random(random)
        RunnerSection(sectionUntil, next).let {
            sections += it
            pieceSections += it
        }
        sectionUntil += random.nextInt(250, 451)
    }

    // ── Patterns ──

    private fun addPattern() {
        val seconds = patternsUntil
        val pattern = nextPattern(seconds)
        val shape = pattern.shapes(lanes).random(random)
        val beat = if (shape.lines.any { 'T' in it }) maxOf(beatAt(seconds), LEAST_TRAIN_BEAT) else beatAt(seconds)
        var start = maxOf(seconds, freeSince + (LINES_BETWEEN + shape.linesBefore) * beat) + random.nextDouble() * MORE_BREATH
        while (isInTraffic(shape, start, beat)) start += beat
        fillBetween(shape, start, beat)
        placeCells(shape, start, beat)
        patternsUntil = start + shape.lines.size * beat
        shape.lines.indexOfLast { line -> line.any { it in OBSTACLES } }.takeIf { it >= 0 }?.let { freeSince = start + (it + 1) * beat }
        shape.lines.indexOfLast { line -> line.any { it in COINS } }.takeIf { it >= 0 }?.let { coinsUntil = start + (it + 1) * beat }
        lastPattern = pattern
    }

    /** An item when one is due, and coins that lead to the next way through instead of a long stretch of nothing. */
    private fun fillBetween(shape: PatternShape, start: Double, beat: Double) {
        var from = maxOf(freeSince, coinsUntil) + beat
        if (from + beat <= start && isItemDue(pace.metersAfter(from))) {
            addItem(random.nextInt(lanes), pace.metersAfter(from + beat / 2))
            from += 2 * beat
        }
        val lines = ((start - from) / beat).toInt()
        val lane = (0 until lanes).firstOrNull { lane -> shape.lines.first { line -> line.any { it != '.' } }[lane] in COINS } ?: return
        if (lines >= COIN_LINES) for (line in 1..lines) addPickups('o', lane, pace.metersAfter(start - line * beat), pace.metersAfter(start - (line - 1) * beat))
    }

    private fun nextPattern(seconds: Double): RunnerPattern {
        val scene = sections.last { it.from <= pace.metersAfter(seconds) }.scene
        val hasTraffic = seconds >= TRAFFIC_AFTER_SECONDS
        fun ofKind(kind: PatternKind) = RUNNER_PATTERNS.filter {
            it.kind == kind && scene in it.scenes && it !== lastPattern && it.shapes(lanes).isNotEmpty() && (hasTraffic || it.lines.none { line -> 'T' in line })
        }
        val fitting = ofKind(nextKind(seconds)).ifEmpty { ofKind(PatternKind.MEDIUM) }
        val typical = fitting.filter { it.scenes.size < RunnerScene.entries.size }
        return (fitting + typical).random(random)
    }

    private fun nextKind(seconds: Double): PatternKind {
        val last = lastPattern?.kind
        if (last == PatternKind.HARD || last == PatternKind.MOMENT) return PatternKind.REST
        if (seconds >= nextMomentAt) {
            nextMomentAt = seconds + difficulty.momentPause.random(random)
            return PatternKind.MOMENT
        }
        if (last != PatternKind.REST && random.chance(difficulty.restChance)) return PatternKind.REST
        val hard = if (seconds < difficulty.easySeconds) 0.0 else difficulty.mostHard * hardnessAt(seconds)
        val easy = 1 - (seconds - difficulty.easySeconds).coerceAtLeast(0.0) / EASY_FADES_SECONDS
        return when {
            random.chance(hard) -> PatternKind.HARD
            random.chance(easy.coerceIn(LEAST_EASY, 1.0)) -> PatternKind.EASY
            else -> PatternKind.MEDIUM
        }
    }

    /** From 0 to 1. */
    private fun hardnessAt(seconds: Double): Double = (seconds / difficulty.hardestAfter).coerceIn(0.0, 1.0)

    /** Seconds per line of a pattern: shorter and shorter. */
    private fun beatAt(seconds: Double): Double = difficulty.beats.let { (first, last) -> first + (last - first) * hardnessAt(seconds) }

    /** What comes towards the runners must not drive through the pattern behind it. */
    private fun isInTraffic(shape: PatternShape, start: Double, beat: Double): Boolean = (0 until lanes).any { lane ->
        val first = shape.lines.indexOfFirst { it[lane] in OBSTACLES }
        first >= 0 && pace.metersAfter(start + first * beat) - RAMP_LENGTH < trafficUntil[lane]
    }

    private fun placeCells(shape: PatternShape, start: Double, beat: Double) {
        fun lineAt(line: Int) = pace.metersAfter(start + line * beat)
        for (lane in 0 until lanes) {
            var line = 0
            while (line < shape.lines.size) {
                val cell = shape.at(line, lane)
                val at = lineAt(line)
                val next = if (cell in LONG) (line..shape.lines.size).first { !isSameThing(cell, shape.at(it, lane)) } else line + 1
                when (cell) {
                    'L', 'l' -> plan(ObjectKind.LOW, lane, at, length = BAR_LENGTH)
                    'H' -> plan(ObjectKind.HIGH, lane, at, length = BAR_LENGTH)
                    'B' -> addBlock(lane, at, freeBehind = (line + 1..shape.lines.size).find { shape.at(it, lane) in OBSTACLES }?.let { lineAt(it) - at })
                    'T' -> addTrain(lane, at, lineAt(next))
                    '#', '@', '+' -> {
                        if (shape.at(line - 1, lane) == '/') plan(ObjectKind.RAMP, lane, at - RAMP_LENGTH, RAMP_LENGTH)
                        plan(ObjectKind.PLATFORM, lane, at, length = lineAt(next) - at, height = PLATFORM_HEIGHT)
                    }
                }
                for (covered in line until next) addPickups(shape.at(covered, lane), lane, lineAt(covered), lineAt(covered + 1))
                line = next
            }
        }
    }

    private fun isSameThing(cell: Char, next: Char): Boolean = if (cell == 'T') next == 'T' else next in ROOF

    private fun addBlock(lane: Int, at: Double, freeBehind: Double?) {
        val comes = pace.secondsAt(at) > TRAFFIC_AFTER_SECONDS && (freeBehind == null || freeBehind > TRAFFIC_ROOM) && random.chance(TRAFFIC_CHANCE)
        plan(ObjectKind.BLOCK, lane, at, length = random.nextInt(2, 7) / 2.0, speed = if (comes) random.nextInt(3, 7).toDouble() else null)
        if (comes) trafficUntil[lane] = at + TRAFFIC_ROOM
    }

    /** Longer than its cells, because a part of it comes to meet the runners while they pass it. */
    private fun addTrain(lane: Int, at: Double, end: Double) {
        val speed = random.nextInt(5, 9).toDouble()
        val pack = pace.speedAt(at)
        val length = (end - at) * (pack + speed) / pack
        plan(ObjectKind.PLATFORM, lane, at, length, height = PLATFORM_HEIGHT, speed = speed)
        trafficUntil[lane] = at + length + speed * TRAIN_SEEN_SECONDS
    }

    // ── Coins and items ──

    private fun addPickups(cell: Char, lane: Int, from: Double, to: Double) {
        when (cell) {
            'o' -> if (isItemDue(from, sinceSeconds = ITEM_LATE)) addItem(lane, (from + to) / 2) else addCoins(lane, from, to, COIN_HEIGHT)
            '@' -> if (isItemDue(from, sinceSeconds = ITEM_LATE)) addItem(lane, (from + to) / 2, PLATFORM_HEIGHT) else addCoins(lane, from, to, PLATFORM_HEIGHT + COIN_HEIGHT)
            'j' -> addBow(lane, (from + to) / 2, ground = PLATFORM_HEIGHT)
            'l' -> addBow(lane, from + BAR_LENGTH / 2)
            'd' -> addDrop(lane, from)
            '*' -> if (isItemDue(from)) addItem(lane, (from + to) / 2) else addCoins(lane, from, to, COIN_HEIGHT)
            '+' -> if (isItemDue(from)) addItem(lane, (from + to) / 2, PLATFORM_HEIGHT) else addCoins(lane, from, to, PLATFORM_HEIGHT + COIN_HEIGHT)
        }
    }

    private fun addCoins(lane: Int, from: Double, to: Double, height: Double) =
        listOf(0.25, 0.75).forEach { plan(ObjectKind.COIN, lane, from + (to - from) * it, height = height) }

    /** Along a jump. */
    private fun addBow(lane: Int, middle: Double, ground: Double = 0.0) {
        val jump = pace.speedAt(middle) * JUMP_MS / 1000
        for (share in listOf(0.2, 0.35, 0.5, 0.65, 0.8)) {
            plan(ObjectKind.COIN, lane, middle + jump * (share - 0.5), height = ground + COIN_HEIGHT + JUMP_HEIGHT * jumpShare(share))
        }
    }

    /** Along the fall of somebody who runs over the edge of a roof. */
    private fun addDrop(lane: Int, edge: Double) {
        val fall = pace.speedAt(edge) * JUMP_MS / 1000 * sqrt(PLATFORM_HEIGHT / (4 * JUMP_HEIGHT))
        for (share in listOf(0.1, 0.3, 0.5, 0.7, 0.9)) {
            plan(ObjectKind.COIN, lane, edge + fall * share, height = COIN_HEIGHT + PLATFORM_HEIGHT * (1 - share * share))
        }
    }

    private fun isItemDue(at: Double, sinceSeconds: Double = 0.0): Boolean = items.isNotEmpty() && pace.secondsAt(at) >= nextItemAt + sinceSeconds

    /** Each kind comes up once before any comes again, and never twice in a row: the coins of two propellers would cross. */
    private fun addItem(lane: Int, at: Double, ground: Double = 0.0) {
        if (itemBag.isEmpty()) itemBag += items.shuffled(random).let { if (it.first() == lastItem) it.reversed() else it }
        val item = itemBag.removeFirst().also { lastItem = it }
        plan(ObjectKind.ITEM, lane, at, height = ground + ITEM_HEIGHT, item = item)
        if (item == RunnerItem.PROPELLER) addSkyCoins(lane, pace.secondsAt(at))
        nextItemAt = pace.secondsAt(at) + ITEM_PAUSE + random.nextDouble() * MORE_ITEM_PAUSE
    }

    /** In the air for whoever takes the propeller at [takenAt], a few in a row and then over to the next lane. */
    private fun addSkyCoins(startLane: Int, takenAt: Double) {
        var lane = startLane
        var seconds = takenAt + SKY_COINS_AFTER
        while (true) {
            repeat(random.nextInt(4, 7)) {
                if (seconds > takenAt + SKY_COINS_UNTIL) return
                plan(ObjectKind.COIN, lane, pace.metersAfter(seconds), height = SKY_COIN_HEIGHT)
                seconds += SKY_COIN_PAUSE
            }
            lane = listOf(lane - 1, lane + 1).filter { it in 0 until lanes }.random(random)
            seconds += SKY_COIN_PAUSE
        }
    }

    private fun plan(kind: ObjectKind, lane: Int, at: Double, length: Double? = null, height: Double? = null, speed: Double? = null, item: RunnerItem? = null) {
        planned = planned + newObject(kind, lane, at, length, height, speed, item)
    }

    private fun newObject(kind: ObjectKind, lane: Int, at: Double, length: Double? = null, height: Double? = null, speed: Double? = null, item: RunnerItem? = null, by: String? = null) =
        RunnerObject(++lastId, kind, lane, cm(at), length?.let(::cm), height?.let(::cm), speed, item, by, look = random.nextInt(LOOKS))

    private fun cm(meters: Double): Double = round(meters * 100) / 100

    private fun RunnerPace.metersAfter(seconds: Double): Double = distanceAt((seconds * 1000).toLong())

    companion object {
        const val PIECE_LENGTH = 80.0
        const val START_FREE = 60.0
        private const val COIN_START = 25.0

        /** Between the last obstacle of a pattern and the next pattern, for one more change or the end of a jump. */
        private const val LINES_BETWEEN = 3
        private const val MORE_BREATH = 0.4

        /** The eight lines before an oncoming train are two and a half seconds then. */
        private const val LEAST_TRAIN_BEAT = 0.32

        /** Shorter rows of coins look lost. */
        private const val COIN_LINES = 3

        private const val FIRST_MOMENT_AT = 28.0
        private const val EASY_FADES_SECONDS = 60.0
        private const val LEAST_EASY = 0.15

        private const val BAR_LENGTH = 1.0
        private const val RAMP_LENGTH = 8.0
        private const val SLIME_LENGTH = 1.5

        private const val TRAFFIC_AFTER_SECONDS = 25.0
        private const val TRAFFIC_CHANCE = 0.2
        private const val TRAFFIC_ROOM = 35.0

        /** So long before they meet it, nothing else stands where an oncoming train drives. */
        private const val TRAIN_SEEN_SECONDS = 4.0

        private const val COIN_HEIGHT = 0.5

        /** Higher than any along a jump, also from a roof. */
        const val SKY_COIN_HEIGHT = FLY_HEIGHT + COIN_HEIGHT
        private const val ITEM_HEIGHT = 0.8
        private const val FIRST_ITEM_AT = 4.0
        private const val ITEM_PAUSE = 4.0

        /** Without a place made for it, it takes the one of some coins. */
        private const val ITEM_LATE = 3.0
        private const val MORE_ITEM_PAUSE = 4.0

        /** In seconds from the propeller on. */
        private const val SKY_COINS_AFTER = 1.0
        private const val SKY_COINS_UNTIL = 5.7
        private const val SKY_COIN_PAUSE = 0.16
        private const val LOOKS = 8

        private const val ROOF = "#@+"
        private const val LONG = "T$ROOF"
        private const val OBSTACLES = "BLlHT$ROOF"
        private const val COINS = "ol*d"
    }
}
