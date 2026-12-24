package org.lerchenflo.schneaggchatv3mp.games.domain.live

/** The grid of a server that knows only one size. */
const val BOOM_GRID_SMALLEST_SIZE = 6

/** After [isAlive] ends a player is a ghost: no tile to stand on, but still a bomb every turn, until the next round. */
data class BoomPlayer(val userId: String, val tile: Int, val isAlive: Boolean)

/**
 * One grid, played until one is left; the match has [count] of them. In every [turn] everybody makes a step
 * and drops a bomb, [startsAt] and [endsAt] are those of the turn.
 * [gridSize]: tiles in one direction, more for more players; a tile's number is row * [gridSize] + column.
 * [rings]: how many outer rings of the grid are gone. [isRingFalling]: one more goes when the turn is over.
 */
data class BoomRound(
    val number: Int,
    val count: Int,
    val turn: Int,
    val gridSize: Int,
    val rings: Int,
    val isRingFalling: Boolean,
    val startsAt: Long,
    val endsAt: Long,
) {
    fun isTurn(round: Int, turn: Int): Boolean = round == number && turn == this.turn

    val tiles: List<Int> get() = (0 until gridSize * gridSize).filter(::hasTile)

    fun hasTile(tile: Int): Boolean = ringOf(tile) >= rings

    fun columnOf(tile: Int): Int = tile % gridSize

    fun rowOf(tile: Int): Int = tile / gridSize

    /** Where a player can go from [tile], without staying. */
    fun neighboursOf(tile: Int): Set<Int> = buildSet {
        if (columnOf(tile) > 0) add(tile - 1)
        if (columnOf(tile) < gridSize - 1) add(tile + 1)
        add(tile - gridSize)
        add(tile + gridSize)
    }.filter { it in 0 until gridSize * gridSize && hasTile(it) }.toSet()

    /** 0 for the outer ring, counting inwards. */
    fun ringOf(tile: Int): Int = minOf(rowOf(tile), columnOf(tile), gridSize - 1 - maxOf(rowOf(tile), columnOf(tile)))
}

/** Everybody ends on [to]; it is not the [target] when somebody else was in the way. */
data class BoomStep(val userId: String, val from: Int, val target: Int, val to: Int) {
    val isBounced: Boolean get() = target != to
}

data class BoomBomb(val userId: String, val tile: Int)

/** What everybody had chosen in a turn and what came of it. */
data class BoomReveal(
    val round: Int,
    val turn: Int,
    val steps: List<BoomStep>,
    val bombs: List<BoomBomb>,
    val hitUserIds: Set<String>,
    val isRingFalling: Boolean,
    val fallenUserIds: Set<String>,
    /** Left the match. */
    val leftUserIds: Set<String>,
) {
    val outUserIds: Set<String> get() = hitUserIds + fallenUserIds + leftUserIds
}

/** [points] of all rounds: in each one as many as were out before. */
data class BoomStanding(val userId: String, val place: Int, val points: Int)

/** The whole choice for a [turn], a new one replaces it. [move]: null to stay. */
data class BoomChoice(val round: Int, val turn: Int, val move: Int? = null, val bomb: Int? = null) : LiveMove

/** Boom Grid: everybody chooses in secret where to go and where to drop a bomb, then all of it happens at once. */
data class BoomGridMatch(
    /** Null only when the user came back into a lobby whose match is already over. */
    val round: BoomRound? = null,
    /** Before [reveal]. */
    val players: List<BoomPlayer> = emptyList(),
    val chosenUserIds: Set<String> = emptySet(),
    /** The own choice as the server knows it, only after coming back into a running turn. */
    val ownChoice: BoomChoice? = null,
    /** Set while the turn is over. */
    val reveal: BoomReveal? = null,
    /** Set when the match is over. */
    val end: BoomEnd? = null,
) : LiveMatch

/** [winnerIds] has everybody with the most points, nobody when there are none. */
data class BoomEnd(val winnerIds: Set<String>, val standings: List<BoomStanding>)
