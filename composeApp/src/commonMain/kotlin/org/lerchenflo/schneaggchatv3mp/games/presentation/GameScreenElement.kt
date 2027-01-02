package org.lerchenflo.schneaggchatv3mp.games.presentation

import org.jetbrains.compose.resources.StringResource
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.featurequiz_description
import schneaggchatv3mp.composeapp.generated.resources.featurequiz_keywords
import schneaggchatv3mp.composeapp.generated.resources.featurequiz_title
import schneaggchatv3mp.composeapp.generated.resources.games_2048_description
import schneaggchatv3mp.composeapp.generated.resources.games_2048_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_2048_title
import schneaggchatv3mp.composeapp.generated.resources.games_cchallenge_description
import schneaggchatv3mp.composeapp.generated.resources.games_cchallenge_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_cchallenge_title
import schneaggchatv3mp.composeapp.generated.resources.games_coinflip_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_coinflip_title
import schneaggchatv3mp.composeapp.generated.resources.games_crossword_description
import schneaggchatv3mp.composeapp.generated.resources.games_crossword_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_crossword_title
import schneaggchatv3mp.composeapp.generated.resources.games_dartcounter_description
import schneaggchatv3mp.composeapp.generated.resources.games_dartcounter_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_dartcounter_title
import schneaggchatv3mp.composeapp.generated.resources.games_fingerpicker_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_fingerpicker_title
import schneaggchatv3mp.composeapp.generated.resources.games_fourinarow_description
import schneaggchatv3mp.composeapp.generated.resources.games_fourinarow_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_fourinarow_title
import schneaggchatv3mp.composeapp.generated.resources.games_gridrush_description
import schneaggchatv3mp.composeapp.generated.resources.games_gridrush_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_gridrush_title
import schneaggchatv3mp.composeapp.generated.resources.games_honeycomb_description
import schneaggchatv3mp.composeapp.generated.resources.games_honeycomb_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_honeycomb_title
import schneaggchatv3mp.composeapp.generated.resources.games_jasscounter_description
import schneaggchatv3mp.composeapp.generated.resources.games_jasscounter_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_jasscounter_title
import schneaggchatv3mp.composeapp.generated.resources.games_morse_description
import schneaggchatv3mp.composeapp.generated.resources.games_morse_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_morse_title
import schneaggchatv3mp.composeapp.generated.resources.games_oddoneout_description
import schneaggchatv3mp.composeapp.generated.resources.games_oddoneout_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_oddoneout_title
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggahus_description
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggahus_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggahus_title
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggguess_description
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggguess_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggguess_title
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggrodeo_description
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggrodeo_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggrodeo_title
import schneaggchatv3mp.composeapp.generated.resources.games_snailrush_description
import schneaggchatv3mp.composeapp.generated.resources.games_stack_tower
import schneaggchatv3mp.composeapp.generated.resources.games_stack_tower_description
import schneaggchatv3mp.composeapp.generated.resources.games_stack_tower_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_tetris_description
import schneaggchatv3mp.composeapp.generated.resources.games_tetris_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_tetris_title
import schneaggchatv3mp.composeapp.generated.resources.games_tictactoe_description
import schneaggchatv3mp.composeapp.generated.resources.games_tictactoe_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_tictactoe_title
import schneaggchatv3mp.composeapp.generated.resources.games_undercover_description
import schneaggchatv3mp.composeapp.generated.resources.games_undercover_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_undercover_title
import schneaggchatv3mp.composeapp.generated.resources.games_wordle_description
import schneaggchatv3mp.composeapp.generated.resources.games_wordle_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_wordle_title
import schneaggchatv3mp.composeapp.generated.resources.games_yahtzee_description
import schneaggchatv3mp.composeapp.generated.resources.games_yahtzee_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_yahtzee_title
import schneaggchatv3mp.composeapp.generated.resources.live_game_runner_keywords
import schneaggchatv3mp.composeapp.generated.resources.live_game_runner_title
import schneaggchatv3mp.composeapp.generated.resources.tools_coinflip_description
import schneaggchatv3mp.composeapp.generated.resources.tools_fingerpicker_description
import schneaggchatv3mp.composeapp.generated.resources.tools_fuel_description
import schneaggchatv3mp.composeapp.generated.resources.tools_fuel_keywords
import schneaggchatv3mp.composeapp.generated.resources.tools_fuel_title

// Des isch für an GameSelector zum des hoffentlich a kle cleaner macha
data class GameScreenElement(
    val title: StringResource,
    // Hidden words the search finds it by, see LiveGameId.keywords
    val keywords: StringResource,
    val description: StringResource? = null,
    val route: Route,
    val inDev : Boolean,
    // Set for games with a server leaderboard: enables the highscore button + difficulty selection
    val gameId: GameId? = null,
    // Daily games get their own section at the top of the selector
    val daily: Boolean = false,
    // Off for a game that shows its boards itself
    val hasHighscoreButton: Boolean = gameId != null,
)

/** Every game of the selector in show order. The icons are picked in GameSelectorScreen.kt. */
val selectorGames = listOf(
    GameScreenElement(
        title = Res.string.games_gridrush_title,
        keywords = Res.string.games_gridrush_keywords,
        description = Res.string.games_gridrush_description,
        route = Route.GridRush,
        inDev = GameId.GRIDRUSH.indev,
        gameId = GameId.GRIDRUSH,
        daily = true
    ),
    GameScreenElement(
        title = Res.string.games_cchallenge_title,
        keywords = Res.string.games_cchallenge_keywords,
        description = Res.string.games_cchallenge_description,
        route = Route.CChallenge,
        inDev = GameId.C_CHALLENGE.indev,
        gameId = GameId.C_CHALLENGE,
        daily = true
    ),
    GameScreenElement(
        title = Res.string.games_schneaggguess_title,
        keywords = Res.string.games_schneaggguess_keywords,
        description = Res.string.games_schneaggguess_description,
        route = Route.Schneaggguess,
        inDev = GameId.SCHNEAGGGUESS.indev,
        gameId = GameId.SCHNEAGGGUESS,
        daily = true,
        // One board per region, on the region map in the game
        hasHighscoreButton = false
    ),
    GameScreenElement(
        title = Res.string.games_schneaggrodeo_title,
        keywords = Res.string.games_schneaggrodeo_keywords,
        description = Res.string.games_schneaggrodeo_description,
        route = Route.SchneaggRodeo,
        inDev = GameId.SCHNEAGG_RODEO.indev,
        gameId = GameId.SCHNEAGG_RODEO
    ),
    GameScreenElement(
        title = Res.string.live_game_runner_title,
        keywords = Res.string.live_game_runner_keywords,
        description = Res.string.games_snailrush_description,
        route = Route.SnailRush,
        inDev = GameId.SNAIL_RUSH.indev,
        gameId = GameId.SNAIL_RUSH
    ),
    GameScreenElement(
        title = Res.string.games_crossword_title,
        keywords = Res.string.games_crossword_keywords,
        description = Res.string.games_crossword_description,
        route = Route.Crossword,
        inDev = GameId.CROSSWORD.indev,
        gameId = GameId.CROSSWORD
    ),
    GameScreenElement(
        title = Res.string.games_wordle_title,
        keywords = Res.string.games_wordle_keywords,
        description = Res.string.games_wordle_description,
        route = Route.Wordle,
        inDev = GameId.WORDLE.indev,
        gameId = GameId.WORDLE
    ),
    GameScreenElement(
        title = Res.string.games_schneaggahus_title,
        keywords = Res.string.games_schneaggahus_keywords,
        description = Res.string.games_schneaggahus_description,
        route = Route.SchneaggaHus,
        inDev = GameId.SCHNEAGGAHUS.indev,
        gameId = GameId.SCHNEAGGAHUS
    ),
    GameScreenElement(
        title = Res.string.games_tetris_title,
        keywords = Res.string.games_tetris_keywords,
        description = Res.string.games_tetris_description,
        route = Route.Tetris,
        inDev = GameId.TETRIS.indev,
        gameId = GameId.TETRIS
    ),
    GameScreenElement(
        title = Res.string.games_stack_tower,
        keywords = Res.string.games_stack_tower_keywords,
        description = Res.string.games_stack_tower_description,
        route = Route.TowerStack,
        inDev = GameId.TOWERSTACK.indev,
        gameId = GameId.TOWERSTACK
    ),
    GameScreenElement(
        title = Res.string.games_2048_title,
        keywords = Res.string.games_2048_keywords,
        description = Res.string.games_2048_description,
        route = Route.Game2048,
        inDev = GameId.GAME_2048.indev,
        gameId = GameId.GAME_2048
    ),
    GameScreenElement(
        title = Res.string.games_honeycomb_title,
        keywords = Res.string.games_honeycomb_keywords,
        description = Res.string.games_honeycomb_description,
        route = Route.Honeycomb,
        inDev = GameId.HONEYCOMB.indev,
        gameId = GameId.HONEYCOMB
    ),
    GameScreenElement(
        title = Res.string.games_morse_title,
        keywords = Res.string.games_morse_keywords,
        description = Res.string.games_morse_description,
        route = Route.Morse,
        inDev = GameId.MORSE.indev,
        gameId = GameId.MORSE
    ),
    GameScreenElement(
        title = Res.string.games_oddoneout_title,
        keywords = Res.string.games_oddoneout_keywords,
        description = Res.string.games_oddoneout_description,
        route = Route.OddOneOut,
        inDev = GameId.ODDONEOUT.indev,
        gameId = GameId.ODDONEOUT
    ),
    GameScreenElement(
        title = Res.string.featurequiz_title,
        keywords = Res.string.featurequiz_keywords,
        description = Res.string.featurequiz_description,
        route = Route.FeatureQuiz,
        inDev = GameId.FEATURE_QUIZ.indev,
        gameId = GameId.FEATURE_QUIZ,
    ),
    GameScreenElement(
        title = Res.string.games_dartcounter_title,
        keywords = Res.string.games_dartcounter_keywords,
        description = Res.string.games_dartcounter_description,
        route = Route.DartCounter,
        inDev = GameId.DART_COUNTER.indev,
        gameId = GameId.DART_COUNTER
    ),
    GameScreenElement(
        title = Res.string.games_jasscounter_title,
        keywords = Res.string.games_jasscounter_keywords,
        description = Res.string.games_jasscounter_description,
        route = Route.JassCounter,
        inDev = GameId.JASS_COUNTER.indev,
        gameId = GameId.JASS_COUNTER
    ),
    GameScreenElement(
        title = Res.string.games_undercover_title,
        keywords = Res.string.games_undercover_keywords,
        description = Res.string.games_undercover_description,
        route = Route.Undercover,
        inDev = GameId.UNDERCOVER.indev,
        gameId = GameId.UNDERCOVER
    ),
    GameScreenElement(
        title = Res.string.games_tictactoe_title,
        keywords = Res.string.games_tictactoe_keywords,
        description = Res.string.games_tictactoe_description,
        route = Route.TicTacToe,
        inDev = GameId.TIC_TAC_TOE.indev,
        gameId = GameId.TIC_TAC_TOE
    ),
    GameScreenElement(
        title = Res.string.games_fourinarow_title,
        keywords = Res.string.games_fourinarow_keywords,
        description = Res.string.games_fourinarow_description,
        route = Route.FourInARow,
        inDev = GameId.FOUR_IN_A_ROW.indev,
        gameId = GameId.FOUR_IN_A_ROW
    ),
    GameScreenElement(
        title = Res.string.games_yahtzee_title,
        keywords = Res.string.games_yahtzee_keywords,
        description = Res.string.games_yahtzee_description,
        route = Route.Yatzi,
        inDev = GameId.YATZI.indev,
        gameId = GameId.YATZI
    ),
)

/**
 * Utilities rather than games: nothing here is played, scored or has a leaderboard, so they
 * live behind their own tab instead of a "games without highscores" leftover section.
 */
val selectorTools = listOf(
    GameScreenElement(
        title = Res.string.games_coinflip_title,
        keywords = Res.string.games_coinflip_keywords,
        description = Res.string.tools_coinflip_description,
        route = Route.CoinFlip,
        inDev = false
    ),
    GameScreenElement(
        title = Res.string.games_fingerpicker_title,
        keywords = Res.string.games_fingerpicker_keywords,
        description = Res.string.tools_fingerpicker_description,
        route = Route.FingerPicker,
        inDev = false
    ),
    GameScreenElement(
        title = Res.string.tools_fuel_title,
        keywords = Res.string.tools_fuel_keywords,
        description = Res.string.tools_fuel_description,
        route = Route.FuelCalculator,
        inDev = false
    ),
)
