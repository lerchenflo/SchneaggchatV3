package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CHOSEN_SETTINGS_VERSION
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChosenSettings
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChosenSettingsSlot

/** Reads them anew each time: a logout empties the saves, and the next user must not get the settings of the last one. */
class ChosenSettingsStore(private val saves: GameSaveRepository) {
    private val changes = Mutex()

    suspend fun load(): ChosenSettings =
        saves.load(ChosenSettingsSlot, ChosenSettings.serializer(), CHOSEN_SETTINGS_VERSION)?.data ?: ChosenSettings()

    suspend fun remember(gameWireId: String, key: String, value: String) = changes.withLock {
        val chosen = load().with(gameWireId, key, value)
        saves.saveAsync(ChosenSettingsSlot, ChosenSettings.serializer(), CHOSEN_SETTINGS_VERSION, GameDifficulty.MEDIUM, chosen)
    }
}
