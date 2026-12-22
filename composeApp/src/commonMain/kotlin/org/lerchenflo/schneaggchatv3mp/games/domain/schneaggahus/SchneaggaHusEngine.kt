package org.lerchenflo.schneaggchatv3mp.games.domain.schneaggahus

import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.engine.RealtimeGameRules
import kotlin.math.max
import kotlin.random.Random

private const val SCORE_PER_DELIVERY = 10
private const val MAX_WAVE_SNAILS = 20
private const val WAVE_INTERMISSION_MS = 1500L
/** Time to read a new map before its first schneagg leaves the tunnel. */
private const val WAVE_READ_TIME_MS = 900L
/** Schneaggs never spawn closer together than this many tile lengths of travel, so they do not stack in the tunnel. */
private const val MIN_SPAWN_GAP_TILES = 1.15f
/** A schneagg inside a house counts as delivered once it is past the tile center. */
private const val HOUSE_REACHED_PROGRESS = 0.5f
/**
 * Rubber-band pacing: the spawn gap is the difficulty's base gap times the pace.
 * Every correct delivery tightens the pace, every wrong one loosens it again, so
 * a player on a roll gets more schneaggs at once and a struggling one gets air.
 */
internal const val PACE_START = 1f
internal const val PACE_FASTEST = 0.3f
internal const val PACE_SLOWEST = 1.6f
private const val PACE_CORRECT_FACTOR = 0.93f
private const val PACE_WRONG_FACTOR = 1.25f
/** Each gap is scattered by up to this fraction so spawns never come at a fixed beat. */
private const val SPAWN_JITTER = 0.2f

sealed interface SchneaggaHusMove {
    data class ToggleSwitch(val position: Position) : SchneaggaHusMove
}

class SchneaggaHusEngine(
    private val random: Random = Random.Default,
) : RealtimeGameRules<SchneaggaHusGame, SchneaggaHusMove> {

    /** A map without any schneaggs, for behind the start screen. */
    fun idleGame(difficulty: GameDifficulty): SchneaggaHusGame {
        val map = generateSchneaggaHusMap(difficulty, waveHouseCount(difficulty, wave = 1), random)
        return SchneaggaHusGame(
            difficulty = difficulty,
            gridWidth = map.gridWidth,
            gridHeight = map.gridHeight,
            spawn = map.spawn,
            trackList = map.trackList,
            schneagghusList = map.houseList,
        )
    }

    /** Every run gets a freshly generated map sized for [difficulty]. */
    fun newGame(difficulty: GameDifficulty): SchneaggaHusGame =
        beginWave(idleGame(difficulty), wave = 1, elapsedMillis = 0L)

    override fun apply(state: SchneaggaHusGame, move: SchneaggaHusMove): SchneaggaHusGame {
        if (state.isOver) return state
        return when (move) {
            is SchneaggaHusMove.ToggleSwitch -> toggleSwitch(state, move.position)
        }
    }

    override fun tick(state: SchneaggaHusGame, deltaMillis: Long): SchneaggaHusGame {
        if (state.isOver) return state
        val elapsedMillis = state.elapsedMillis + deltaMillis
        if (state.intermissionUntilElapsed != null) {
            return if (elapsedMillis >= state.intermissionUntilElapsed) {
                beginWave(state, state.wave + 1, elapsedMillis)
            } else {
                state.copy(elapsedMillis = elapsedMillis, feedback = state.feedback.prune(elapsedMillis))
            }
        }
        val deltaTiles = tilesPerSecond(state) * deltaMillis / 1000f
        val moved = moveSchneaggs(spawnWhenDue(state, elapsedMillis), deltaTiles, elapsedMillis)
        val waveDone = moved.upcoming.isEmpty() && moved.schneaggList.isEmpty()
        return if (waveDone && !moved.isOver) endWave(moved) else moved
    }

    override fun isOver(state: SchneaggaHusGame): Boolean = state.isOver

    override fun score(state: SchneaggaHusGame): Long = state.score.toLong()

    private fun toggleSwitch(state: SchneaggaHusGame, position: Position) = state.copy(
        trackList = state.trackList.map { tile ->
            if (tile.position == position && tile.isSwitch) {
                tile.copy(activeExit = (tile.activeExit + 1) % tile.exits.size)
            } else {
                tile
            }
        }
    )

    /** Starts [wave] on the map currently in [state]: rolls its color queue and resets the wave counters. */
    private fun beginWave(state: SchneaggaHusGame, wave: Int, elapsedMillis: Long): SchneaggaHusGame {
        val colors = state.schneagghusList.map { it.color }
        val count = waveSnailCount(wave)
        // Every house gets at least one schneagg, the rest is random, then everything is shuffled
        val extra = List((count - colors.size).coerceAtLeast(0)) { colors.random(random) }
        return state.copy(
            schneaggList = emptyList(),
            wave = wave,
            waveSnailTotal = count,
            waveDelivered = 0,
            upcoming = (colors.take(count) + extra).shuffled(random),
            nextSpawnAtElapsed = elapsedMillis + WAVE_READ_TIME_MS,
            waveStartedAtElapsed = elapsedMillis,
            intermissionUntilElapsed = null,
            feedback = emptyList(),
            elapsedMillis = elapsedMillis,
        )
    }

    /**
     * Wave done: the next map shows up right away under the "Wave N" banner, so the
     * player can read the new layout before its first schneagg leaves the tunnel.
     */
    private fun endWave(state: SchneaggaHusGame): SchneaggaHusGame {
        val houseCount = waveHouseCount(state.difficulty, state.wave + 1)
        val map = generateSchneaggaHusMap(state.difficulty, houseCount, random)
        return state.copy(
            gridWidth = map.gridWidth,
            gridHeight = map.gridHeight,
            spawn = map.spawn,
            trackList = map.trackList,
            schneagghusList = map.houseList,
            intermissionUntilElapsed = state.elapsedMillis + WAVE_INTERMISSION_MS,
        )
    }

    private fun spawnWhenDue(state: SchneaggaHusGame, elapsedMillis: Long): SchneaggaHusGame {
        val color = state.upcoming.firstOrNull() ?: return state
        if (elapsedMillis < state.nextSpawnAtElapsed) return state
        val schneagg = Schneagg(
            id = state.nextSchneaggId,
            color = color,
            tile = state.spawn,
            entry = DIRECTION.NORTH,
            exit = DIRECTION.SOUTH,
            progress = 0f,
        )
        return state.copy(
            schneaggList = state.schneaggList + schneagg,
            upcoming = state.upcoming.drop(1),
            nextSchneaggId = state.nextSchneaggId + 1,
            nextSpawnAtElapsed = elapsedMillis + nextSpawnGapMs(state),
        )
    }

    /**
     * Gap until the next spawn: base gap scaled by the current pace, scattered a
     * little, and never shorter than the travel time that keeps schneaggs apart.
     */
    private fun nextSpawnGapMs(state: SchneaggaHusGame): Long {
        val jitter = 1f + (random.nextFloat() * 2f - 1f) * SPAWN_JITTER
        val wanted = baseSpawnGapMs(state.difficulty) * state.pace * jitter
        val floor = MIN_SPAWN_GAP_TILES / tilesPerSecond(state) * 1000f
        return max(wanted, floor).toLong()
    }
}

private fun waveSnailCount(wave: Int): Int = (8 + 2 * (wave - 1)).coerceAtMost(MAX_WAVE_SNAILS)

/** One more house every second wave, up to what the grid can hold. */
private fun waveHouseCount(difficulty: GameDifficulty, wave: Int): Int =
    (baseHouseCount(difficulty) + (wave - 1) / 2).coerceAtMost(maxHouseCount(difficulty))

private fun tilesPerSecond(state: SchneaggaHusGame): Float {
    val base = when (state.difficulty) {
        GameDifficulty.LOW -> 1.0f
        GameDifficulty.MEDIUM -> 1.4f
        GameDifficulty.HIGH -> 1.8f
    }
    return base * (1f + 0.07f * (state.wave - 1)).coerceAtMost(2f)
}

private fun baseSpawnGapMs(difficulty: GameDifficulty): Float = when (difficulty) {
    GameDifficulty.LOW -> 3000f
    GameDifficulty.MEDIUM -> 2400f
    GameDifficulty.HIGH -> 1900f
}

/** Advances all schneaggs by [deltaTiles] tile lengths and settles the ones that reached a house. */
private fun moveSchneaggs(state: SchneaggaHusGame, deltaTiles: Float, elapsedMillis: Long): SchneaggaHusGame {
    // Only needed when a schneagg crosses into another tile, so built lazily
    val tracks by lazy { state.trackList.associateBy { it.position } }
    val houses = state.schneagghusList.associateBy { it.position }
    val crawling = ArrayList<Schneagg>(state.schneaggList.size)
    var next = state.copy(elapsedMillis = elapsedMillis)

    for (schneagg in state.schneaggList) {
        val moved = advance(schneagg, deltaTiles, houses) { tracks[it] } ?: continue
        val house = houses[moved.tile]
        if (house != null && moved.progress >= HOUSE_REACHED_PROGRESS) {
            next = deliver(next, house, moved)
        } else {
            crawling += moved
        }
    }
    return next.copy(
        schneaggList = if (next.isOver) emptyList() else crawling,
        lives = next.lives.coerceAtLeast(0),
        feedback = next.feedback.prune(elapsedMillis),
    )
}

/**
 * [schneagg] after crawling [deltaTiles] tile lengths; it stops in the first house it enters.
 * Null when it fell off the track, which cannot happen on a valid map.
 */
private fun advance(
    schneagg: Schneagg,
    deltaTiles: Float,
    houses: Map<Position, Schneaggahus>,
    trackAt: (Position) -> TrackTile?,
): Schneagg? {
    var current = schneagg
    var length = pathLength(current.entry, current.exit)
    var progress = current.progress + deltaTiles / length

    // Tile changes happen exactly at the side middle, so fast schneaggs never skip a switch
    while (progress >= 1f && current.tile !in houses) {
        val leftoverTiles = (progress - 1f) * length
        val next = current.tile.step(current.exit)
        val entry = current.exit.opposite()
        // Straight on into a house. On a track tile the exit is locked now: toggling the switch
        // later does not affect this schneagg
        val exit = if (next in houses) current.exit else (trackAt(next) ?: return null).exit
        current = current.copy(tile = next, entry = entry, exit = exit)
        length = pathLength(entry, exit)
        progress = leftoverTiles / length
    }
    return current.copy(progress = progress)
}

private fun deliver(state: SchneaggaHusGame, house: Schneaggahus, schneagg: Schneagg): SchneaggaHusGame {
    val correct = house.color == schneagg.color
    val points = if (correct) SCORE_PER_DELIVERY * state.wave else 0
    val paceFactor = if (correct) PACE_CORRECT_FACTOR else PACE_WRONG_FACTOR
    return state.copy(
        score = state.score + points,
        lives = if (correct) state.lives else state.lives - 1,
        pace = (state.pace * paceFactor).coerceIn(PACE_FASTEST, PACE_SLOWEST),
        waveDelivered = state.waveDelivered + 1,
        feedback = state.feedback + DeliveryFeedback(house.position, correct, points, state.elapsedMillis),
    )
}

private fun List<DeliveryFeedback>.prune(elapsedMillis: Long): List<DeliveryFeedback> =
    filter { elapsedMillis - it.atElapsedMillis < FEEDBACK_DURATION_MS }
