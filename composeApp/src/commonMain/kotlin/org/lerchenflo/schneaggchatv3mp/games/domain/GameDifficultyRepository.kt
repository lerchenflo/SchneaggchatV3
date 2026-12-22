package org.lerchenflo.schneaggchatv3mp.games.domain

import kotlinx.coroutines.flow.StateFlow

/** The difficulty picked for the next run, shared by all games. */
interface GameDifficultyRepository {
    val selected: StateFlow<GameDifficulty>

    fun select(difficulty: GameDifficulty)
}
