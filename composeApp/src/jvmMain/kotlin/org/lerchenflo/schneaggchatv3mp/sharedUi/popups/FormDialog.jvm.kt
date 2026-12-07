package org.lerchenflo.schneaggchatv3mp.sharedUi.popups

import androidx.compose.ui.window.DialogProperties

/** Desktop has no on-screen keyboard to keep away from. */
internal actual fun formDialogProperties() = DialogProperties(
    dismissOnClickOutside = false,
    usePlatformDefaultWidth = false,
)
