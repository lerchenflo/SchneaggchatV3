package org.lerchenflo.schneaggchatv3mp.games.domain.schneaggahus

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty

/** Version 2: per-tile schneagg movement and waves; older saves are discarded. */
const val SCHNEAGGAHUS_SNAPSHOT_VERSION = 2

/** A travelling schneagg; its color is stored as [HouseColor.argb]. */
@Serializable
data class SchneaggSnapshot(
    val id: Int,
    val colorArgb: Int,
    val tile: Position,
    val entry: DIRECTION,
    val exit: DIRECTION,
    val progress: Float,
)

@Serializable
data class HouseSnapshot(
    val position: Position,
    val colorArgb: Int,
)

/**
 * Persisted mid-run state. The map is generated per wave, so the whole track
 * layout (including switch positions), the houses and the pre-rolled color
 * queue are stored too. All timers are run time (ms), never wall-clock.
 */
@Serializable
data class SchneaggaHusSnapshot(
    val gridWidth: Int,
    val gridHeight: Int,
    val spawn: Position,
    val trackList: List<TrackTile>,
    val houses: List<HouseSnapshot>,
    val schneaggs: List<SchneaggSnapshot>,
    val score: Int,
    val lives: Int,
    val elapsedMillis: Long,
    val nextSchneaggId: Int,
    /** Run time (ms) at which the next schneagg is due, so resuming does not spawn one instantly. */
    val nextSpawnAtElapsed: Long,
    /** Spawn gap multiplier from the player's recent performance (1 = base gap). */
    val pace: Float = 1f,
    val wave: Int,
    val waveSnailTotal: Int,
    val waveDelivered: Int,
    val upcomingArgb: List<Int>,
    val waveStartedAtElapsed: Long,
    val intermissionUntilElapsed: Long?,
)

/** Null when there is no run worth keeping: already over, or still pristine. */
fun SchneaggaHusGame.toSnapshot(): SchneaggaHusSnapshot? {
    if (isOver) return null
    // A wrong delivery costs a life and scores nothing, so "score == 0" alone would hand out a
    // free full-lives reset to anyone who backgrounds the app on their last life
    if (score == 0 && lives == SCHNEAGGHUS_MAX_LIVES && wave == 1) return null
    return SchneaggaHusSnapshot(
        gridWidth = gridWidth,
        gridHeight = gridHeight,
        spawn = spawn,
        trackList = trackList,
        houses = schneagghusList.map { HouseSnapshot(position = it.position, colorArgb = it.color.argb) },
        schneaggs = schneaggList.map { it.toSnapshot() },
        score = score,
        lives = lives,
        elapsedMillis = elapsedMillis,
        nextSchneaggId = nextSchneaggId,
        nextSpawnAtElapsed = nextSpawnAtElapsed,
        pace = pace,
        wave = wave,
        waveSnailTotal = waveSnailTotal,
        waveDelivered = waveDelivered,
        upcomingArgb = upcoming.map { it.argb },
        waveStartedAtElapsed = waveStartedAtElapsed,
        intermissionUntilElapsed = intermissionUntilElapsed,
    )
}

fun SchneaggaHusSnapshot.toGame(difficulty: GameDifficulty) = SchneaggaHusGame(
    difficulty = difficulty,
    gridWidth = gridWidth,
    gridHeight = gridHeight,
    spawn = spawn,
    trackList = trackList,
    schneagghusList = houses.map { Schneaggahus(position = it.position, color = HouseColor.ofArgb(it.colorArgb)) },
    schneaggList = schneaggs.map { it.toSchneagg() },
    score = score,
    lives = lives,
    elapsedMillis = elapsedMillis,
    nextSchneaggId = nextSchneaggId,
    nextSpawnAtElapsed = nextSpawnAtElapsed,
    pace = pace.coerceIn(PACE_FASTEST, PACE_SLOWEST),
    wave = wave,
    waveSnailTotal = waveSnailTotal,
    waveDelivered = waveDelivered,
    upcoming = upcomingArgb.map { HouseColor.ofArgb(it) },
    waveStartedAtElapsed = waveStartedAtElapsed,
    intermissionUntilElapsed = intermissionUntilElapsed,
)

private fun Schneagg.toSnapshot() = SchneaggSnapshot(
    id = id,
    colorArgb = color.argb,
    tile = tile,
    entry = entry,
    exit = exit,
    progress = progress,
)

private fun SchneaggSnapshot.toSchneagg() = Schneagg(
    id = id,
    color = HouseColor.ofArgb(colorArgb),
    tile = tile,
    entry = entry,
    exit = exit,
    progress = progress,
)
