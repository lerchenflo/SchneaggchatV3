package org.lerchenflo.schneaggchatv3mp.games.presentation.jasscounter

import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JassConfig
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JassInputMode
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JassRound
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JassTeamRound
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.autoFilledTrickPoints
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.matchTrickPoints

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

    /** Auto mode: the team whose trick points are calculated, and the value; null when nothing is filled in. */
    fun autoFill(config: JassConfig): Pair<Int, Int>? {
        if (config.inputMode != JassInputMode.AUTO || matchTeam != null) return null
        return autoFilledTrickPoints(entries.map { it.trickText.toIntOrNull() }, config.roundPoints)
    }

    /** The finished round, or null while auto mode still misses trick points. */
    fun toRound(config: JassConfig): JassRound? {
        val trickPoints = trickPoints(config) ?: return null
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

    private fun trickPoints(config: JassConfig): List<Int>? {
        matchTeam?.let { return matchTrickPoints(entries.size, it, config) }
        val autoFill = autoFill(config)
        return entries.mapIndexed { index, entry ->
            entry.trickText.toIntOrNull()
                ?: autoFill?.takeIf { it.first == index }?.second
                // Free mode counts an empty field as 0; auto mode needs every team but one typed in
                ?: if (config.inputMode == JassInputMode.FREE) 0 else return null
        }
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
