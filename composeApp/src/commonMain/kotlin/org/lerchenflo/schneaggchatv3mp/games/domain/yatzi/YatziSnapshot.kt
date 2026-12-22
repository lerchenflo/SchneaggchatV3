package org.lerchenflo.schneaggchatv3mp.games.domain.yatzi

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.games.domain.GamePlayer

const val YATZI_SNAPSHOT_VERSION = 1

@Serializable
data class YatziPlayerSnapshot(
    val name: String,
    val scores: Map<YatziCategory, Int>,
    val userId: String? = null,
)

@Serializable
data class YatziDieSnapshot(
    val value: Int,
    val isKept: Boolean,
)

/** Persisted mid-game Yatzi state; potential scores are recalculated from the dice on restore. */
@Serializable
data class YatziSnapshot(
    val players: List<YatziPlayerSnapshot>,
    val currentPlayerIndex: Int,
    val currentRollCount: Int,
    val dice: List<YatziDieSnapshot>,
)

fun YatziGame.toSnapshot() = YatziSnapshot(
    players = players.map { YatziPlayerSnapshot(name = it.player.name, scores = it.scores, userId = it.player.userId) },
    currentPlayerIndex = currentPlayerIndex,
    currentRollCount = currentRollCount,
    dice = dice.map { YatziDieSnapshot(value = it.value, isKept = it.isKept) },
)

/** Null when the save holds no players. */
fun YatziSnapshot.toGame(): YatziGame? {
    if (players.isEmpty()) return null
    return YatziGame(
        players = players.map {
            YatziPlayer(player = GamePlayer(name = it.name, userId = it.userId), scores = it.scores)
        },
        currentPlayerIndex = currentPlayerIndex.coerceIn(0, players.lastIndex),
        currentRollCount = currentRollCount,
        dice = dice.map { YatziDie(value = it.value, isKept = it.isKept) },
    )
}
