package org.lerchenflo.schneaggchatv3mp.games.domain.schneaggahus

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty

const val SCHNEAGGHUS_MAX_LIVES = 3

/** How long a delivery stays in [SchneaggaHusGame.feedback], i.e. how long its pulse is shown. */
const val FEEDBACK_DURATION_MS = 900L

/** All times are run time (ms), never wall-clock. */
data class SchneaggaHusGame(
    val difficulty: GameDifficulty,
    val gridWidth: Int,
    val gridHeight: Int,
    val spawn: Position,
    val trackList: List<TrackTile>,
    val schneagghusList: List<Schneaggahus>,
    val schneaggList: List<Schneagg> = emptyList(),
    val score: Int = 0,
    val lives: Int = SCHNEAGGHUS_MAX_LIVES,
    val elapsedMillis: Long = 0L,
    val nextSchneaggId: Int = 0,
    val nextSpawnAtElapsed: Long = 0L,
    /** Spawn gap multiplier driven by how well the player is doing; carried across waves and saves. */
    val pace: Float = PACE_START,
    /** Current wave, starting at 1. */
    val wave: Int = 1,
    /** How many schneaggs this wave sends in total. */
    val waveSnailTotal: Int = 0,
    /** How many of them already arrived somewhere, right or wrong. */
    val waveDelivered: Int = 0,
    /** Pre-rolled colors still to spawn this wave; the head is the next one. */
    val upcoming: List<HouseColor> = emptyList(),
    /** Start of the current wave; drives the wave banner fade. */
    val waveStartedAtElapsed: Long = 0L,
    /** When the next wave starts; non-null only during the break between waves. */
    val intermissionUntilElapsed: Long? = null,
    /** Recent deliveries for the house pulse / floating points; pruned on every tick. */
    val feedback: List<DeliveryFeedback> = emptyList(),
) {
    val isOver: Boolean get() = lives <= 0
    val isIntermission: Boolean get() = intermissionUntilElapsed != null
}

/**
 * Identity colors shared by houses and schneaggs. Ordered so each color differs as much as
 * possible from the ones before it: a map with N houses uses the first N, so the look-alike
 * pairs (blue / cyan, red / orange / pink) only meet on the biggest maps.
 * Saves store [argb], so changing a value makes older saves lose that color.
 */
enum class HouseColor(val argb: Int) {
    RED(0xFFEF5350.toInt()),
    BLUE(0xFF42A5F5.toInt()),
    YELLOW(0xFFFFCA28.toInt()),
    PURPLE(0xFFAB47BC.toInt()),
    GREEN(0xFF66BB6A.toInt()),
    CYAN(0xFF26C6DA.toInt()),
    ORANGE(0xFFFF7043.toInt()),
    PINK(0xFFEC407A.toInt());

    companion object {
        fun ofArgb(argb: Int): HouseColor = entries.firstOrNull { it.argb == argb } ?: RED
    }
}

@Serializable
data class Position(
    val x: Int,
    val y: Int
) {
    fun step(direction: DIRECTION): Position = Position(x + direction.dx, y + direction.dy)
}

/**
 * One schneagg sitting on exactly one tile. [progress] runs from 0 at the middle
 * of the [entry] side to 1 at the middle of the [exit] side. The exit is locked
 * the moment the schneagg enters the tile, so a switch only counts when it was
 * set before the schneagg reached it.
 */
data class Schneagg(
    val id: Int,
    val color: HouseColor,
    val tile: Position,
    val entry: DIRECTION,
    val exit: DIRECTION,
    val progress: Float,
)

data class Schneaggahus(
    val position: Position,
    val color: HouseColor
)

/** A schneagg just arrived at the house on [position]; shown briefly as a pulse. */
data class DeliveryFeedback(
    val position: Position,
    val correct: Boolean,
    /** Points awarded, 0 for a wrong delivery. */
    val points: Int,
    val atElapsedMillis: Long,
)

/**
 * One track tile. [entry] is the side the rail comes in from; movement always
 * leaves through the active exit. Tiles with more than one exit are switches
 * the player can toggle.
 */
@Serializable
data class TrackTile(
    val position: Position,
    val entry: DIRECTION,
    val exits: List<DIRECTION>,
    val activeExit: Int = 0,
) {
    val isSwitch: Boolean get() = exits.size > 1
    val exit: DIRECTION get() = exits[activeExit]
}

/** Screen directions: y grows downwards, angles are clockwise with 0° pointing east. */
enum class DIRECTION(val dx: Int, val dy: Int, val angleDeg: Float) {
    NORTH(0, -1, -90f),
    EAST(1, 0, 0f),
    SOUTH(0, 1, 90f),
    WEST(-1, 0, 180f);

    fun opposite(): DIRECTION = when (this) {
        NORTH -> SOUTH
        EAST -> WEST
        SOUTH -> NORTH
        WEST -> EAST
    }

    fun turnLeft(): DIRECTION = when (this) {
        NORTH -> WEST
        WEST -> SOUTH
        SOUTH -> EAST
        EAST -> NORTH
    }

    fun turnRight(): DIRECTION = when (this) {
        NORTH -> EAST
        EAST -> SOUTH
        SOUTH -> WEST
        WEST -> NORTH
    }
}
