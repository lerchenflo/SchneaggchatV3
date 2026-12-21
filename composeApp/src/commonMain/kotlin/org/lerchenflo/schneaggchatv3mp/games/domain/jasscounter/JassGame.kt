package org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter

import org.lerchenflo.schneaggchatv3mp.games.domain.GamePlayer

/** AUTO fills the trick points of the last open team with the rest of the round; FREE never does. */
enum class JassInputMode {
    AUTO,
    FREE,
}

data class JassConfig(
    val decks: Int,
    val target: Int,
    val inputMode: JassInputMode,
) {
    val roundPoints: Int get() = JASS_ROUND_POINTS_PER_DECK * decks
    val matchPoints: Int get() = JASS_MATCH_POINTS_PER_DECK * decks
}

data class JassTeam(
    val name: String,
    val players: List<GamePlayer>,
)

/** What one team scored in one round. */
data class JassTeamRound(
    val trickPoints: Int = 0,
    val weisPoints: Int = 0,
    val hasStoeck: Boolean = false,
    val isMatch: Boolean = false,
) {
    val total: Int get() = trickPoints + weisPoints + if (hasStoeck) JASS_STOECK_POINTS else 0
}

/** One played round; [entries] has one entry per team, in team order. */
data class JassRound(val entries: List<JassTeamRound>)

/**
 * A running Jass game. Immutable: every change returns a new game, so the ViewModel can keep it in
 * its state and a snapshot is a plain copy.
 */
data class JassGame(
    val config: JassConfig,
    val teams: List<JassTeam>,
    val rounds: List<JassRound> = emptyList(),
) {
    val teamTotals: List<Int>
        get() = teams.indices.map { team -> rounds.sumOf { it.entries.getOrNull(team)?.total ?: 0 } }

    /** The team with the most points once one reached the target; null before that and on a tie at the top. */
    val winnerIndex: Int?
        get() {
            val totals = teamTotals
            val best = totals.maxOrNull() ?: return null
            if (best < config.target) return null
            return totals.indexOf(best).takeIf { totals.count { it == best } == 1 }
        }

    val isOver: Boolean get() = winnerIndex != null

    fun withRound(round: JassRound) = copy(rounds = rounds + round)

    fun withRoundReplaced(index: Int, round: JassRound) =
        if (index in rounds.indices) copy(rounds = rounds.toMutableList().apply { set(index, round) }) else this

    fun withRoundRemoved(index: Int) =
        if (index in rounds.indices) copy(rounds = rounds.toMutableList().apply { removeAt(index) }) else this
}

/**
 * Auto mode: when exactly one team has no trick points typed in, returns that team's index and the
 * rest of the round; null otherwise or when the typed points already exceed the round.
 */
fun autoFilledTrickPoints(typedTrickPoints: List<Int?>, roundPoints: Int): Pair<Int, Int>? {
    val openIndex = typedTrickPoints.indexOfSingleNull() ?: return null
    val rest = roundPoints - typedTrickPoints.sumOf { it ?: 0 }
    return if (rest >= 0) openIndex to rest else null
}

/** Trick points of a Match: the [matchTeam] gets the Match value, every other team 0. */
fun matchTrickPoints(teamCount: Int, matchTeam: Int, config: JassConfig): List<Int> =
    List(teamCount) { if (it == matchTeam) config.matchPoints else 0 }

private fun List<Int?>.indexOfSingleNull(): Int? =
    indices.singleOrNull { this[it] == null }
