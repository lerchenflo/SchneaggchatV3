package org.lerchenflo.schneaggchatv3mp.games.domain.live

enum class MazeDirection { UP, DOWN, LEFT, RIGHT }

enum class MazeRoundReason { CLEARED, CAUGHT, TIME }

/** The others are shown this much later than they are: their steps reach the device a bit late, here still in time. */
const val OTHERS_LATE_MILLIS = 150L

/** The snails run and eat, the ghosts hunt them. [userId] null: the computer. */
data class MazeActor(val id: Int, val userId: String?, val isRunner: Boolean, val startTile: Int)

/** From one tile to the next one, [millis] long from [at] on. [isWrap]: out on one side and in on the other. */
data class MazeStep(val from: Int, val to: Int, val at: Long, val millis: Long, val isWrap: Boolean)

/** Where somebody is, in tiles from the top left corner. [heading] null: stands still. */
data class MazePosition(val x: Float, val y: Float, val heading: MazeDirection?)

/** The walls, the same for the whole round. A tile's number is row * [columns] + column. */
data class Maze(val columns: Int, val rows: List<String>) {
    fun isWall(column: Int, row: Int): Boolean = rows.getOrNull(row)?.getOrNull(column) == WALL
    fun isDoor(column: Int, row: Int): Boolean = rows.getOrNull(row)?.getOrNull(column) == DOOR

    fun tilesWith(sign: Char): Set<Int> =
        rows.flatMapIndexed { row, signs -> signs.mapIndexedNotNull { column, it -> (row * columns + column).takeIf { _ -> it == sign } } }.toSet()

    fun positionAt(step: MazeStep, now: Long): MazePosition {
        val done = ((now - step.at).toFloat() / step.millis.coerceAtLeast(1)).coerceIn(0f, 1f)
        val column = step.from % columns
        val row = step.from / columns
        // Through the tunnel the way goes on over the edge, not back through the maze
        val byColumns = (step.to % columns - column).let { if (step.isWrap) -it.coerceIn(-1, 1) else it }
        val byRows = step.to / columns - row
        val heading = when {
            byColumns > 0 -> MazeDirection.RIGHT
            byColumns < 0 -> MazeDirection.LEFT
            byRows > 0 -> MazeDirection.DOWN
            byRows < 0 -> MazeDirection.UP
            else -> null
        }
        return MazePosition(column + byColumns * done, row + byRows * done, heading)
    }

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

/** Where the own actor turns as soon as there is a way. */
data class MazeTurn(val round: Int, val direction: MazeDirection) : LiveMove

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
    /** By actor: the running step and the next one, which comes a little early. */
    val steps: Map<Int, List<MazeStep>> = emptyMap(),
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

    /** The time to show [actor] at: the own one is never late. */
    fun shownTime(actor: MazeActor, ownUserId: String, now: Long): Long = if (actor.userId == ownUserId) now else now - OTHERS_LATE_MILLIS

    fun positionOf(actor: MazeActor, now: Long): MazePosition? {
        val maze = maze ?: return null
        val known = steps[actor.id].orEmpty()
        val step = known.lastOrNull { it.at <= now } ?: known.firstOrNull() ?: MazeStep(actor.startTile, actor.startTile, at = 0, millis = 1, isWrap = false)
        return maze.positionAt(step, now)
    }

    fun isShown(actor: MazeActor, now: Long): Boolean = actor.id !in outIds && now >= (backAt[actor.id] ?: 0)
}

data class MazeEnd(val winnerIds: List<String>, val standings: List<MazeStanding>)
