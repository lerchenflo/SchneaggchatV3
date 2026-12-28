package org.lerchenflo.schneaggchatv3mp.games.domain.live

/** Whether the game and announcements can be doubled. */
const val DOUBLING_SETTING = "doubling"

/** Followed by the name of a [TarockContract]: whether it can be bid. */
private const val CONTRACT_SETTING_PREFIX = "contract_"

/**
 * The Tarock game this setting switches on and off, null for every other setting and for a game this app doesn't know.
 * Keywords: setting, contract, game, switch, lobby, tarock
 */
val LiveSettingSpec.switchedContract: TarockContract?
    get() = if (key.startsWith(CONTRACT_SETTING_PREFIX)) TarockContract.entries.find { it.name == key.removePrefix(CONTRACT_SETTING_PREFIX) } else null

/**
 * Whether the game of this setting can be bid with the lobby's [settings]. One the lobby says nothing about can be.
 * Keywords: setting, contract, enabled, allowed, lobby, tarock
 */
fun LiveSettingSpec.isContractOn(settings: Map<String, String>): Boolean = settings[key]?.toBoolean() ?: true
