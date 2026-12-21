package org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveSlot

const val SCHNEAGGGUESS_SAVE_VERSION = 1

/**
 * The one unfinished region game, saved apart from GameId.SCHNEAGGGUESS: that slot is a daily
 * one and would drop the game at midnight. The daily itself needs no save, the server resumes it.
 */
object SchneaggguessRegionSaveSlot : GameSaveSlot {
    // Part of the stored key: never change it once shipped
    override val saveKey: String = "schneaggguess_region"
    override val daily: Boolean = false
}

/** [roundElapsedMillis]: time already spent on the current round's photo, so a resumed round goes on from there. */
@Serializable
data class SchneaggguessSnapshot(
    val game: SchneaggguessGame,
    val roundElapsedMillis: Long,
)
