package org.lerchenflo.schneaggchatv3mp.games.domain.live

/** Tiles of the grid in one direction. A tile's number is row * [BOOM_GRID_SIZE] + column. */
const val BOOM_GRID_SIZE = 6

/** After [isAlive] ends a player is a ghost: no tile to stand on, but still a bomb every round. */
data class BoomPlayer(val userId: String, val tile: Int, val isAlive: Boolean)

/** [rings]: how many outer rings of the grid are gone. [isRingFalling]: one more goes when the round is over. */
data class BoomRound(val number: Int, val rings: Int, val isRingFalling: Boolean, val startsAt: Long, val endsAt: Long) {
    fun hasTile(tile: Int): Boolean = ringOf(tile) >= rings

    /** Where a player can go from [tile], without staying. */
    fun neighboursOf(tile: Int): Set<Int> = buildSet {
        val column = tile % BOOM_GRID_SIZE
        if (column > 0) add(tile - 1)
        if (column < BOOM_GRID_SIZE - 1) add(tile + 1)
        add(tile - BOOM_GRID_SIZE)
        add(tile + BOOM_GRID_SIZE)
    }.filter { it in 0 until BOOM_GRID_SIZE * BOOM_GRID_SIZE && hasTile(it) }.toSet()

    companion object {
        /** 0 for the outer ring, counting inwards. */
        fun ringOf(tile: Int): Int {
            val row = tile / BOOM_GRID_SIZE
            val column = tile % BOOM_GRID_SIZE
            return minOf(row, column, BOOM_GRID_SIZE - 1 - maxOf(row, column))
        }
    }
}

/** Everybody ends on [to]; it is not the [target] when somebody else was in the way. */
data class BoomStep(val userId: String, val from: Int, val target: Int, val to: Int) {
    val isBounced: Boolean get() = target != to
}

data class BoomBomb(val userId: String, val tile: Int)

/** What everybody had chosen in a round and what came of it. */
data class BoomReveal(
    val round: Int,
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

/** [rounds] survived; out in the same round is the same place. */
data class BoomStanding(val userId: String, val place: Int, val rounds: Int)

/** The whole choice for [round], a new one replaces it. [move]: null to stay. */
data class BoomChoice(val round: Int, val move: Int? = null, val bomb: Int? = null) : LiveMove

/** Boom Grid: everybody chooses in secret where to go and where to drop a bomb, then all of it happens at once. */
data class BoomGridMatch(
    /** Null only when the user came back into a lobby whose match is already over. */
    val round: BoomRound? = null,
    /** Before [reveal]. */
    val players: List<BoomPlayer> = emptyList(),
    val chosenUserIds: Set<String> = emptySet(),
    /** The own choice as the server knows it, only after coming back into a running round. */
    val ownChoice: BoomChoice? = null,
    /** Set while the round is over. */
    val reveal: BoomReveal? = null,
    /** Set when the match is over. */
    val end: BoomEnd? = null,
) : LiveMatch

/** [winnerId] null: a draw. */
data class BoomEnd(val winnerId: String?, val standings: List<BoomStanding>)
