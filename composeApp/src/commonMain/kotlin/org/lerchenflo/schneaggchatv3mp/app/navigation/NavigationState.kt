package org.lerchenflo.schneaggchatv3mp.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.savedstate.compose.serialization.serializers.MutableStateSerializer
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import org.lerchenflo.schneaggchatv3mp.sharedUi.touchableWhile
import kotlin.reflect.KClass

class NavigationState(
    val homeRoute: NavKey,
    topLevelRoute: MutableState<NavKey>,
    val backStacks: Map<NavKey, NavBackStack<NavKey>>
) {
    var topLevelRoute by topLevelRoute //Make mutablestate observable

    // The pager gives every tab its own NavDisplay, and a NavDisplay only handles system back
    // while its own stack has more than one entry. At a non-home tab root nothing handles back,
    // so App.kt installs a BackHandler on this condition to return to the home tab.
    val backExitsToHome: Boolean
        get() = topLevelRoute != homeRoute && (backStacks[topLevelRoute]?.size ?: 1) <= 1

    // True at the chat selector itself or an auth screen (home tab, nothing pushed on top) - no NavDisplay
    // handles back here either, so App.kt uses this to arm a "press back again to exit" prompt
    // instead of closing immediately.
    val atHomeRoot: Boolean
        get() = topLevelRoute == homeRoute && (backStacks[homeRoute]?.size ?: 1) <= 1

    val currentRoute: NavKey
        get() = backStacks[topLevelRoute]?.lastOrNull() ?: topLevelRoute

    // True while an auth-flow screen (auto-login, login, sign-up, email check) is visible - those
    // screens establish the session themselves, so nothing has to restore it for them.
    val isOnAuthFlow: Boolean
        get() = currentRoute::class in authFlowRoutes

    // A popup route (see dialogRoutes) is drawn over the screen below, so the nav bar (and the
    // onboarding tour) follow that screen
    val currentScreenRoute: NavKey
        get() = backStacks[topLevelRoute]?.lastOrNull { it::class !in dialogRoutes } ?: topLevelRoute

    val showNavBar: Boolean
        get() = currentScreenRoute::class !in hiddenNavBarRoutes

    val enableSwipeNavigation: Boolean
        get() {
            return showNavBar && (backStacks[topLevelRoute]?.size ?: 1) <= 1 && currentRoute::class != Route.Schneaggmap::class
        }
}


@Composable
fun rememberNavigationState(
    startRoute: NavKey,
    homeRoute: NavKey,
    topLevelRoutes: Set<NavKey>
): NavigationState {
    val topLevelRoute = rememberSerializable(
        homeRoute, topLevelRoutes,
        configuration = backStackConfiguration,
        serializer = MutableStateSerializer(PolymorphicSerializer(NavKey::class))
    ) {
        mutableStateOf(homeRoute)
    }

    val backStacks = topLevelRoutes.associateWith { key ->
        // The home tab's backstack starts with startRoute (e.g. AutoLoginCredChecker)
        // so it is shown first. All other tab backstacks start with their own key as usual.
        val initialEntry = if (key == homeRoute) startRoute else key
        rememberNavBackStack(
            configuration = backStackConfiguration,
            initialEntry
        )
    }

    return remember(startRoute, homeRoute, topLevelRoute) {
        NavigationState(
            homeRoute = homeRoute,
            topLevelRoute = topLevelRoute,
            backStacks = backStacks
        )
    }

}

/**
 * Closes a top-level tab: drops its backstack and re-adds the tab route with all-default
 * arguments. Used when `exitPreviousScreen` leaves a tab whose root carried flow-specific args
 * (the map's `currentlyEditedEvent`, the events tab's `selectedEvent`, ...) - the fresh NavKey
 * gives the tab a new NavEntry, so the screen and its ViewModel are recreated on the next visit
 * instead of resurrecting the old state.
 *
 * Skipped when the root is a different route class than the tab key - the home tab legitimately
 * starts on the auth flow (`AutoLoginCredChecker`), which must not be rewritten.
 */
fun NavigationState.resetTabRoot(tabKey: NavKey) {
    val stack = backStacks[tabKey] ?: return
    val root = stack.firstOrNull() ?: return
    if (root::class != tabKey::class) return
    // Already at the bare tab root - removing and re-adding an equal key would destroy and rebuild
    // the NavEntry (new ViewModelStore, and any ModalBottomSheet it hosts torn down mid-flight)
    // for no state change at all.
    if (stack.size == 1 && root == tabKey) return
    while (stack.size > 1) stack.removeAt(stack.size - 1)
    // Replace in place rather than remove-then-re-add, so the entry is swapped in a single step.
    // Tab keys are the all-default instances: Route.Schneaggmap(), Route.Events().
    if (root != tabKey) stack[0] = tabKey
}

/**
 * Resets every tab to its bare root, e.g. when the session ends. Pops the sub-screens of the tabs
 * that are not visible too, so their ViewModels are cleared instead of surviving into the next
 * account's session with the old account's state.
 */
fun NavigationState.resetAllTabs() {
    backStacks.keys.forEach { resetTabRoot(it) }
}

/**
 * Closes every open sheet or dialog (see [dialogRoutes]) on all tabs, so none stays open behind the
 * next screen or on a hidden tab: back leads to the screen below it. A sheet that was built again on
 * the way back could stay visible but ignore taps (the old event edit popup, 2026-08-27).
 */
fun NavigationState.closePopups() {
    backStacks.values.forEach { stack -> stack.removeAll { it::class in dialogRoutes } }
}

/**
 * Selects the home tab (chat list) for a route that only lives there (see [homeTabOnlyRoutes]),
 * cleared down to its root when it comes from another tab: a chat opened from the map or the
 * events tab then lands on the chat tab instead of on that tab's own stack, back goes to the
 * chat list, and the same chat is never open on two tabs at once.
 */
fun NavigationState.selectHomeTabFor(destination: NavKey) {
    if (destination::class !in homeTabOnlyRoutes || topLevelRoute == homeRoute) return
    resetTabRoot(homeRoute)
    topLevelRoute = homeRoute
}

/**
 * Sends the app back through the startup auth flow: the home tab is reset to
 * `AutoLoginCredChecker` and selected, which then routes to login, email verification or the
 * chat selector just like a cold start.
 */
fun NavigationState.restartAuthFlow() = openAuthScreen(Route.AutoLoginCredChecker)

/**
 * Shows an auth-flow screen as the only entry of the home tab: without a usable session, back must
 * not lead to the chat selector. Every other tab is reset too, so none keeps a sub-screen - and its
 * ViewModel - of the old account.
 */
fun NavigationState.openAuthScreen(route: NavKey) {
    resetAllTabs()
    backStacks[homeRoute]?.let { stack ->
        stack.clear()
        stack.add(route)
    }
    topLevelRoute = homeRoute
}

/** True for an auth-flow screen that replaces everything (logout, invalidated session, email check). */
fun NavigationAction.Navigate.replacesAllWithAuthScreen(): Boolean =
    navigationOptions.exitAllPreviousScreens && destination::class in authFlowRoutes

@Composable
fun NavigationState.decoratedEntriesMap(
    entryProvider: (NavKey) -> NavEntry<NavKey>
): Map<NavKey, List<NavEntry<NavKey>>> {
    return backStacks.mapValues { (_, stack) ->
        // The saved state of the screens is added per pager page, see [withPageSavedState].
        rememberDecoratedNavEntries(
            backStack = stack,
            entryDecorators = listOf(rememberViewModelStoreNavEntryDecorator()),
            entryProvider = { key -> entryProvider(key).touchableWhileOnTopOf(stack) }
        )
    }
}

/**
 * Two screens overlap while one opens or closes. Only the one on top of the [stack] takes touches,
 * so a quick second tap doesn't open something on the screen that was just left.
 */
private fun NavEntry<NavKey>.touchableWhileOnTopOf(stack: List<NavKey>): NavEntry<NavKey> {
    val entry = this
    return NavEntry(navEntry = entry) { key ->
        Box(
            propagateMinConstraints = true,
            modifier = Modifier.touchableWhile { stack.lastOrNull() == key },
        ) { entry.Content() }
    }
}

/**
 * Gives the screens of one pager page their own saved-state store, kept with the page. The pager
 * builds a page again when the open tab gets another place in the user's bar; with one store per
 * tab outside the pager, the new copy registered its screens while the old copy still held them
 * until the end of the frame, which crashed ("Key ... was used multiple times").
 */
@Composable
fun List<NavEntry<NavKey>>.withPageSavedState(): List<NavEntry<NavKey>> =
    rememberDecoratedNavEntries(
        entries = this,
        entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator())
    )


private val authFlowRoutes: Set<KClass<out NavKey>> = setOf(
    Route.AutoLoginCredChecker::class,
    Route.Login::class,
    Route.SignUp::class,
    Route.EmailVerifiedCheck::class
)

private val gameRoutes: Set<KClass<out NavKey>> = setOf(
    Route.DartCounter::class,
    Route.JassCounter::class,
    Route.Undercover::class,
    Route.TicTacToe::class,
    Route.FourInARow::class,
    Route.TowerStack::class,
    Route.Yatzi::class,
    Route.Tetris::class,
    Route.Morse::class,
    Route.SchneaggaHus::class,
    Route.GridRush::class,
    Route.CChallenge::class,
    Route.OddOneOut::class,
    Route.SchneaggRodeo::class,
    Route.SnailRush::class,
    Route.Recap::class,
    Route.CoinFlip::class,
    Route.FingerPicker::class,
    Route.FuelCalculator::class,
    Route.Game2048::class,
    Route.Honeycomb::class,
    Route.Crossword::class,
    Route.Wordle::class,
    Route.FeatureQuiz::class,
    Route.Schneaggguess::class,
    Route.SchneaggguessGame::class,
    Route.LiveGames::class
)

private val chatRoutes: Set<KClass<out NavKey>> = setOf(
    Route.Chat::class,
    Route.ChatDetails::class,
    Route.ChatSharedContent::class,
    Route.ChatExtension::class,
    Route.SplitExpenseEditor::class,
    Route.Birthdays::class,
    Route.NewChat::class,
    Route.MessageChatSelector::class,
    Route.GroupCreator::class
)

private val mapRoutes: Set<KClass<out NavKey>> = setOf(
    Route.FriendCompass::class,
    // Drawing on the map needs the whole screen
    Route.NotificationAreaEditor::class
)

// Step flows have their own Back / Continue bar at the bottom
private val stepFlowRoutes: Set<KClass<out NavKey>> = setOf(
    Route.PrivacySetup::class
)

/**
 * Routes that always open on the home (chat) tab, whichever tab is selected, see selectHomeTabFor.
 * ChatDetails: the user popup's Info button opens it from any tab (e.g. an @mention in an event).
 */
private val homeTabOnlyRoutes: Set<KClass<out NavKey>> = setOf(
    Route.Chat::class,
    Route.ChatDetails::class
)

/** Routes shown as a dialog or bottom sheet over the screen below (scene strategy metadata in App.kt). */
private val dialogRoutes: Set<KClass<out NavKey>> = setOf(
    Route.UserPopup::class,
    Route.EventDetail::class
)

private val hiddenNavBarRoutes: Set<KClass<out NavKey>> = authFlowRoutes + gameRoutes + chatRoutes + mapRoutes + stepFlowRoutes

val backStackConfiguration = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(Route.Login::class, Route.Login.serializer())
            subclass(Route.AutoLoginCredChecker::class, Route.AutoLoginCredChecker.serializer())
            subclass(Route.ChatSelector::class, Route.ChatSelector.serializer())
            subclass(Route.Chat::class, Route.Chat.serializer())
            subclass(Route.NewChat::class, Route.NewChat.serializer())
            subclass(Route.UserPopup::class, Route.UserPopup.serializer())
            subclass(Route.MessageChatSelector::class, Route.MessageChatSelector.serializer())
            subclass(Route.GroupCreator::class, Route.GroupCreator.serializer())
            subclass(Route.SignUp::class, Route.SignUp.serializer())
            subclass(Route.EmailVerifiedCheck::class, Route.EmailVerifiedCheck.serializer())
            subclass(Route.ChatDetails::class, Route.ChatDetails.serializer())
            subclass(Route.ChatSharedContent::class, Route.ChatSharedContent.serializer())
            subclass(Route.ChatExtension::class, Route.ChatExtension.serializer())
            subclass(Route.SplitExpenseEditor::class, Route.SplitExpenseEditor.serializer())
            subclass(Route.Birthdays::class, Route.Birthdays.serializer())
            subclass(Route.Schneaggmap::class, Route.Schneaggmap.serializer())
            subclass(Route.FriendCompass::class, Route.FriendCompass.serializer())
            subclass(Route.Events::class, Route.Events.serializer())
            subclass(Route.EventDetail::class, Route.EventDetail.serializer())


            //Games
            subclass(Route.GamesSelector::class, Route.GamesSelector.serializer())
            subclass(Route.DartCounter::class, Route.DartCounter.serializer())
            subclass(Route.JassCounter::class, Route.JassCounter.serializer())
            subclass(Route.Undercover::class, Route.Undercover.serializer())
            subclass(Route.TicTacToe::class, Route.TicTacToe.serializer())
            subclass(Route.FourInARow::class, Route.FourInARow.serializer())
            subclass(Route.TowerStack::class, Route.TowerStack.serializer())
            subclass(Route.Yatzi::class, Route.Yatzi.serializer())
            subclass(Route.Tetris::class, Route.Tetris.serializer())
            subclass(Route.Morse::class, Route.Morse.serializer())
            subclass(Route.SchneaggaHus::class, Route.SchneaggaHus.serializer())
            subclass(Route.GridRush::class, Route.GridRush.serializer())
            subclass(Route.CChallenge::class, Route.CChallenge.serializer())
            subclass(Route.OddOneOut::class, Route.OddOneOut.serializer())
            subclass(Route.SchneaggRodeo::class, Route.SchneaggRodeo.serializer())
            subclass(Route.SnailRush::class, Route.SnailRush.serializer())
            subclass(Route.Recap::class, Route.Recap.serializer())
            subclass(Route.CoinFlip::class, Route.CoinFlip.serializer())
            subclass(Route.FingerPicker::class, Route.FingerPicker.serializer())
            subclass(Route.FuelCalculator::class, Route.FuelCalculator.serializer())
            subclass(Route.Game2048::class, Route.Game2048.serializer())
            subclass(Route.Honeycomb::class, Route.Honeycomb.serializer())
            subclass(Route.Crossword::class, Route.Crossword.serializer())
            subclass(Route.Wordle::class, Route.Wordle.serializer())
            subclass(Route.FeatureQuiz::class, Route.FeatureQuiz.serializer())
            subclass(Route.Schneaggguess::class, Route.Schneaggguess.serializer())
            subclass(Route.SchneaggguessGame::class, Route.SchneaggguessGame.serializer())
            subclass(Route.LiveGames::class, Route.LiveGames.serializer())


            //Settings
            subclass(Route.SettingsScreen::class, Route.SettingsScreen.serializer())
            subclass(Route.DeveloperSettings::class, Route.DeveloperSettings.serializer())
            subclass(Route.UserSettings::class, Route.UserSettings.serializer())
            subclass(Route.AboutMe::class, Route.AboutMe.serializer())
            subclass(Route.PrivacyAndSecuritySettings::class, Route.PrivacyAndSecuritySettings.serializer())
            subclass(Route.LoggedInDevices::class, Route.LoggedInDevices.serializer())
            subclass(Route.NotificationSettings::class, Route.NotificationSettings.serializer())
            subclass(Route.NotificationAreas::class, Route.NotificationAreas.serializer())
            subclass(Route.PrivacySetup::class, Route.PrivacySetup.serializer())
            subclass(Route.NotificationAreaEditor::class, Route.NotificationAreaEditor.serializer())
            subclass(Route.AppearanceSettings::class, Route.AppearanceSettings.serializer())
            subclass(Route.MiscSettings::class, Route.MiscSettings.serializer())
            subclass(Route.SchneaggmapSettings::class, Route.SchneaggmapSettings.serializer())
            subclass(Route.Feedback::class, Route.Feedback.serializer())
        }
    }
}