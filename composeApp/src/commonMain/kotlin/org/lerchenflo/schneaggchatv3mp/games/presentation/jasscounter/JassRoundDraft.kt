package org.lerchenflo.schneaggchatv3mp.games.presentation.jasscounter

import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JassConfig
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JassRound
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JassTeamRound

/** Longest number a points field takes; even many decks stay far below it. */
private const val MAX_POINT_DIGITS = 5

/** What is typed for one team in the round sheet; the texts stay raw until the round is saved. */
data class JassTeamDraft(
    val trickText: String = "",
    val weisText: String = "",
    val hasStoeck: Boolean = false,
    val isMatch: Boolean = false,
) {
    val weisPoints: Int get() = weisText.toIntOrNull() ?: 0
}

/** The open round sheet: a new round when [editIndex] is null, else the round at that index. */
data class JassRoundDraft(
    val editIndex: Int? = null,
    val entries: List<JassTeamDraft>,
) {
    /** The team that took every trick, if one is marked. */
    val matchTeam: Int? get() = entries.indexOfFirst { it.isMatch }.takeIf { it >= 0 }

    private val typedTrickPoints: List<Int?> get() = entries.map { it.trickText.toIntOrNull() }

    /** Auto mode: the team whose trick points are calculated, and the value; null when nothing is filled in. */
    fun autoFill(config: JassConfig): Pair<Int, Int>? = config.autoFill(typedTrickPoints, matchTeam)

    /** The finished round, or null while auto mode still misses trick points. */
    fun toRound(config: JassConfig): JassRound? {
        val trickPoints = config.completeTrickPoints(typedTrickPoints, matchTeam) ?: return null
        return JassRound(
            entries = entries.mapIndexed { index, entry ->
                JassTeamRound(
                    trickPoints = trickPoints[index],
                    weisPoints = entry.weisPoints,
                    hasStoeck = entry.hasStoeck,
                    isMatch = entry.isMatch,
                )
            }
        )
    }

    /** Only one team can take every trick, so marking one unmarks the others. */
    fun withMatchToggled(team: Int): JassRoundDraft {
        val turnOn = entries.getOrNull(team)?.isMatch == false
        return copy(entries = entries.mapIndexed { index, entry -> entry.copy(isMatch = turnOn && index == team) })
    }

    fun updateEntry(team: Int, change: (JassTeamDraft) -> JassTeamDraft) =
        if (team in entries.indices) copy(entries = entries.toMutableList().apply { set(team, change(get(team))) }) else this

    companion object {
        fun empty(teamCount: Int) = JassRoundDraft(entries = List(teamCount) { JassTeamDraft() })

        fun of(round: JassRound, index: Int) = JassRoundDraft(
            editIndex = index,
            entries = round.entries.map { entry ->
                JassTeamDraft(
                    trickText = entry.trickPoints.toString(),
                    weisText = if (entry.weisPoints > 0) entry.weisPoints.toString() else "",
                    hasStoeck = entry.hasStoeck,
                    isMatch = entry.isMatch,
                )
            }
        )
    }
}

/** Keeps only digits, short enough for any score. */
fun String.toPointsText(): String = filter { it.isDigit() }.take(MAX_POINT_DIGITS)
