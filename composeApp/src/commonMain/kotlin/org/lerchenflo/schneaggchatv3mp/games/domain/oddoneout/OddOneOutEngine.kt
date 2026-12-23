package org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.engine.RealtimeGameRules
import kotlin.math.roundToInt
import kotlin.random.Random

const val ODDONEOUT_STARTING_LIVES = 3

/** How long a miss and the right tile stay visible before [OddOneOutMove.NextRound] is due. */
const val ODDONEOUT_MISS_SHOWN_MILLIS = 500L

private const val BASE_ROUND_SCORE = 100
private const val MIN_ROUND_SCORE = 20

/** Which trait makes the odd tile stand out this round. */
enum class OddTileVariant { COLOR, SHAPE }

/** Logical tile palette; the screen maps these to actual render colors. */
enum class TilePalette { A, B, C, D, E }

@Serializable
data class OddOneOutTile(
    val palette: TilePalette,
    val isOdd: Boolean,
)

/** What one round shows: equal tiles, except for the one on [oddIndex]. */
data class OddOneOutGrid(
    val size: Int,
    val palette: TilePalette,
    val variant: OddTileVariant,
    val oddIndex: Int,
    /** Whether the odd tile is lighter or darker than the others (COLOR variant only). */
    val oddLighten: Boolean,
    /** 0f..1f visual strength of the difference, bigger is easier to spot. */
    val oddDelta: Float,
)

/** All times are run time (ms), never wall-clock. */
data class OddOneOutGame(
    val difficulty: GameDifficulty,
    val gridSize: Int,
    val score: Int = 0,
    val lives: Int = ODDONEOUT_STARTING_LIVES,
    val elapsedMillis: Long = 0L,
    val round: Int = 0,
    val tiles: List<OddOneOutTile> = emptyList(),
    val oddIndex: Int = -1,
    val variant: OddTileVariant = OddTileVariant.COLOR,
    /** Whether the odd tile is a lightened or darkened version of the palette color (COLOR variant only) */
    val oddLighten: Boolean = true,
    /** 0f..1f visual strength of the odd tile's difference — bigger is easier to spot */
    val oddDelta: Float = 0f,
    val roundStartedAtElapsed: Long = 0L,
    val roundTimeMillis: Long = 0L,
    /** False while a miss is shown, so timeouts and taps don't cost a second life. */
    val isRoundActive: Boolean = false,
    /** Tile index most recently tapped incorrectly; briefly highlighted red, cleared on the next round */
    val wrongIndex: Int? = null,
    /** Tile index of the correct (odd) tile; shown briefly after a miss or timeout so the player sees the answer */
    val correctHighlightIndex: Int? = null,
) {
    val isOver: Boolean get() = lives <= 0
    val grid: OddOneOutGrid get() = OddOneOutGrid(gridSize, tiles.first().palette, variant, oddIndex, oddLighten, oddDelta)
    val roundTimeRemainingMillis: Long
        get() = (roundStartedAtElapsed + roundTimeMillis - elapsedMillis).coerceAtLeast(0L)
}

/** Moves carry their exact run time: the reaction decides the score, a tick is too coarse for that. */
sealed interface OddOneOutMove {
    data class TapTile(val index: Int, val atElapsedMillis: Long) : OddOneOutMove
    data class NextRound(val atElapsedMillis: Long) : OddOneOutMove
}

class OddOneOutEngine(
    private val random: Random = Random.Default,
) : RealtimeGameRules<OddOneOutGame, OddOneOutMove> {

    fun newGame(difficulty: GameDifficulty): OddOneOutGame =
        startRound(OddOneOutGame(difficulty, difficultyConfig(difficulty).gridSize), round = 0)

    override fun apply(state: OddOneOutGame, move: OddOneOutMove): OddOneOutGame {
        if (state.isOver) return state
        return when (move) {
            is OddOneOutMove.TapTile -> tapTile(state, move)
            is OddOneOutMove.NextRound ->
                if (state.isRoundActive) state
                else startRound(state.copy(elapsedMillis = move.atElapsedMillis), state.round + 1)
        }
    }

    override fun tick(state: OddOneOutGame, deltaMillis: Long): OddOneOutGame {
        if (state.isOver) return state
        val next = state.copy(elapsedMillis = state.elapsedMillis + deltaMillis)
        val timedOut = next.isRoundActive && next.roundTimeRemainingMillis <= 0L
        return if (timedOut) loseLife(next, wrongIndex = null) else next
    }

    override fun isOver(state: OddOneOutGame): Boolean = state.isOver

    override fun score(state: OddOneOutGame): Long = state.score.toLong()

    private fun tapTile(state: OddOneOutGame, tap: OddOneOutMove.TapTile): OddOneOutGame {
        if (!state.isRoundActive) return state
        val tapped = state.copy(elapsedMillis = tap.atElapsedMillis)
        if (tap.index != state.oddIndex) return loseLife(tapped, wrongIndex = tap.index)
        val reaction = tap.atElapsedMillis - state.roundStartedAtElapsed
        val gained = roundScore(reaction, state.roundTimeMillis)
        return startRound(tapped.copy(score = state.score + gained), state.round + 1)
    }

    private fun loseLife(state: OddOneOutGame, wrongIndex: Int?) = state.copy(
        lives = state.lives - 1,
        isRoundActive = false,
        wrongIndex = wrongIndex,
        correctHighlightIndex = state.oddIndex,
    )

    private fun startRound(state: OddOneOutGame, round: Int): OddOneOutGame {
        val config = difficultyConfig(state.difficulty)
        val count = config.gridSize * config.gridSize
        val palette = TilePalette.entries[random.nextInt(TilePalette.entries.size)]
        val oddIndex = random.nextInt(count)
        return state.copy(
            round = round,
            tiles = List(count) { index -> OddOneOutTile(palette = palette, isOdd = index == oddIndex) },
            oddIndex = oddIndex,
            variant = if (random.nextBoolean()) OddTileVariant.COLOR else OddTileVariant.SHAPE,
            oddLighten = random.nextBoolean(),
            oddDelta = oddDelta(config, round),
            roundStartedAtElapsed = state.elapsedMillis,
            roundTimeMillis = roundTimeMillis(config, round),
            isRoundActive = true,
            wrongIndex = null,
            correctHighlightIndex = null,
        )
    }
}

/** Difficulty controls board size, how much time each round allows and how obvious the odd tile is. */
private data class DifficultyConfig(
    val gridSize: Int,
    val startRoundTimeMillis: Long,
    val minRoundTimeMillis: Long,
    val roundTimeStepMillis: Long,
    val startOddDelta: Float,
    val minOddDelta: Float,
)

private fun difficultyConfig(difficulty: GameDifficulty): DifficultyConfig = when (difficulty) {
    GameDifficulty.LOW -> DifficultyConfig(
        gridSize = 3,
        startRoundTimeMillis = 6000L,
        minRoundTimeMillis = 3200L,
        roundTimeStepMillis = 150L,
        startOddDelta = 0.42f,
        minOddDelta = 0.24f,
    )
    GameDifficulty.MEDIUM -> DifficultyConfig(
        gridSize = 4,
        startRoundTimeMillis = 4500L,
        minRoundTimeMillis = 2200L,
        roundTimeStepMillis = 150L,
        startOddDelta = 0.30f,
        minOddDelta = 0.14f,
    )
    GameDifficulty.HIGH -> DifficultyConfig(
        gridSize = 5,
        startRoundTimeMillis = 3500L,
        minRoundTimeMillis = 1500L,
        roundTimeStepMillis = 120L,
        startOddDelta = 0.22f,
        minOddDelta = 0.08f,
    )
}

/** Round time shrinks (down to a floor) as rounds progress, ramping up the pressure. */
private fun roundTimeMillis(config: DifficultyConfig, round: Int): Long =
    (config.startRoundTimeMillis - config.roundTimeStepMillis * round).coerceAtLeast(config.minRoundTimeMillis)

/** The odd tile gets harder to spot (smaller visual delta) as rounds progress, down to a floor. */
private fun oddDelta(config: DifficultyConfig, round: Int): Float {
    val roundsToFloor = 12
    val step = (config.startOddDelta - config.minOddDelta) / roundsToFloor
    return (config.startOddDelta - step * round).coerceAtLeast(config.minOddDelta)
}

/** More points the faster the odd tile is found, relative to the time this round allowed. */
private fun roundScore(reactionMillis: Long, roundTimeMillis: Long): Int {
    val speedFraction = (1f - reactionMillis.toFloat() / roundTimeMillis.toFloat()).coerceIn(0f, 1f)
    return (MIN_ROUND_SCORE + (BASE_ROUND_SCORE - MIN_ROUND_SCORE) * speedFraction).roundToInt()
}
