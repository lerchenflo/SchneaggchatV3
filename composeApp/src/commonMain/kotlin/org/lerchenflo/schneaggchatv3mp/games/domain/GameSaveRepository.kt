package org.lerchenflo.schneaggchatv3mp.games.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.KSerializer

/** Keeps one in-progress (or, for daily games, finished) run per game. */
interface GameSaveRepository {

    /**
     * The stored run, or null when there is none, it cannot be decoded, its
     * [schemaVersion] differs, or (daily games) it was taken on another day.
     * Unusable saves are removed.
     */
    suspend fun <T> load(game: GameSaveSlot, serializer: KSerializer<T>, schemaVersion: Int): GameSave<T>?

    /** [load] as a flow that follows every save and clear, e.g. for a 'continue' entry; unusable saves come as null. */
    fun <T> observe(game: GameSaveSlot, serializer: KSerializer<T>, schemaVersion: Int): Flow<GameSave<T>?>

    /** Fire-and-forget: also completes when called from ViewModel.onCleared(). */
    fun <T> saveAsync(
        game: GameSaveSlot,
        serializer: KSerializer<T>,
        schemaVersion: Int,
        difficulty: GameDifficulty,
        data: T,
    )

    /** Fire-and-forget like [saveAsync]; both land in call order. */
    fun clearAsync(game: GameSaveSlot)
}
