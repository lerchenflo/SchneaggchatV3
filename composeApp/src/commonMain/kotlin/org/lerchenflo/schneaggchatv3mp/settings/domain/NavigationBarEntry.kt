package org.lerchenflo.schneaggchatv3mp.settings.domain

/** A screen of the bottom navigation, in the default order. The name is the wire value. */
enum class NavigationBarScreen(val visibleByDefault: Boolean = true) {
    EVENTS,
    MAP,

    /** The start screen: it can be moved, but never hidden. */
    CHATS,
    GAMES,

    /** The chat list has its own settings button, so this one is extra. */
    SETTINGS(visibleByDefault = false);

    companion object {
        fun fromName(name: String): NavigationBarScreen? = entries.firstOrNull { it.name == name }
    }
}

/** A screen in the user's bottom navigation; the order of the list is the order of the bar. */
data class NavigationBarEntry(
    val screen: NavigationBarScreen,
    val visible: Boolean,
)

val DEFAULT_NAVIGATION_BAR: List<NavigationBarEntry> =
    NavigationBarScreen.entries.map { NavigationBarEntry(screen = it, visible = it.visibleByDefault) }

/** Only the chats must stay; with nothing else switched on, the bar is not shown. */
const val MIN_VISIBLE_NAVIGATION_BAR_SCREENS = 1

/** Whether the visible [screen] may be switched off: never the chats, and not when too few would be left. */
fun List<NavigationBarEntry>.canHide(screen: NavigationBarScreen): Boolean =
    screen != NavigationBarScreen.CHATS && count { it.visible } > MIN_VISIBLE_NAVIGATION_BAR_SCREENS

/**
 * Makes a stored bar usable in this app version: every screen once (one that is missing, e.g. new in
 * this version, goes to the end), the chats visible, and never fewer than
 * [MIN_VISIBLE_NAVIGATION_BAR_SCREENS] visible screens.
 */
fun List<NavigationBarEntry>.toValidNavigationBar(): List<NavigationBarEntry> {
    val stored = distinctBy { it.screen }
    val missing = DEFAULT_NAVIGATION_BAR.filter { default -> stored.none { it.screen == default.screen } }
    val bar = (stored + missing).map { if (it.screen == NavigationBarScreen.CHATS) it.copy(visible = true) else it }

    if (bar.count { it.visible } >= MIN_VISIBLE_NAVIGATION_BAR_SCREENS) return bar
    return bar.map { it.copy(visible = it.screen.visibleByDefault) }
}
