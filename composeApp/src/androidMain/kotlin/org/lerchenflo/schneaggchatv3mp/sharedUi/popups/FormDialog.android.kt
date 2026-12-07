package org.lerchenflo.schneaggchatv3mp.sharedUi.popups

import androidx.compose.ui.window.DialogProperties

/**
 * Without `decorFitsSystemWindows = false` Android moves the whole dialog window up for the focused
 * field, again with every typed letter: typing lags and the buttons end up behind the keyboard.
 */
internal actual fun formDialogProperties() = DialogProperties(
    dismissOnClickOutside = false,
    usePlatformDefaultWidth = false,
    decorFitsSystemWindows = false,
)
