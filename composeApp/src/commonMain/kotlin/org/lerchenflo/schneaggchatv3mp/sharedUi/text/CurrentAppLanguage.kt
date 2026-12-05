package org.lerchenflo.schneaggchatv3mp.sharedUi.text

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLocale
import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting

/**
 * The language the app's own texts use right now, read from the locale the string resources are
 * picked by (the app applies the saved language to it). Outside composables use
 * [org.lerchenflo.schneaggchatv3mp.utilities.device.LanguageService.getAppLanguage].
 */
@Composable
fun currentAppLanguage(): LanguageSetting =
    LanguageSetting.SYSTEM.resolve(systemLanguageTag = LocalLocale.current.toLanguageTag())
