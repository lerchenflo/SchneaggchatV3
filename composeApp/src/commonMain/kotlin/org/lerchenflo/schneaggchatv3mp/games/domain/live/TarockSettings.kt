package org.lerchenflo.schneaggchatv3mp.games.domain.live

/** Whether the game and announcements can be doubled. */
const val DOUBLING_SETTING = "doubling"

/** Followed by the name of a [TarockContract]: whether it can be bid. */
private const val CONTRACT_SETTING_PREFIX = "contract_"

/** The Tarock game this setting switches on and off, null for every other setting. */
val LiveSettingSpec.switchedContract: TarockContract?
    get() = if (key.startsWith(CONTRACT_SETTING_PREFIX)) TarockContract.entries.find { it.name == key.removePrefix(CONTRACT_SETTING_PREFIX) } else null
