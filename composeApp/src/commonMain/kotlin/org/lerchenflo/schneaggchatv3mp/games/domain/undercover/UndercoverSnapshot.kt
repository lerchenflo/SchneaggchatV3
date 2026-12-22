package org.lerchenflo.schneaggchatv3mp.games.domain.undercover

import kotlinx.serialization.Serializable

const val UNDERCOVER_SNAPSHOT_VERSION = 1

/** Persisted mid-game Undercover state; the winner only exists once the game is over, which is never saved. */
@Serializable
data class UndercoverSnapshot(
    val phase: UndercoverPhase,
    val setupPlayers: List<String>,
    val setupPlayerUserIds: Map<String, String> = emptyMap(),
    val setupMrWhiteCount: Int,
    val setupUndercoverCount: Int,
    val autoHideEnabled: Boolean,
    val autoHideSeconds: Int,
    val mrWhiteTipEnabled: Boolean,
    val wordPair: UndercoverWordPair,
    val players: List<UndercoverPlayer>,
    val currentRevealIndex: Int,
    val selectedStarterPlayerId: String?,
    val votingSelectedPlayerId: String?,
    val votingResult: UndercoverVotingResult?,
    val mrWhiteGuessInput: String,
    val mrWhiteGuessWasCorrect: Boolean?,
)
