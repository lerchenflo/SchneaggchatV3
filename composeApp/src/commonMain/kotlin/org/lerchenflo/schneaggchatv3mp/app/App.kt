package org.lerchenflo.schneaggchatv3mp.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import io.github.lerchenflo.taptarget.FreeRoamLeaveBehavior
import io.github.lerchenflo.taptarget.TapTargetHost
import io.github.lerchenflo.taptarget.TourBackBehavior
import io.github.lerchenflo.taptarget.TourSettings
import io.github.lerchenflo.taptarget.TourSkipIconButton
import io.github.lerchenflo.taptarget.TourSkipSectionIconButton
import io.github.lerchenflo.taptarget.TourStrings
import io.github.lerchenflo.taptarget.rememberTapTargetController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.BASE_SERVER_URL
import org.lerchenflo.schneaggchatv3mp.BASE_SERVER_URL_TEST
import org.lerchenflo.schneaggchatv3mp.app.domain.ActionChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.ActionEvent
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorEvent
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.app.navigation.BottomAppBar
import org.lerchenflo.schneaggchatv3mp.app.navigation.BottomSheetSceneStrategy
import org.lerchenflo.schneaggchatv3mp.app.navigation.NavigationAction
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.app.navigation.ObserveAsEvents
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.app.navigation.TOP_LEVEL_DESTINATIONS
import org.lerchenflo.schneaggchatv3mp.app.navigation.closePopups
import org.lerchenflo.schneaggchatv3mp.app.navigation.decoratedEntriesMap
import org.lerchenflo.schneaggchatv3mp.app.navigation.getVisibleTopLevelDestinations
import org.lerchenflo.schneaggchatv3mp.app.navigation.openAuthScreen
import org.lerchenflo.schneaggchatv3mp.app.navigation.rememberNavigationState
import org.lerchenflo.schneaggchatv3mp.app.navigation.replacesAllWithAuthScreen
import org.lerchenflo.schneaggchatv3mp.app.navigation.resetTabRoot
import org.lerchenflo.schneaggchatv3mp.app.navigation.restartAuthFlow
import org.lerchenflo.schneaggchatv3mp.app.navigation.selectHomeTabFor
import org.lerchenflo.schneaggchatv3mp.app.navigation.withPageSavedState
import org.lerchenflo.schneaggchatv3mp.app.onboarding.pendingTourTags
import org.lerchenflo.schneaggchatv3mp.app.onboarding.rememberOnboardingTour
import org.lerchenflo.schneaggchatv3mp.app.onboarding.tourHighlightColor
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.app.theme.SystemBarAppearance
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.ChatScreenRoot
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chatdetails.ChatDetailsScreenRoot
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chatdetails.birthdays.BirthdaysScreenRoot
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chatdetails.sharedcontent.SharedContentScreenRoot
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chatselector.Chatauswahlscreen
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chatselector.MessageChatSelector
import org.lerchenflo.schneaggchatv3mp.chat.presentation.newchat.GroupCreatorScreenRoot
import org.lerchenflo.schneaggchatv3mp.chat.presentation.newchat.NewChat
import org.lerchenflo.schneaggchatv3mp.chat.presentation.userpopup.UserPopupRoot
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.ChatExtensionScreenRoot
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.split.editor.SplitExpenseEditorScreenRoot
import org.lerchenflo.schneaggchatv3mp.events.presentation.EventsRoot
import org.lerchenflo.schneaggchatv3mp.events.presentation.detail.EventDetailScreenRoot
import org.lerchenflo.schneaggchatv3mp.events.presentation.invites.EventInvitesRoot
import org.lerchenflo.schneaggchatv3mp.feedback.presentation.FeedbackScreenRoot
import org.lerchenflo.schneaggchatv3mp.feedback.presentation.uielements.FeedbackVoteRow
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameSelectorScreen
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameSelectorViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.cchallenge.CChallengeScreenRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.crossword.CrosswordScreenRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.dartcounter.DartCounterRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.jasscounter.JassCounterRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.featurequiz.FeatureQuizScreenRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveGamesRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game.SchneaggguessGameRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector.SchneaggguessSelectorRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.fourinarow.FourInARowRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.game2048.Game2048ScreenRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.gridrush.GridRushScreenRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.honeycomb.HoneycombScreenRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.morse.MorseScreen
import org.lerchenflo.schneaggchatv3mp.games.presentation.morse.MorseViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.oddoneout.OddOneOutScreenRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.recap.RecapScreenRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggahus.SchneaggaHusScreenRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.SchneaggRodeoRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.tetris.TetrisScreen
import org.lerchenflo.schneaggchatv3mp.games.presentation.tetris.TetrisViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.tictactoe.TicTacToeRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.towerstack.TowerStackScreen
import org.lerchenflo.schneaggchatv3mp.games.presentation.undercover.UndercoverRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.wordle.WordleScreenRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.yatzi.YatziScreenRoot
import org.lerchenflo.schneaggchatv3mp.login.domain.AuthRepository
import org.lerchenflo.schneaggchatv3mp.login.presentation.autologincredchecker.AutoLoginCredCheckerRoot
import org.lerchenflo.schneaggchatv3mp.login.presentation.emailverifiedcheck.EmailVerifiedCheckScreenRoot
import org.lerchenflo.schneaggchatv3mp.login.presentation.login.LoginScreen
import org.lerchenflo.schneaggchatv3mp.login.presentation.sessionExpiredErrorEvent
import org.lerchenflo.schneaggchatv3mp.login.presentation.signup.SignUpScreenRoot
import org.lerchenflo.schneaggchatv3mp.schneaggmap.presentation.SchneaggmapScreenRoot
import org.lerchenflo.schneaggchatv3mp.schneaggmap.presentation.friendcompass.FriendCompassRoot
import org.lerchenflo.schneaggchatv3mp.settings.domain.DEFAULT_NAVIGATION_BAR
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import org.lerchenflo.schneaggchatv3mp.settings.domain.ThemeSetting
import org.lerchenflo.schneaggchatv3mp.settings.presentation.SettingsScreen
import org.lerchenflo.schneaggchatv3mp.settings.presentation.appearancesettings.AppearanceSettings
import org.lerchenflo.schneaggchatv3mp.settings.presentation.devsettings.DeveloperSettings
import org.lerchenflo.schneaggchatv3mp.settings.presentation.loggedindevices.LoggedInDevicesScreen
import org.lerchenflo.schneaggchatv3mp.settings.presentation.miscSettings.MiscSettings
import org.lerchenflo.schneaggchatv3mp.settings.presentation.notificationareas.NotificationAreaEditorRoot
import org.lerchenflo.schneaggchatv3mp.settings.presentation.notificationareas.NotificationAreasRoot
import org.lerchenflo.schneaggchatv3mp.settings.presentation.notificationsettings.NotificationSettings
import org.lerchenflo.schneaggchatv3mp.settings.presentation.privacyandsecurity.PrivacyAndSecuritySettings
import org.lerchenflo.schneaggchatv3mp.settings.presentation.privacysetup.PrivacySetupRoot
import org.lerchenflo.schneaggchatv3mp.settings.presentation.schneaggmapsettings.SchneaggmapSettings
import org.lerchenflo.schneaggchatv3mp.settings.presentation.usersettings.UserSettings
import org.lerchenflo.schneaggchatv3mp.sharedUi.answerwall.AnswerWall
import org.lerchenflo.schneaggchatv3mp.sharedUi.clearFocusOnTap
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.AutoFadePopup
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.OfflineBar
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.SnackbarPopup
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.TestModeBar
import org.lerchenflo.schneaggchatv3mp.tags.presentation.aboutme.AboutMeRoot
import org.lerchenflo.schneaggchatv3mp.tags.presentation.aboutme.AboutMeSetupCardRoot
import org.lerchenflo.schneaggchatv3mp.tools.presentation.coinflip.CoinFlipScreen
import org.lerchenflo.schneaggchatv3mp.tools.presentation.fingerpicker.FingerPickerScreen
import org.lerchenflo.schneaggchatv3mp.tools.presentation.fuelcalculator.FuelCalculatorScreenRoot
import org.lerchenflo.schneaggchatv3mp.utilities.device.AppVersion
import org.lerchenflo.schneaggchatv3mp.utilities.device.LanguageService
import org.lerchenflo.schneaggchatv3mp.utilities.ui.SnackbarManager
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.press_back_again_to_exit
import schneaggchatv3mp.composeapp.generated.resources.ttt_continue
import schneaggchatv3mp.composeapp.generated.resources.ttt_got_it
import schneaggchatv3mp.composeapp.generated.resources.ttt_highlighted_element
import schneaggchatv3mp.composeapp.generated.resources.ttt_hint_tap_anywhere
import schneaggchatv3mp.composeapp.generated.resources.ttt_hint_tap_highlighted
import schneaggchatv3mp.composeapp.generated.resources.ttt_previous_step
import schneaggchatv3mp.composeapp.generated.resources.ttt_show_section
import schneaggchatv3mp.composeapp.generated.resources.ttt_skip
import schneaggchatv3mp.composeapp.generated.resources.ttt_skip_section
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds


@Composable
@Preview(showBackground = true)
fun App() {
    val settingsRepository = koinInject<SettingsRepository>()
    val languageService = koinInject<LanguageService>()
    val themeSetting by settingsRepository.getThemeFlow().collectAsState(initial = ThemeSetting.SYSTEM)

    val loggingRepository = koinInject<Logger>()
    val errorChannel = koinInject<ErrorChannel>()
    val actionChannel = koinInject<ActionChannel>()

    val globalViewModel = koinInject<GlobalViewModel>() //Init instantly for flow collections to start correctly

    val navigationBar by remember { settingsRepository.getNavigationBarFlow() }
        .collectAsStateWithLifecycle(DEFAULT_NAVIGATION_BAR)

    // Apply saved language on app startup
    LaunchedEffect(Unit) {
        val savedLanguage = languageService.getCurrentLanguage()
        languageService.applyLanguage(savedLanguage)
    }

    // Track app lifecycle for notification handling
    AppLifecycleTracker()

    SchneaggchatTheme(
        themeSetting = themeSetting
    ) {
        // Status / navigation bar icons follow the app theme, not the system dark mode:
        // enableEdgeToEdge() picks icon colors from the system setting, so a light app theme on a
        // dark-mode phone showed white icons on a light background (and the other way round).
        // Called here at the root because SchneaggaHusScreen nests its own dark SchneaggchatTheme.
        SystemBarAppearance(lightBackground = MaterialTheme.colorScheme.background.luminance() > 0.5f)

        val scope = rememberCoroutineScope()


        // Root composable: the one exception that may koinInject data-layer access, interfaces only
        val authRepository = koinInject<AuthRepository>()
        val appVersion = koinInject<AppVersion>()

        val navigationState = rememberNavigationState(
            startRoute = Route.AutoLoginCredChecker,
            homeRoute = Route.ChatSelector,
            topLevelRoutes = TOP_LEVEL_DESTINATIONS.keys
        )

        // After process death the saved backstack (e.g. an open chat) is restored, but the
        // in-memory session is not - and AutoLoginCredChecker, which would hydrate it and mark
        // startup routing as done, is no longer on that stack. Screens and their ViewModels read
        // SessionCache when they are created, so they are only composed once this has run.
        var sessionRestored by remember {
            mutableStateOf(navigationState.isOnAuthFlow || SessionCache.isLoggedIn())
        }
        LaunchedEffect(Unit) {
            if (sessionRestored) return@LaunchedEffect
            try {
                val savedCreds = authRepository.loadSavedLoginConfig()
                if (savedCreds.sessionExpired) errorChannel.sendErrorSuspend(sessionExpiredErrorEvent())
                if (savedCreds.credsSaved && savedCreds.emailVerified) {
                    AppLifecycleManager.notifyStartupRoutingDone()
                } else {
                    // Session expired or email not verified - let the auth flow decide where to go
                    navigationState.restartAuthFlow()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                loggingRepository.logError("Session restore after process death failed: ${e.message}")
                navigationState.restartAuthFlow()
            } finally {
                sessionRestored = true
            }
        }

        val isMobile = remember { appVersion.isMobile() }
        val visibleTopLevelRoutes = remember(isMobile, navigationBar, navigationState.topLevelRoute) {
            getVisibleTopLevelDestinations(
                navigationBar = navigationBar,
                selectedKey = navigationState.topLevelRoute,
                mobile = isMobile
            )
        }

        val initialPageIndex = remember {
            val idx = visibleTopLevelRoutes.indexOfFirst { it == navigationState.topLevelRoute || it::class == navigationState.topLevelRoute::class }
            if (idx >= 0) {
                idx
            } else {
                // Selected route isn't in the visible list (e.g. a restored route the current
                // filter excludes) - fall back to the home tab's index, never a bare 0: page 0
                // is whatever the user put first in the bar.
                val homeIdx = visibleTopLevelRoutes.indexOfFirst { it == navigationState.homeRoute || it::class == navigationState.homeRoute::class }
                if (homeIdx >= 0) homeIdx else 0
            }
        }

        val pagerState = rememberPagerState(
            initialPage = initialPageIndex,
            pageCount = { visibleTopLevelRoutes.size }
        )

        val currentVisibleRoutes by rememberUpdatedState(visibleTopLevelRoutes)
        var isProgrammaticScroll by remember { mutableStateOf(false) }
        // True only while a topLevelRoute change originates from the pager's own settle.
        // Leaving a tab that is hidden in the user's bar shrinks the visible page list and
        // shifts every later index by one, so the page the user is already looking at needs a pure
        // index resync — animating that would flash the wrong page then slide back into place.
        var pendingSwipeReindex by remember { mutableStateOf(false) }

        // Route this effect last resynced the pager against - lets it tell "the selected route
        // itself changed" (animate) apart from "the visible list reshuffled under the same route"
        // (e.g. the user's saved bar is loaded or changed and moves the open page to another index -
        // silent resync only, animating would flash the wrong page).
        var lastSyncedRoute by remember { mutableStateOf(navigationState.topLevelRoute) }

        // Keep the pager's current page in sync whenever the selected route OR the set of
        // visible tabs changes - either one can make the current page index point at the wrong
        // route.
        LaunchedEffect(navigationState.topLevelRoute, visibleTopLevelRoutes) {
            val routeChanged = navigationState.topLevelRoute != lastSyncedRoute &&
                navigationState.topLevelRoute::class != lastSyncedRoute::class
            lastSyncedRoute = navigationState.topLevelRoute

            val targetIndex = currentVisibleRoutes.indexOfFirst {
                it == navigationState.topLevelRoute || it::class == navigationState.topLevelRoute::class
            }
            if (targetIndex >= 0 && targetIndex != pagerState.currentPage) {
                // Animating past other tabs builds every page in between and drops it again a moment
                // later (e.g. the map between chats and events), so only a neighbour slides in.
                val isNeighbour = abs(targetIndex - pagerState.currentPage) == 1
                isProgrammaticScroll = true
                try {
                    if (pendingSwipeReindex || !routeChanged || !isNeighbour) {
                        pagerState.scrollToPage(targetIndex) // jump, no animation
                    } else {
                        pagerState.animateScrollToPage(targetIndex) // tap / programmatic nav
                    }
                } finally {
                    isProgrammaticScroll = false
                    pendingSwipeReindex = false
                }
            }
        }

        // When pager settles on a new page from user swiping, update topLevelRoute
        LaunchedEffect(pagerState) {
            snapshotFlow { pagerState.settledPage }
                .collect { settledPage ->
                    // isScrollInProgress guards against a settle emission caused by the visible
                    // list reshuffling under the current page (not an actual user swipe) being
                    // misread as a tab change.
                    if (!isProgrammaticScroll && !pagerState.isScrollInProgress) {
                        val targetRoute = currentVisibleRoutes.getOrNull(settledPage)
                        if (targetRoute != null && targetRoute != navigationState.topLevelRoute && targetRoute::class != navigationState.topLevelRoute::class) {
                            pendingSwipeReindex = true
                            navigationState.topLevelRoute = targetRoute
                        }
                    }
                }
        }

        // Koin-injected Navigator singleton used by ViewModels — its channel events are
        // translated into NavigationState mutations below
        val navigator = koinInject<Navigator>()

        // A tab-root NavDisplay leaves system back unhandled (its stack has a single entry), so the
        // press would otherwise close the app instead of returning to the chat selector.
        NavigationBackHandler(
            state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
            isBackEnabled = navigationState.backExitsToHome,
            onBackCompleted = {
                scope.launch {
                    navigator.navigateBack(
                        Navigator.NavigationOptions(exitPreviousScreen = true)
                    )
                }
            }
        )

        // At the chat selector itself, first back press shows a "press again to exit" prompt and
        // disarms this handler; the following back press then has nothing left to intercept it and
        // falls through to the platform's normal back behaviour, which closes the app.
        var awaitingExitConfirmation by remember { mutableStateOf(false) }
        NavigationBackHandler(
            state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
            isBackEnabled = navigationState.atHomeRoot && !awaitingExitConfirmation,
            onBackCompleted = {
                awaitingExitConfirmation = true
                scope.launch {
                    SnackbarManager.showMessage(getString(Res.string.press_back_again_to_exit))
                    delay(2000.milliseconds)
                    awaitingExitConfirmation = false
                }
            }
        )

        //Observe what the navigator sends to change screens etc
        ObserveAsEvents(
            flow = navigator.navigationActions
        ) { action ->
            val navigationOptions = action.navigationOptions

            if (action is NavigationAction.Navigate && action.replacesAllWithAuthScreen()) {
                navigationState.openAuthScreen(action.destination)
                return@ObserveAsEvents
            }

            if (navigationOptions.exitPreviousScreen) {
                navigationState.backStacks[navigationState.topLevelRoute]?.let { stack ->
                    if (stack.size > 1) {
                        // Sub-route pushed on top of the tab root - pop it so back-navigation
                        // from the new destination doesn't return to it.
                        stack.removeAt(stack.size - 1)
                    } else {
                        // The tab root itself is the screen being left and may carry
                        // flow-specific args (e.g. the map's location-picking state) - delete it
                        // and reset the tab to its all-default route so revisiting it later
                        // recreates the screen fresh.
                        navigationState.resetTabRoot(navigationState.topLevelRoute)
                    }
                }
            }

            //Remove all routes of the given types from the backstack (class-based so routes with
            //arguments match regardless of their argument values)
            if (navigationOptions.removeAllScreensByClass.isNotEmpty()) {
                navigationOptions.removeAllScreensByClass.forEach { routeClass ->
                    navigationState.backStacks.values.forEach { stack ->
                        stack.removeAll { navKey -> navKey::class == routeClass }
                    }
                }
            }

            if (navigationOptions.removeAllExceptByRoute != null) {
                navigationState.backStacks[navigationState.topLevelRoute]?.removeAll { navKey ->
                    navKey != navigationOptions.removeAllExceptByRoute
                }
            }

            when (action) {
                is NavigationAction.Navigate -> {
                    navigationState.closePopups()

                    //Navigate
                    val destination = action.destination
                    val topLevelMatchKey = navigationState.backStacks.keys.firstOrNull { it == destination || it::class == destination::class }

                    // Top-level or flat route — navigate within current tab or switch tab
                    if (topLevelMatchKey != null) {
                        // It's a top-level tab key: reset that tab's backstack if requested,
                        // then switch to it. Always ensure at least the tab root is present.
                        val stack = navigationState.backStacks[topLevelMatchKey]
                        if (stack != null && (navigationOptions.exitAllPreviousScreens || destination == Route.SettingsScreen || destination::class == Route.SettingsScreen::class)) { //Remove backstack for settings
                            stack.clear()
                            stack.add(destination) // tab root must always be present
                        } else if (stack != null && destination != topLevelMatchKey) {
                            stack.clear()
                            stack.add(destination)
                        }
                        navigationState.topLevelRoute = topLevelMatchKey
                    } else {
                        // Flat sub-route on current tab's backstack - a chat switches to the chat tab first
                        navigationState.selectHomeTabFor(destination)
                        val stack = navigationState.backStacks[navigationState.topLevelRoute]
                        if (stack != null) {
                            if (navigationOptions.exitAllPreviousScreens) {
                                val tabRoot = navigationState.topLevelRoute
                                stack.clear()
                                stack.add(tabRoot) // keep tab root so the stack is never empty
                            }
                            val existingIndex = stack.indexOfFirst { it::class == destination::class }
                            if (existingIndex >= 0) {
                                while (stack.size > existingIndex) stack.removeAt(stack.size - 1)
                            }
                            stack.add(destination)
                        }
                    }
                }

                is NavigationAction.NavigateBack -> {
                    val stack = navigationState.backStacks[navigationState.topLevelRoute]
                    if (stack != null && stack.size > 1 && !navigationOptions.exitRootWithSubRoute) {
                        stack.removeAt(stack.size - 1)
                    } else {
                        navigationState.topLevelRoute = navigationState.homeRoute
                    }
                }
            }
        }


        //Init snackbarmanager
        LaunchedEffect(Unit) {
            SnackbarManager.init(scope)
        }


        ObserveAsEvents(
            flow = actionChannel.actions,
        ) { action ->
            scope.launch {
                when (action) {
                    ActionEvent.AuthInvalidated -> {
                        // Popup and wipe already happened in AppAuthEventSink
                        navigator.navigate(
                            Route.Login,
                            navigationOptions = Navigator.NavigationOptions(exitAllPreviousScreens = true)
                        )
                    }
                }
            }
        }



        //Error popup handling: one popup at a time, an error equal to the one on screen is dropped
        //instead of queued (else the same error twice stays up for twice its duration)
        var currentError by remember { mutableStateOf<ErrorEvent?>(null) }
        LaunchedEffect(Unit) {
            val popupQueue = Channel<ErrorEvent>(Channel.BUFFERED)
            launch {
                errorChannel.errors.collect { error ->
                    if (error != currentError) popupQueue.send(error)
                }
            }
            for (error in popupQueue) {
                currentError = error
                delay(error.duration.milliseconds)
                currentError = null
            }
        }
        currentError?.let { error ->
            AutoFadePopup(
                message = error.toStringComposable(), // Called in composable context
                showDuration = error.duration,
                onDismiss = { currentError = null }
            )
        }




        //Snackbar popup handling
        var currentSnackbarEvent by remember { mutableStateOf<SnackbarManager.SnackbarEvent?>(null) }
        LaunchedEffect(Unit) {
            SnackbarManager.snackbars.collect {
                currentSnackbarEvent = it
            }
        }
        currentSnackbarEvent?.let { snackbar ->
            SnackbarPopup(
                snackbarEvent = snackbar,
                onDismiss = { currentSnackbarEvent = null }
            )
        }




        val tour = rememberOnboardingTour(appVersion.isAndroid(), appVersion.isDesktop())
        val onboardingSeen by settingsRepository.getOnboardingSeenFlow()
            .collectAsStateWithLifecycle<Boolean?>(initialValue = null) // null until the server has answered after a login
        val seenTourTags by settingsRepository.getSeenTourTagsFlow()
            .collectAsStateWithLifecycle<Set<String>?>(initialValue = null) // null until loaded

        val tourController = rememberTapTargetController(
            tour = tour,
            onNavigateToRoute = { targetRoute ->
                println("Onboarding: Navigating $targetRoute")
                val activeTab = navigationState.topLevelRoute
                val activeStack = navigationState.backStacks[activeTab]

                // If already on the correct tab and the target is that tab's root screen,
                // just reset the sub-backstack instead of pushing a duplicate.
                if (targetRoute == activeStack?.firstOrNull()) {
                    while ((activeStack.size) > 1) {
                        activeStack.removeAt(activeStack.size - 1)
                    }
                } else {
                    navigator.navigate(targetRoute as Route)
                }
            },
            currentRoute = {
                // The screen tour step `route` values are compared against. A popup (user popup) is
                // drawn over that screen, so it counts as staying on it: otherwise a free roam step
                // returns to its route at once and closes the popup (adding a friend during the tour)
                val activeRoute = navigationState.currentScreenRoute as? Route
                println("Onboarding: Currentroute $activeRoute")
                activeRoute
            },
            // Called after the full tour, a tagged run and a run that started on its own screen
            onFinished = { seenTags ->
                scope.launch {
                    settingsRepository.finishTour(seenTags)
                }
            },
            autoStartTags = pendingTourTags(tour, onboardingSeen == true, seenTourTags, appVersion.getVersionName()),
            tourSettings = TourSettings(
                iconPadding = 12.dp,
                highlightColor = tourHighlightColor(),
                // System back does nothing during free-roam steps, so the user cannot leave the step's screen that way
                freeRoamBackBehavior = TourBackBehavior.Block,
                // Leaving the step's screen any other way (back arrow, tabs) brings the user back to it
                freeRoamLeaveBehavior = FreeRoamLeaveBehavior.ReturnToStepRoute,
            )
        )

        TapTargetHost(
            controller = tourController,
            // IOSKEYBOARDFIX: without an explicit background here, the root Scaffold's
            // Surface is the only thing painting the window - and it shrinks with the
            // keyboard (see contentWindowInsets below), briefly exposing the bare iOS
            // host view (plain white/black) as a gray-looking band under the keyboard.
            modifier = Modifier.background(MaterialTheme.colorScheme.background),
            strings = TourStrings(
                tapHighlighted = stringResource(Res.string.ttt_hint_tap_highlighted),
                tapAnywhere = stringResource(Res.string.ttt_hint_tap_anywhere),
                continueButton = stringResource(Res.string.ttt_continue),
                skipTour = stringResource(Res.string.ttt_skip),
                previousStep = stringResource(Res.string.ttt_previous_step),
                highlightedTarget = stringResource(Res.string.ttt_highlighted_element),
                gotIt = stringResource(Res.string.ttt_got_it),
                skipSection = stringResource(Res.string.ttt_skip_section),
                showSection = stringResource(Res.string.ttt_show_section),
            ),
            skipButton = { onSkip ->
                TourSkipIconButton(contentDescription = stringResource(Res.string.ttt_skip), onSkip = onSkip)
            },
            // Small icons, so they do not cover tap areas. Jumps to the next part of the tour (e.g. from the map to the events)
            skipSectionButton = { onSkipSection ->
                TourSkipSectionIconButton(contentDescription = stringResource(Res.string.ttt_skip_section), onSkipSection = onSkipSection)
            },
        ) {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .clearFocusOnTap(),
                // IOSKEYBOARDFIX: moved imePadding() off the Scaffold's own modifier and
                // into contentWindowInsets, so the Scaffold's Surface always covers the
                // full window and only its *content* padding grows for the keyboard -
                // instead of the whole Surface shrinking and exposing what's behind it.
                contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.ime),
                bottomBar = {

                    // Tab screens only: full-screen routes (open chat, games, map) and the login
                    // flow hide both the answer wall and the bar
                    if (navigationState.showNavBar) {
                        Column {
                            // What the user still has to answer (plans/answer-wall-plan.md); shown above the bar,
                            // also when the bar itself is hidden because only the chats tab is on
                            AnswerWall {
                                // The events tab lists the same events itself
                                if (navigationState.topLevelRoute !is Route.Events) {
                                    EventInvitesRoot()
                                }
                            }

                            // A bar with a single button (the user switched off everything but the chats) is not shown;
                            // a hidden screen that is open counts as a button, so the bar comes back while it is open.
                            if (visibleTopLevelRoutes.size > 1) {
                                // Read inside the bottomBar slot so a changing badge recomposes the bar
                                // alone, not the whole app.
                                val badgeCounts by globalViewModel.navigationBadgeCounts.collectAsStateWithLifecycle()

                                BottomAppBar(
                                    destinations = visibleTopLevelRoutes,
                                    selectedKey = navigationState.topLevelRoute,
                                    onSelectKey = { key ->
                                        val topLevelRoute = navigationState.topLevelRoute
                                        if (key == topLevelRoute || key::class == topLevelRoute::class) {
                                            // Tapping the open tab again goes to its root, e.g. from feedback to the chat list
                                            navigationState.resetTabRoot(topLevelRoute)
                                        } else {
                                            scope.launch {
                                                navigator.navigate(key)
                                            }
                                        }
                                    },
                                    badgeCounts = badgeCounts,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                }

            ) { innerpadding ->

                Column(
                    modifier = Modifier
                        .padding(innerpadding),
                ) {

                    val online by SessionCache.onlineFlow.collectAsStateWithLifecycle()
                    // Demo mode (developer setting) hides both bars, e.g. for store screenshots
                    val demoMode by settingsRepository.getDemoModeFlow().collectAsStateWithLifecycle(initialValue = false)

                    //Show offline bar when offline
                    if (!online && !demoMode) {
                        OfflineBar(
                            modifier = Modifier
                                .fillMaxWidth()
                        )
                    }

                    val serverUrl by settingsRepository.getServerUrlFlow().collectAsStateWithLifecycle(initialValue = BASE_SERVER_URL)

                    //Show a persistent indicator while pinned to the test server (e.g. after logging in with the test account)
                    if (serverUrl == BASE_SERVER_URL_TEST && !demoMode) {
                        TestModeBar(
                            modifier = Modifier
                                .fillMaxWidth()
                        )
                    }


                    val entriesMap = navigationState.decoratedEntriesMap(
                        entryProvider = entryProvider {

                                //Authentication
                                entry<Route.AutoLoginCredChecker> {
                                    AutoLoginCredCheckerRoot()
                                }

                                entry<Route.Login> {
                                    LoginScreen()
                                }

                                entry<Route.SignUp> { route ->
                                    SignUpScreenRoot(
                                        loginIdentifier = route.identifier,
                                        loginPassword = route.password
                                    )
                                }

                                entry<Route.EmailVerifiedCheck> {
                                    EmailVerifiedCheckScreenRoot()
                                }



                                //Chat
                                entry<Route.ChatSelector> {
                                    Chatauswahlscreen()
                                }

                                entry<Route.Chat> { route ->
                                    ChatScreenRoot(
                                        chatId = route.chatId,
                                        highlightMessageId = route.highlightMessageId
                                    )
                                }
                                entry<Route.ChatDetails> { route ->
                                    ChatDetailsScreenRoot(
                                        chatId = route.chatId
                                    )
                                }
                                entry<Route.ChatSharedContent> { route ->
                                    SharedContentScreenRoot(
                                        chatId = route.chatId,
                                        initialTab = route.initialTab
                                    )
                                }
                                entry<Route.ChatExtension> { route ->
                                    ChatExtensionScreenRoot(
                                        extensionId = route.extensionId
                                    )
                                }
                                entry<Route.SplitExpenseEditor> { route ->
                                    SplitExpenseEditorScreenRoot(route = route)
                                }
                                entry<Route.Birthdays> {
                                    BirthdaysScreenRoot()
                                }
                                entry<Route.MessageChatSelector> {
                                    MessageChatSelector()
                                }


                                //New chat
                                entry<Route.NewChat> { route ->
                                    NewChat(initialSearchText = route.searchText)
                                }

                                // Bottom sheet over the current screen, see BottomSheetSceneStrategy below
                                entry<Route.UserPopup>(
                                    metadata = BottomSheetSceneStrategy.bottomSheet()
                                ) { route ->
                                    UserPopupRoot(route = route)
                                }

                                entry<Route.GroupCreator> { route ->
                                    GroupCreatorScreenRoot(forkFromChatId = route.forkFromChatId)
                                }

                                entry<Route.Schneaggmap> { route ->
                                    SchneaggmapScreenRoot(
                                        initialEntryId = route.initialEntryId,
                                        currentlyEditedEvent = route.currentlyEditedEvent,
                                        focusArea = route.focusArea,
                                        focusUserId = route.focusUserId,
                                    )
                                }

                                entry<Route.FriendCompass> { route ->
                                    FriendCompassRoot(
                                        targetUserId = route.targetUserId
                                    )
                                }



                                //Settings
                                entry<Route.SettingsScreen> {
                                    SettingsScreen(
                                        settingsViewmodel = koinViewModel(),
                                        sharedSettingsViewmodel = koinViewModel(),
                                        onBackClick = {
                                             scope.launch { navigator.navigateBack() }
                                        },
                                        navigateUserSettings = { scope.launch { navigator.navigate(Route.UserSettings) } },
                                        navigateAboutMe = { scope.launch { navigator.navigate(Route.AboutMe) } },
                                        navigatePrivacySetup = { scope.launch { navigator.navigate(Route.PrivacySetup) } },
                                        navigatePrivacyAndSecurity = { scope.launch { navigator.navigate(Route.PrivacyAndSecuritySettings) } },
                                        navigateNotificationSettings = { scope.launch { navigator.navigate(Route.NotificationSettings) } },
                                        navigateDevSettings = { scope.launch { navigator.navigate(Route.DeveloperSettings) } },
                                        navigateAppearanceSettings = { scope.launch { navigator.navigate(Route.AppearanceSettings) } },
                                        navigateMiscSettings = { scope.launch { navigator.navigate(Route.MiscSettings) } },
                                        navigateSchneaggmapSettings = { scope.launch { navigator.navigate(Route.SchneaggmapSettings) } },
                                    )
                                }

                                entry<Route.DeveloperSettings> {
                                    DeveloperSettings(
                                        devSettingsViewModel = koinViewModel(),
                                        sharedSettingsViewmodel = koinViewModel(),
                                        onBackClick = { scope.launch { navigator.navigateBack() } }
                                    )
                                }

                                entry<Route.UserSettings> {
                                    UserSettings(
                                        userSettingsViewModel = koinViewModel(),
                                        sharedSettingsViewmodel = koinViewModel(),
                                        onBackClick = { scope.launch { navigator.navigateBack() } }
                                    )
                                }

                                entry<Route.AboutMe> {
                                    AboutMeRoot()
                                }

                                entry<Route.PrivacyAndSecuritySettings> {
                                    PrivacyAndSecuritySettings(
                                        viewModel = koinViewModel(),
                                        sharedSettingsViewmodel = koinViewModel(),
                                        onBackClick = { scope.launch { navigator.navigateBack() } },
                                        navigateLoggedInDevices = { scope.launch { navigator.navigate(Route.LoggedInDevices) } },
                                        navigatePrivacySetup = { scope.launch { navigator.navigate(Route.PrivacySetup) } },
                                    )
                                }

                                entry<Route.LoggedInDevices> {
                                    LoggedInDevicesScreen(
                                        viewModel = koinViewModel(),
                                        onBackClick = { scope.launch { navigator.navigateBack() } }
                                    )
                                }

                                entry<Route.NotificationSettings> {
                                    NotificationSettings(
                                        viewModel = koinViewModel(),
                                        onBackClick = { scope.launch { navigator.navigateBack() } },
                                        onNotificationAreasClick = { scope.launch { navigator.navigate(Route.NotificationAreas, singleNotificationAreas) } },
                                    )
                                }

                                entry<Route.NotificationAreas> {
                                    NotificationAreasRoot()
                                }

                                entry<Route.PrivacySetup> {
                                    PrivacySetupRoot(tagsCard = { AboutMeSetupCardRoot() })
                                }

                                entry<Route.NotificationAreaEditor> { route ->
                                    NotificationAreaEditorRoot(route = route)
                                }

                                entry<Route.AppearanceSettings> {
                                    AppearanceSettings(
                                        appearanceSettingsViewModel = koinViewModel(),
                                        sharedSettingsViewmodel = koinViewModel(),
                                        onBackClick = { scope.launch { navigator.navigateBack() } }
                                    )
                                }

                                entry<Route.MiscSettings> {
                                    MiscSettings(
                                        miscSettingsViewModel = koinViewModel(),
                                        sharedSettingsViewmodel = koinViewModel(),
                                        onBackClick = { scope.launch { navigator.navigateBack() } },
                                        navigateFeedback = { scope.launch { navigator.navigate(Route.Feedback()) } }
                                    )
                                }

                                entry<Route.SchneaggmapSettings> {
                                    SchneaggmapSettings(
                                        schneaggmapSettingsViewModel = koinViewModel(),
                                        sharedSettingsViewmodel = koinViewModel(),
                                        onBackClick = { scope.launch { navigator.navigateBack() } },
                                        onNotificationAreasClick = { scope.launch { navigator.navigate(Route.NotificationAreas, singleNotificationAreas) } },
                                    )
                                }

                                entry<Route.Feedback> { route ->
                                    FeedbackScreenRoot(openEntryId = route.openEntryId)
                                }

                                // Bottom sheet over the current screen, see BottomSheetSceneStrategy below
                                entry<Route.EventDetail>(
                                    metadata = BottomSheetSceneStrategy.bottomSheet()
                                ) { route ->
                                    EventDetailScreenRoot(route = route)
                                }

                                entry<Route.Events> {
                                    EventsRoot(
                                        initialEntryId = it.selectedEventId,
                                        initialEntry = it.selectedEvent
                                    )
                                }




                                entry<Route.GamesSelector> {
                                    val gameSelectorViewModel = koinViewModel<GameSelectorViewModel>()
                                    GameSelectorScreen(
                                        onBackClick = {
                                            scope.launch { navigator.navigateBack() }
                                        },
                                        onGameSelection = {
                                            scope.launch { navigator.navigate(it) }
                                        },
                                        viewModel = gameSelectorViewModel
                                    )
                                }

                                entry<Route.DartCounter> {
                                    DartCounterRoot(
                                        onBackClick = { scope.launch { navigator.navigateBack() } }
                                    )
                                }

                                entry<Route.JassCounter> {
                                    JassCounterRoot(
                                        onBackClick = { scope.launch { navigator.navigateBack() } }
                                    )
                                }

                                entry<Route.Undercover> {
                                    UndercoverRoot(
                                        onBackClick = { scope.launch { navigator.navigateBack() } }
                                    )
                                }

                                entry<Route.TicTacToe> {
                                    TicTacToeRoot(
                                        onBackClick = { scope.launch { navigator.navigateBack() } }
                                    )
                                }

                                entry<Route.FourInARow> {
                                    FourInARowRoot(
                                        onBackClick = { scope.launch { navigator.navigateBack() } }
                                    )
                                }

                                entry<Route.TowerStack> {
                                    TowerStackScreen(
                                        onBackClick = { scope.launch { navigator.navigateBack() } }
                                    )
                                }

                                entry<Route.Yatzi> {
                                    YatziScreenRoot(
                                        onBackClick = { scope.launch { navigator.navigateBack() } }
                                    )
                                }

                                entry<Route.Tetris> {
                                    val tetrisViewModel: TetrisViewModel = koinViewModel<TetrisViewModel>()
                                    TetrisScreen(
                                        onBackClick = { scope.launch { navigator.navigateBack() } },
                                        viewModel = tetrisViewModel
                                    )
                                }

                                entry<Route.Morse> {
                                    val morseViewModel: MorseViewModel = koinViewModel()
                                    MorseScreen(
                                        onBackClick = { scope.launch { navigator.navigateBack() } },
                                        viewModel = morseViewModel
                                    )
                                }

                                entry<Route.SchneaggaHus> {
                                    SchneaggaHusScreenRoot(
                                        onBackClick = { scope.launch { navigator.navigateBack() } }
                                    )
                                }

                                entry<Route.GridRush> {
                                    GridRushScreenRoot(
                                        onBackClick = { scope.launch { navigator.navigateBack() } }
                                    )
                                }

                                entry<Route.CChallenge> {
                                    CChallengeScreenRoot(
                                        onBackClick = { scope.launch { navigator.navigateBack() } }
                                    )
                                }

                                entry<Route.OddOneOut> {
                                    OddOneOutScreenRoot(
                                        onBackClick = { scope.launch { navigator.navigateBack() } }
                                    )
                                }

                                entry<Route.SchneaggRodeo> {
                                    SchneaggRodeoRoot(
                                        onBackClick = { scope.launch { navigator.navigateBack() } }
                                    )
                                }

                                entry<Route.Recap> {
                                    RecapScreenRoot(
                                        onBackClick = { scope.launch { navigator.navigateBack() } }
                                    )
                                }

                                entry<Route.CoinFlip> {
                                    CoinFlipScreen(
                                        onBackClick = { scope.launch { navigator.navigateBack() } }
                                    )
                                }

                                entry<Route.FingerPicker> {
                                    FingerPickerScreen(
                                        onBackClick = { scope.launch { navigator.navigateBack() } }
                                    )
                                }

                                entry<Route.FuelCalculator> {
                                    FuelCalculatorScreenRoot(
                                        onBackClick = { scope.launch { navigator.navigateBack() } }
                                    )
                                }

                                entry<Route.Game2048> {
                                    Game2048ScreenRoot(
                                        onBackClick = { scope.launch { navigator.navigateBack() } }
                                    )
                                }

                                entry<Route.Honeycomb> {
                                    HoneycombScreenRoot(
                                        onBackClick = { scope.launch { navigator.navigateBack() } }
                                    )
                                }

                                entry<Route.Crossword> {
                                    CrosswordScreenRoot(
                                        onBackClick = { scope.launch { navigator.navigateBack() } }
                                    )
                                }

                                entry<Route.Wordle> {
                                    WordleScreenRoot(
                                        onBackClick = { scope.launch { navigator.navigateBack() } }
                                    )
                                }

                                entry<Route.FeatureQuiz> {
                                    FeatureQuizScreenRoot(
                                        voteRow = { entry, onVoteClick -> FeedbackVoteRow(entry = entry, onVoteClick = onVoteClick) }
                                    )
                                }

                                entry<Route.Schneaggguess> {
                                    SchneaggguessSelectorRoot(
                                        onBackClick = { scope.launch { navigator.navigateBack() } }
                                    )
                                }

                                entry<Route.SchneaggguessGame> { route ->
                                    SchneaggguessGameRoot(
                                        regionId = route.regionId,
                                        onBackClick = { scope.launch { navigator.navigateBack() } }
                                    )
                                }

                                entry<Route.LiveGames> { LiveGamesRoot() }
                            }
                        )

                    if (sessionRestored) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                            userScrollEnabled = navigationState.enableSwipeNavigation,
                            key = { pageIndex ->
                                visibleTopLevelRoutes.getOrNull(pageIndex)?.let { it::class.simpleName ?: it.toString() } ?: pageIndex.toString()
                            }
                        ) { pageIndex ->
                            val tabKey = visibleTopLevelRoutes.getOrNull(pageIndex)
                            val entries = entriesMap[tabKey]
                            if (!entries.isNullOrEmpty()) {
                                NavDisplay(
                                    entries = entries.withPageSavedState(),
                                    onBack = { scope.launch { navigator.navigateBack() } },
                                    // Routes marked as bottom sheet (UserPopup, EventDetail) or dialog are drawn over the screen below
                                    sceneStrategies = listOf(BottomSheetSceneStrategy(), DialogSceneStrategy()),
                                    // HorizontalPager centers pages vertically by default; without an explicit
                                    // fillMaxSize, screens shorter than the viewport wrap-size and get centered,
                                    // showing a top gap instead of just filling down to the bottom nav bar.
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }


                }
            }
        }




    }
}

/**
 * Opening the notification areas drops an older copy first: both the notification and the
 * Schneaggmap settings link to them and they link back, so the screens never pile up.
 */
private val singleNotificationAreas = Navigator.NavigationOptions(
    removeAllScreensByClass = listOf(Route.NotificationAreas::class)
)
