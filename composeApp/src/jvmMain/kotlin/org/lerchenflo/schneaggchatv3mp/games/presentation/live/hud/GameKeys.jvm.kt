package org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud

import java.awt.Component
import java.awt.Container
import java.awt.KeyboardFocusManager

internal actual fun giveKeysToWindowContent() {
    val window = KeyboardFocusManager.getCurrentKeyboardFocusManager().focusedWindow ?: return
    if (window.focusOwner?.listensToKeys() == true) return
    window.findKeyListener()?.requestFocusInWindow()
}

private fun Component.listensToKeys(): Boolean = keyListeners.isNotEmpty()

private fun Component.findKeyListener(): Component? {
    if (listensToKeys()) return this
    return (this as? Container)?.components?.firstNotNullOfOrNull { it.findKeyListener() }
}
