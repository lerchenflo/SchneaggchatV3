package org.lerchenflo.schneaggchatv3mp.appupdate.presentation

import org.jetbrains.compose.resources.getString
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.update_popup_close_app
import schneaggchatv3mp.composeapp.generated.resources.update_popup_message
import schneaggchatv3mp.composeapp.generated.resources.update_popup_skip
import schneaggchatv3mp.composeapp.generated.resources.update_popup_title
import schneaggchatv3mp.composeapp.generated.resources.update_popup_update

/** Texts of the native update popup (`UpdateRequiredPopup.swift`). */
data class UpdatePopupTexts(
    val title: String,
    val message: String,
    val closeApp: String,
    val update: String,
    val skip: String,
)

/** Called from Swift, which can't read the shared string resources itself. Uses the app language. */
suspend fun loadUpdatePopupTexts(): UpdatePopupTexts = UpdatePopupTexts(
    title = getString(Res.string.update_popup_title),
    message = getString(Res.string.update_popup_message),
    closeApp = getString(Res.string.update_popup_close_app),
    update = getString(Res.string.update_popup_update),
    skip = getString(Res.string.update_popup_skip),
)
