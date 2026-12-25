package org.lerchenflo.schneaggchatv3mp.games.domain.live

/** Several random games in a row; who wins the most of them wins the party. */
data class LiveParty(
    /** The game that starts, runs or has just ended, counted from 1. */
    val number: Int,
    val total: Int,
    /** Drawn so far, the current one is the last. Null: this app version doesn't know the game. */
    val games: List<LiveGameId?>,
    /** Who won each finished game, empty: nobody. */
    val winnersOfGames: List<Set<String>>,
    /** Of everybody who has played along, also with 0. */
    val wins: Map<String, Int>,
    /** Server time the next countdown begins at the latest; null while a game runs and once the party is over. */
    val nextAt: Long?,
    /** Several share the victory. Null until the party is over. */
    val winnerIds: Set<String>?,
) {
    val isOver: Boolean get() = winnerIds != null

    /** Best first. A winner is always ahead: who has left can have more wins, but not win. */
    val standings: List<LivePartyStanding>
        get() {
            val bestFirst = compareByDescending<String> { it in winnerIds.orEmpty() }.thenByDescending { wins[it] ?: 0 }
            return wins.keys.sortedWith(bestFirst).map { userId ->
                val ahead = wins.keys.count { bestFirst.compare(it, userId) < 0 }
                LivePartyStanding(place = ahead + 1, userId = userId, wins = wins[userId] ?: 0)
            }
        }
}

/** Those with the same number of wins share the [place]. */
data class LivePartyStanding(val place: Int, val userId: String, val wins: Int)
