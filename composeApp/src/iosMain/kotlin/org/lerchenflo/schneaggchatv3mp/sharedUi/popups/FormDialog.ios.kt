package org.lerchenflo.schneaggchatv3mp.sharedUi.popups

import androidx.compose.ui.window.DialogProperties

/** iOS dialogs are laid out above the keyboard by default. */
internal actual fun formDialogProperties() = DialogProperties(
    dismissOnClickOutside = false,
    usePlatformDefaultWidth = false,
)
