package org.lerchenflo.schneaggchatv3mp.app.navigation

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.navigation3.runtime.NavKey
import io.github.lerchenflo.taptarget.tapTarget
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.settings.domain.NavigationBarEntry
import org.lerchenflo.schneaggchatv3mp.settings.domain.NavigationBarScreen

/** The tab a screen of the user's bar stands for, a key of [TOP_LEVEL_DESTINATIONS]. */
val NavigationBarScreen.route: NavKey
    get() = when (this) {
        NavigationBarScreen.EVENTS -> Route.Events()
        NavigationBarScreen.MAP -> Route.Schneaggmap()
        NavigationBarScreen.CHATS -> Route.ChatSelector
        NavigationBarScreen.GAMES -> Route.GamesSelector
        NavigationBarScreen.SETTINGS -> Route.SettingsScreen
    }

/**
 * The tabs in the user's order, for the bar and the pages. A hidden screen can still be opened (link,
 * push, the settings button); it is in the list until the user leaves it.
 */
fun getVisibleTopLevelDestinations(
    navigationBar: List<NavigationBarEntry>,
    selectedKey: NavKey,
    mobile: Boolean
): List<NavKey> =
    navigationBar
        .filter { it.visible || it.screen.route::class == selectedKey::class }
        .map { it.screen.route }
        .filter { mobile || TOP_LEVEL_DESTINATIONS[it]?.mobileOnly != true }

@Composable
fun BottomAppBar(
    destinations: List<NavKey>,
    selectedKey: NavKey,
    onSelectKey: (NavKey) -> Unit,
    badgeCounts: NavigationBadgeCounts,
    modifier: Modifier = Modifier
) {
    BottomAppBar(
        modifier = modifier
    ) {
        destinations.forEach { key ->
            val data = TOP_LEVEL_DESTINATIONS[key] ?: return@forEach
            val selected = key == selectedKey || key::class == selectedKey::class

            val badgeCount = data.badgeCount(badgeCounts)

            NavigationBarItem(
                modifier = Modifier.tapTarget(data.id),
                selected = selected,
                onClick = {
                    onSelectKey(key)
                },
                icon = {
                    BadgedBox(
                        badge = {
                            if (badgeCount > 0) {
                                Badge {
                                    Text(text = (badgeCount.toString()))
                                }
                            } else if (data.hasNews) {
                                Badge()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (selected) data.selectedIcon else data.unselectedIcon,
                            contentDescription = null
                        )
                    }
                },
                label = {
                    // Single line - long (translated) titles shrink instead of wrapping
                    Text(
                        text = stringResource(data.title),
                        maxLines = 1,
                        softWrap = false,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = 8.sp,
                            maxFontSize = LocalTextStyle.current.fontSize,
                            stepSize = 0.5.sp
                        )
                    )
                }
            )
        }
    }
}