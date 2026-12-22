package org.lerchenflo.schneaggchatv3mp.games.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficultyRepository

/** Not stored on purpose: every app start begins with the default. */
class InMemoryGameDifficultyRepository : GameDifficultyRepository {
    private val _selected = MutableStateFlow(GameDifficulty.MEDIUM)
    override val selected: StateFlow<GameDifficulty> = _selected.asStateFlow()

    override fun select(difficulty: GameDifficulty) {
        _selected.value = difficulty
    }
}
