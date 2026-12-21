package org.lerchenflo.schneaggchatv3mp.games.presentation.jasscounter

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.games.domain.GamePlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JassConfig
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JassGame
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JassInputMode
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JassRound
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JassTeam
import org.lerchenflo.schneaggchatv3mp.games.domain.jasscounter.JassTeamRound

/** Bump whenever the layout of [JassCounterSnapshot] changes; older saves are then discarded. */
const val JASS_COUNTER_SNAPSHOT_VERSION = 1

/** A running Jass game; the totals are derived from the rounds, so they are not stored. */
@Serializable
data class JassCounterSnapshot(
    val decks: Int,
    val target: Int,
    val inputMode: JassInputMode,
    val teams: List<JassTeamSnapshot>,
    val rounds: List<List<JassTeamRoundSnapshot>>,
)

@Serializable
data class JassTeamSnapshot(
    val name: String,
    val players: List<JassPlayerSnapshot>,
)

@Serializable
data class JassPlayerSnapshot(
    val name: String,
    val userId: String? = null,
)

@Serializable
data class JassTeamRoundSnapshot(
    val trickPoints: Int,
    val weisPoints: Int = 0,
    val hasStoeck: Boolean = false,
    val isMatch: Boolean = false,
)

fun JassGame.toSnapshot() = JassCounterSnapshot(
    decks = config.decks,
    target = config.target,
    inputMode = config.inputMode,
    teams = teams.map { team ->
        JassTeamSnapshot(
            name = team.name,
            players = team.players.map { JassPlayerSnapshot(name = it.name, userId = it.userId) },
        )
    },
    rounds = rounds.map { round ->
        round.entries.map {
            JassTeamRoundSnapshot(
                trickPoints = it.trickPoints,
                weisPoints = it.weisPoints,
                hasStoeck = it.hasStoeck,
                isMatch = it.isMatch,
            )
        }
    },
)

/** Null when the save does not fit its own teams; the setup is shown then. */
fun JassCounterSnapshot.toGameOrNull(): JassGame? {
    if (teams.isEmpty() || rounds.any { it.size != teams.size }) return null
    return JassGame(
        config = JassConfig(decks = decks, target = target, inputMode = inputMode),
        teams = teams.map { team ->
            JassTeam(name = team.name, players = team.players.map { GamePlayer(name = it.name, userId = it.userId) })
        },
        rounds = rounds.map { round ->
            JassRound(
                entries = round.map {
                    JassTeamRound(
                        trickPoints = it.trickPoints,
                        weisPoints = it.weisPoints,
                        hasStoeck = it.hasStoeck,
                        isMatch = it.isMatch,
                    )
                }
            )
        },
    )
}
