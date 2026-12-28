package org.lerchenflo.schneaggchatv3mp.sharedUi.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.mp.KoinPlatformTools
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.utilities.annotations.ComboAnnotationTypes
import org.lerchenflo.schneaggchatv3mp.utilities.ui.SnackbarManager
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.annotation_unknown_event_info
import schneaggchatv3mp.composeapp.generated.resources.annotation_unknown_feedback_info
import schneaggchatv3mp.composeapp.generated.resources.annotation_unknown_game_info
import schneaggchatv3mp.composeapp.generated.resources.annotation_unknown_location_info
import schneaggchatv3mp.composeapp.generated.resources.annotation_unknown_settings_info
import schneaggchatv3mp.composeapp.generated.resources.annotation_unknown_tag_info
import schneaggchatv3mp.composeapp.generated.resources.games_2048_title
import schneaggchatv3mp.composeapp.generated.resources.games_coinflip_title
import schneaggchatv3mp.composeapp.generated.resources.games_dartcounter_title
import schneaggchatv3mp.composeapp.generated.resources.games_fingerpicker_title
import schneaggchatv3mp.composeapp.generated.resources.games_fourinarow_title
import schneaggchatv3mp.composeapp.generated.resources.games_jasscounter_title
import schneaggchatv3mp.composeapp.generated.resources.games_gridrush_title
import schneaggchatv3mp.composeapp.generated.resources.games_morse_title
import schneaggchatv3mp.composeapp.generated.resources.games_oddoneout_title
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggahus_title
import schneaggchatv3mp.composeapp.generated.resources.games_stack_tower
import schneaggchatv3mp.composeapp.generated.resources.games_tetris_title
import schneaggchatv3mp.composeapp.generated.resources.games_tictactoe_title
import schneaggchatv3mp.composeapp.generated.resources.games_undercover_title
import schneaggchatv3mp.composeapp.generated.resources.games_yahtzee_title
import schneaggchatv3mp.composeapp.generated.resources.live_game_runner_title
import schneaggchatv3mp.composeapp.generated.resources.unknown_event
import schneaggchatv3mp.composeapp.generated.resources.unknown_feedback
import schneaggchatv3mp.composeapp.generated.resources.unknown_game
import schneaggchatv3mp.composeapp.generated.resources.unknown_location
import schneaggchatv3mp.composeapp.generated.resources.unknown_settings_page
import schneaggchatv3mp.composeapp.generated.resources.unknown_tag
import kotlin.time.Clock

/**
 * Default [ComboAnnotationSource]s, self-contained: names come from [ComboAnnotationNames] and
 * clicks navigate via the [Navigator] singleton, so callers of [ComboText] / [ComboInputField]
 * don't need to provide anything.
 *
 * Extend this list when adding new annotation types.
 */
@Composable
fun rememberComboAnnotationSources(): List<ComboAnnotationSource> {
    // getOrNull keeps @Previews (no Koin context) working — they just render raw text
    val koin = KoinPlatformTools.defaultContext().getOrNull() ?: return emptyList()
    // Shared UI used inside many screens, so it reads the app-wide names itself instead of
    // getting them from every host ViewModel
    val annotationNames = remember(koin) { koin.get<ComboAnnotationNames>() }
    val userRepository = remember(koin) { koin.get<UserRepository>() }

    val navigator = remember(koin) { koin.get<Navigator>() }
    val scope = rememberCoroutineScope()

    // Collected once for the app (see ComboAnnotationNames), each text only subscribes
    val locationNames by annotationNames.locationNames.collectAsState()
    val userNames by annotationNames.userNames.collectAsState()
    val eventNames by annotationNames.eventNames.collectAsState()
    val feedbackNames by annotationNames.feedbackNames.collectAsState()
    val mentionableTags by annotationNames.mentionableTags.collectAsState()
    val ownTagIds by annotationNames.ownTagIds.collectAsState()
    val language = currentAppLanguage()
    val tagNames = remember(mentionableTags, language) {
        mentionableTags.associate { it.id to it.names.nameFor(language) }
    }
    val friendIds by annotationNames.friendIds.collectAsState()

    val userNameText = rememberUserIdentityNameText()
    val unknownUser = userNameText(null)
    val unknownLocation = stringResource(Res.string.unknown_location)
    val unknownEvent = stringResource(Res.string.unknown_event)
    val unknownGame = stringResource(Res.string.unknown_game)
    val unknownLocationInfo = stringResource(Res.string.annotation_unknown_location_info)
    val unknownEventInfo = stringResource(Res.string.annotation_unknown_event_info)
    val unknownGameInfo = stringResource(Res.string.annotation_unknown_game_info)
    val unknownFeedback = stringResource(Res.string.unknown_feedback)
    val unknownFeedbackInfo = stringResource(Res.string.annotation_unknown_feedback_info)
    val unknownSettingsPage = stringResource(Res.string.unknown_settings_page)
    val unknownSettingsInfo = stringResource(Res.string.annotation_unknown_settings_info)
    val settingsNames = SettingsAnnotationPage.entries.associate { it.key to stringResource(it.title) }
    val unknownTag = stringResource(Res.string.unknown_tag)
    val unknownTagInfo = stringResource(Res.string.annotation_unknown_tag_info)

    val gameTetrisTitle = stringResource(Res.string.games_tetris_title)
    val gameTowerstackTitle = stringResource(Res.string.games_stack_tower)
    val gameMorseTitle = stringResource(Res.string.games_morse_title)
    val gameSchneaggaHusTitle = stringResource(Res.string.games_schneaggahus_title)
    val gameGridRushTitle = stringResource(Res.string.games_gridrush_title)
    val gameOddOneOutTitle = stringResource(Res.string.games_oddoneout_title)
    val gameCoinFlipTitle = stringResource(Res.string.games_coinflip_title)
    val gameFingerPickerTitle = stringResource(Res.string.games_fingerpicker_title)
    val gameDartCounterTitle = stringResource(Res.string.games_dartcounter_title)
    val gameJassCounterTitle = stringResource(Res.string.games_jasscounter_title)
    val gameUndercoverTitle = stringResource(Res.string.games_undercover_title)
    val gameTicTacToeTitle = stringResource(Res.string.games_tictactoe_title)
    val gameFourInARowTitle = stringResource(Res.string.games_fourinarow_title)
    val gameYatziTitle = stringResource(Res.string.games_yahtzee_title)
    val game2048Title = stringResource(Res.string.games_2048_title)
    val gameSnailRushTitle = stringResource(Res.string.live_game_runner_title)

    val gameNames = remember(
        gameTetrisTitle, gameTowerstackTitle, gameMorseTitle, gameSchneaggaHusTitle,
        gameGridRushTitle, gameOddOneOutTitle, gameCoinFlipTitle, gameFingerPickerTitle,
        gameDartCounterTitle, gameJassCounterTitle, gameUndercoverTitle, gameTicTacToeTitle, gameFourInARowTitle, gameYatziTitle, game2048Title, gameSnailRushTitle
    ) {
        mapOf(
            "tetris" to gameTetrisTitle,
            "towerstack" to gameTowerstackTitle,
            "morse" to gameMorseTitle,
            "schneaggahus" to gameSchneaggaHusTitle,
            "gridrush" to gameGridRushTitle,
            "oddoneout" to gameOddOneOutTitle,
            "coinflip" to gameCoinFlipTitle,
            "fingerpicker" to gameFingerPickerTitle,
            "dartcounter" to gameDartCounterTitle,
            "jasscounter" to gameJassCounterTitle,
            "undercover" to gameUndercoverTitle,
            "tictactoe" to gameTicTacToeTitle,
            "fourinarow" to gameFourInARowTitle,
            "yatzi" to gameYatziTitle,
            "2048" to game2048Title,
            "snailrush" to gameSnailRushTitle,
        )
    }

    return remember(
        locationNames, userNames, gameNames, eventNames, feedbackNames, settingsNames, friendIds, userNameText,
        unknownLocation, unknownEvent, unknownGame, unknownLocationInfo, unknownEventInfo, unknownGameInfo,
        unknownFeedback, unknownFeedbackInfo, unknownSettingsPage, unknownSettingsInfo,
        tagNames, ownTagIds, unknownTag, unknownTagInfo
    ) {
        // Every user (also one not stored here) gets the user popup: a friend Message / Call /
        // Info, anyone else a friend request (user, 2026-11-28)
        val openUser: (String) -> Unit = { userId ->
            // The own tag too: then only picture and name (user, 2026-11-29)
            scope.launch {
                val user = userRepository.getUserById(userId)
                navigator.navigate(Route.UserPopup(userId = userId, name = user?.displayName))
            }
        }
        listOf(
            ComboAnnotationSource(
                type = ComboAnnotationTypes.MAP_LOCATION,
                names = locationNames,
                unresolvedName = unknownLocation,
                onUnresolvedClick = { SnackbarManager.showMessage(unknownLocationInfo) },
                onClick = { entryId ->
                    scope.launch {
                        navigator.navigate(
                            Route.Schneaggmap(
                                initialEntryId = entryId,
                                openRequestId = Clock.System.now().toEpochMilliseconds()
                            )
                        )
                    }
                }
            ),
            ComboAnnotationSource(
                type = ComboAnnotationTypes.USER,
                names = userNames.mapValues { (_, name) -> userNameText(name) },
                unresolvedName = unknownUser,
                onClick = openUser,
                onUnresolvedClick = openUser,
                preferredIds = friendIds,
                onUnresolved = annotationNames::lookUpUsers,
            ),
            ComboAnnotationSource(
                type = ComboAnnotationTypes.EVENT,
                names = eventNames,
                unresolvedName = unknownEvent,
                onUnresolvedClick = { SnackbarManager.showMessage(unknownEventInfo) },
                onClick = { eventId ->
                    scope.launch { navigator.navigate(Route.EventDetail(eventId = eventId)) }
                }
            ),
            ComboAnnotationSource(
                type = ComboAnnotationTypes.GAME,
                names = gameNames,
                unresolvedName = unknownGame,
                onUnresolvedClick = { SnackbarManager.showMessage(unknownGameInfo) },
                onClick = { gameKey ->
                    val route = when (gameKey) {
                        "tetris" -> Route.Tetris
                        "towerstack" -> Route.TowerStack
                        "morse" -> Route.Morse
                        "schneaggahus" -> Route.SchneaggaHus
                        "gridrush" -> Route.GridRush
                        "oddoneout" -> Route.OddOneOut
                        "coinflip" -> Route.CoinFlip
                        "fingerpicker" -> Route.FingerPicker
                        "dartcounter" -> Route.DartCounter
                        "jasscounter" -> Route.JassCounter
                        "undercover" -> Route.Undercover
                        "tictactoe" -> Route.TicTacToe
                        "fourinarow" -> Route.FourInARow
                        "yatzi" -> Route.Yatzi
                        "2048" -> Route.Game2048
                        "snailrush" -> Route.SnailRush
                        else -> Route.GamesSelector
                    }
                    scope.launch { navigator.navigate(route) }
                }
            ),
            ComboAnnotationSource(
                type = ComboAnnotationTypes.FEEDBACK,
                names = feedbackNames,
                unresolvedName = unknownFeedback,
                onUnresolvedClick = { SnackbarManager.showMessage(unknownFeedbackInfo) },
                onClick = { entryId ->
                    scope.launch { navigator.navigate(Route.Feedback(openEntryId = entryId)) }
                }
            ),
            ComboAnnotationSource(
                type = ComboAnnotationTypes.SETTINGS,
                names = settingsNames,
                unresolvedName = unknownSettingsPage,
                onUnresolvedClick = { SnackbarManager.showMessage(unknownSettingsInfo) },
                onClick = { key ->
                    val page = SettingsAnnotationPage.of(key) ?: return@ComboAnnotationSource
                    scope.launch { navigator.navigate(page.route) }
                }
            ),
            // Tapping a tag does nothing (user, 2026-12-05); only the chat members' tags are suggested
            ComboAnnotationSource(
                type = ComboAnnotationTypes.TAG,
                names = tagNames,
                unresolvedName = unknownTag,
                onUnresolvedClick = { SnackbarManager.showMessage(unknownTagInfo) },
                suggestOnlyContextIds = true,
                ownIds = ownTagIds,
            )
        )
    }
}
