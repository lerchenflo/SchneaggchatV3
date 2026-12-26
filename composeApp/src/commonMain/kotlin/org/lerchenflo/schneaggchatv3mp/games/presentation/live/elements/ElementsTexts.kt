package org.lerchenflo.schneaggchatv3mp.games.presentation.live.elements

import androidx.compose.runtime.Composable
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsLevelName
import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage

/** The names of the levels come from the server. */
@Composable
internal fun ElementsLevelName.localized(): String = when (currentAppLanguage()) {
    LanguageSetting.GERMAN, LanguageSetting.VORI -> de
    LanguageSetting.ITALIAN -> it
    LanguageSetting.ENGLISH, LanguageSetting.SYSTEM -> en
}
