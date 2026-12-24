package org.lerchenflo.schneaggchatv3mp.games.domain.live

import kotlin.math.roundToInt

enum class MazeDirection { UP, DOWN, LEFT, RIGHT }

enum class MazeRoundReason { CLEARED, CAUGHT, TIME }

private const val RUNNER_TILE_MILLIS = 190f
private const val GHOST_TILE_MILLIS = 200f
private const val SCARED_GHOST_TILE_MILLIS = 320f

/** The snails run and eat, the ghosts hunt them. [userId] null: the computer. */
data class MazeActor(val id: Int, val userId: String?, val isRunner: Boolean)

/** Where somebody is, in tiles; a whole number is the middle of a tile. [heading] null: has not moved yet. */
data class MazePosition(val x: Float, val y: Float, val heading: MazeDirection? = null, val isFacingLeft: Boolean = false)

/** The walls, the same for the whole round. A tile's number is row * [columns] + column. */
data class Maze(val columns: Int, val rows: List<String>) {
    fun isWall(column: Int, row: Int): Boolean = rows.getOrNull(row)?.getOrNull(column) == WALL
    fun isDoor(column: Int, row: Int): Boolean = rows.getOrNull(row)?.getOrNull(column) == DOOR

    fun tilesWith(sign: Char): Set<Int> =
        rows.flatMapIndexed { row, signs -> signs.mapIndexedNotNull { column, it -> (row * columns + column).takeIf { _ -> it == sign } } }.toSet()

    /** The one the middle of somebody is on. */
    fun tileAt(position: MazePosition): Int = position.y.roundToInt() * columns + position.x.roundToInt().mod(columns)

    companion object {
        const val WALL = '#'
        const val DOOR = '='
        const val DOT = '.'
        const val BIG_DOT = 'o'
    }
}

/** [gained] in the last round, already part of [points]. */
data class MazeScore(val userId: String, val points: Int, val gained: Int)

data class MazeRoundEnd(val hasRunnersWon: Boolean, val reason: MazeRoundReason, val nextAt: Long?)

data class MazeStanding(val userId: String, val place: Int, val points: Int, val dots: Int, val catches: Int)

/** Schneaggman: some run through the maze and eat all dots, the others are ghosts and catch them. */
data class MazeMatch(
    val round: Int = 1,
    val rounds: Int = 1,
    val startsAt: Long = 0,
    val endsAt: Long = 0,
    /** Null only when the user came back into a lobby whose match is already over. */
    val maze: Maze? = null,
    val dots: Set<Int> = emptySet(),
    val bigDots: Set<Int> = emptySet(),
    val actors: List<MazeActor> = emptyList(),
    /** By actor, nobody is in here from being caught until they are back. */
    val tracks: Map<Int, SnailTrack> = emptyMap(),
    /** Null for who watches. */
    val ownPut: SnailPut? = null,
    /** Until then the ghosts are scared. */
    val powerUntil: Long = 0,
    val lives: Map<Int, Int> = emptyMap(),
    /** Caught, until then not in the maze. */
    val backAt: Map<Int, Long> = emptyMap(),
    val outIds: Set<Int> = emptySet(),
    val scores: List<MazeScore> = emptyList(),
    /** Set in the break after a round. */
    val roundEnd: MazeRoundEnd? = null,
    /** Set when the match is over. */
    val end: MazeEnd? = null,
) : LiveMatch {
    val dotsLeft: Int get() = dots.size + bigDots.size

    fun positionOf(actor: MazeActor, now: Long): MazePosition? = tracks[actor.id]?.at(now)

    /** How [actor] walks now. Null: nobody may walk. */
    fun walkingOf(actor: MazeActor, now: Long): Walking<MazeDirection>? {
        if (maze == null || roundEnd != null || end != null) return null
        val tileMillis = when {
            actor.isRunner -> RUNNER_TILE_MILLIS
            now < powerUntil -> SCARED_GHOST_TILE_MILLIS
            else -> GHOST_TILE_MILLIS
        }
        return Walking { place, direction, millis -> maze.walkCorridor(place, direction, millis / tileMillis, isGhost = !actor.isRunner) }
    }

    fun isShown(actor: MazeActor, now: Long): Boolean = actor.id !in outIds && now >= (backAt[actor.id] ?: 0)
}

data class MazeEnd(val winnerIds: List<String>, val standings: List<MazeStanding>)
