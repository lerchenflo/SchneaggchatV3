package org.lerchenflo.schneaggchatv3mp.games.domain.live

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveSlot

private const val BOT_LEVEL_SETTING = "botLevel"
private const val HARD_BOTS = "HARD"

/** Where [ChosenSettings] are kept. */
object ChosenSettingsSlot : GameSaveSlot {
    // Part of the stored key: never change it once shipped
    override val saveKey: String = "live_lobby_settings"
    override val daily: Boolean = false
}

const val CHOSEN_SETTINGS_VERSION = 1

/** What the user set in their own lobbies, for each game (its wire id) the value of each setting. */
@Serializable
data class ChosenSettings(val byGame: Map<String, Map<String, String>> = emptyMap()) {

    fun with(gameWireId: String, key: String, value: String): ChosenSettings =
        copy(byGame = byGame + (gameWireId to byGame[gameWireId].orEmpty() + (key to value)))

    /** Only what [game] still offers: the server refuses all of them for a single one it doesn't know. */
    fun offeredBy(game: LiveGameInfo): Map<LiveSettingSpec, String> {
        val chosen = game.ownDefaults + byGame[game.wireId].orEmpty()
        return game.settings.mapNotNull { spec -> chosen[spec.key]?.takeIf(spec::offers)?.let { spec to it } }.toMap()
    }
}

/** Instead of the server's, until the user picks something else. */
private val LiveGameInfo.ownDefaults: Map<String, String>
    get() = when (gameId) {
        LiveGameId.JASS_LIVE, LiveGameId.TAROCK_LIVE, LiveGameId.SCHNEAGGO_LIVE -> mapOf(BOT_LEVEL_SETTING to HARD_BOTS)
        else -> emptyMap()
    }
