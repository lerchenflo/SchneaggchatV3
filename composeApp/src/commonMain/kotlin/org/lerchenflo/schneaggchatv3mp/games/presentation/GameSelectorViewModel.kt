package org.lerchenflo.schneaggchatv3mp.games.presentation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewQuilt
import androidx.compose.material.icons.filled.Abc
import androidx.compose.material.icons.filled.AdsClick
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BedroomBaby
import androidx.compose.material.icons.filled.Blind
import androidx.compose.material.icons.filled.Castle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Dataset
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Grid3x3
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Hive
import androidx.compose.material.icons.filled.House
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.ViewColumn
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.featurequiz_description
import schneaggchatv3mp.composeapp.generated.resources.featurequiz_title
import schneaggchatv3mp.composeapp.generated.resources.games_2048_description
import schneaggchatv3mp.composeapp.generated.resources.games_2048_title
import schneaggchatv3mp.composeapp.generated.resources.games_cchallenge_description
import schneaggchatv3mp.composeapp.generated.resources.games_cchallenge_title
import schneaggchatv3mp.composeapp.generated.resources.games_coinflip_title
import schneaggchatv3mp.composeapp.generated.resources.games_crossword_description
import schneaggchatv3mp.composeapp.generated.resources.games_crossword_title
import schneaggchatv3mp.composeapp.generated.resources.games_dartcounter_description
import schneaggchatv3mp.composeapp.generated.resources.games_dartcounter_title
import schneaggchatv3mp.composeapp.generated.resources.games_jasscounter_description
import schneaggchatv3mp.composeapp.generated.resources.games_jasscounter_title
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggguess_description
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggguess_title
import schneaggchatv3mp.composeapp.generated.resources.games_fingerpicker_title
import schneaggchatv3mp.composeapp.generated.resources.games_fourinarow_description
import schneaggchatv3mp.composeapp.generated.resources.games_fourinarow_title
import schneaggchatv3mp.composeapp.generated.resources.games_gridrush_description
import schneaggchatv3mp.composeapp.generated.resources.games_gridrush_title
import schneaggchatv3mp.composeapp.generated.resources.games_honeycomb_description
import schneaggchatv3mp.composeapp.generated.resources.games_honeycomb_title
import schneaggchatv3mp.composeapp.generated.resources.games_morse_description
import schneaggchatv3mp.composeapp.generated.resources.games_morse_title
import schneaggchatv3mp.composeapp.generated.resources.games_oddoneout_description
import schneaggchatv3mp.composeapp.generated.resources.games_oddoneout_title
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggahus_description
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggahus_title
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggrodeo_description
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggrodeo_title
import schneaggchatv3mp.composeapp.generated.resources.games_stack_tower
import schneaggchatv3mp.composeapp.generated.resources.games_stack_tower_description
import schneaggchatv3mp.composeapp.generated.resources.games_tetris_description
import schneaggchatv3mp.composeapp.generated.resources.games_tetris_title
import schneaggchatv3mp.composeapp.generated.resources.games_tictactoe_description
import schneaggchatv3mp.composeapp.generated.resources.games_tictactoe_title
import schneaggchatv3mp.composeapp.generated.resources.games_undercover_description
import schneaggchatv3mp.composeapp.generated.resources.games_undercover_title
import schneaggchatv3mp.composeapp.generated.resources.games_wordle_description
import schneaggchatv3mp.composeapp.generated.resources.games_wordle_title
import schneaggchatv3mp.composeapp.generated.resources.games_yahtzee_description
import schneaggchatv3mp.composeapp.generated.resources.games_yahtzee_title
import schneaggchatv3mp.composeapp.generated.resources.tools_coinflip_description
import schneaggchatv3mp.composeapp.generated.resources.tools_fingerpicker_description
import schneaggchatv3mp.composeapp.generated.resources.tools_fuel_description
import schneaggchatv3mp.composeapp.generated.resources.tools_fuel_title

enum class SelectorTab { SOLO, MULTIPLAYER, TOOLS }

//Shared over the whole games nav graph, owns the list of selectable games
class GameSelectorViewModel : ViewModel() {

    // Kept here and not in the screen: a game covers the list, and the open tab must still be there afterwards
    private val _selectedTab = MutableStateFlow(SelectorTab.SOLO)
    val selectedTab: StateFlow<SelectorTab> = _selectedTab.asStateFlow()

    fun selectTab(tab: SelectorTab) {
        _selectedTab.value = tab
    }

    val gamesList = listOf(
        GameScreenElement(
            title = Res.string.games_gridrush_title,
            description = Res.string.games_gridrush_description,
            icon = Icons.Default.Dataset,
            route = Route.GridRush,
            inDev = GameId.GRIDRUSH.indev,
            gameId = GameId.GRIDRUSH,
            daily = true
        ),
        GameScreenElement(
            title = Res.string.games_cchallenge_title,
            description = Res.string.games_cchallenge_description,
            icon = Icons.Default.Code,
            route = Route.CChallenge,
            inDev = GameId.C_CHALLENGE.indev,
            gameId = GameId.C_CHALLENGE,
            daily = true
        ),
        GameScreenElement(
            title = Res.string.games_schneaggguess_title,
            description = Res.string.games_schneaggguess_description,
            icon = Icons.Default.TravelExplore,
            route = Route.Schneaggguess,
            inDev = GameId.SCHNEAGGGUESS.indev,
            gameId = GameId.SCHNEAGGGUESS,
            daily = true
        ),
        GameScreenElement(
            title = Res.string.games_schneaggrodeo_title,
            description = Res.string.games_schneaggrodeo_description,
            icon = Icons.Default.BedroomBaby, // the rocking horse is the closest thing to a horse
            route = Route.SchneaggRodeo,
            inDev = GameId.SCHNEAGG_RODEO.indev,
            gameId = GameId.SCHNEAGG_RODEO
        ),
        GameScreenElement(
            title = Res.string.games_crossword_title,
            description = Res.string.games_crossword_description,
            icon = Icons.Default.Abc,
            route = Route.Crossword,
            inDev = GameId.CROSSWORD.indev,
            gameId = GameId.CROSSWORD
        ),
        GameScreenElement(
            title = Res.string.games_wordle_title,
            description = Res.string.games_wordle_description,
            icon = Icons.Default.Apps,
            route = Route.Wordle,
            inDev = GameId.WORDLE.indev,
            gameId = GameId.WORDLE
        ),





        GameScreenElement(
            title = Res.string.games_schneaggahus_title,
            description = Res.string.games_schneaggahus_description,
            icon = Icons.Default.House,
            route = Route.SchneaggaHus,
            inDev = GameId.SCHNEAGGAHUS.indev,
            gameId = GameId.SCHNEAGGAHUS
        ),
        GameScreenElement(
            title = Res.string.games_tetris_title,
            description = Res.string.games_tetris_description,
            icon = Icons.AutoMirrored.Filled.ViewQuilt,
            route = Route.Tetris,
            inDev = GameId.TETRIS.indev,
            gameId = GameId.TETRIS
        ),
        GameScreenElement(
            title = Res.string.games_stack_tower,
            description = Res.string.games_stack_tower_description,
            icon = Icons.Default.Castle,
            route = Route.TowerStack,
            inDev = GameId.TOWERSTACK.indev,
            gameId = GameId.TOWERSTACK
        ),
        GameScreenElement(
            title = Res.string.games_2048_title,
            description = Res.string.games_2048_description,
            icon = Icons.Default.GridOn,
            route = Route.Game2048,
            inDev = GameId.GAME_2048.indev,
            gameId = GameId.GAME_2048
        ),
        GameScreenElement(
            title = Res.string.games_honeycomb_title,
            description = Res.string.games_honeycomb_description,
            icon = Icons.Default.Hive,
            route = Route.Honeycomb,
            inDev = GameId.HONEYCOMB.indev,
            gameId = GameId.HONEYCOMB
        ),
        GameScreenElement(
            title = Res.string.games_morse_title,
            description = Res.string.games_morse_description,
            icon = Icons.Default.GraphicEq,
            route = Route.Morse,
            inDev = GameId.MORSE.indev,
            gameId = GameId.MORSE
        ),
        GameScreenElement(
            title = Res.string.games_oddoneout_title,
            description = Res.string.games_oddoneout_description,
            icon = Icons.Default.Search,
            route = Route.OddOneOut,
            inDev = GameId.ODDONEOUT.indev,
            gameId = GameId.ODDONEOUT
        ),
        GameScreenElement(
            title = Res.string.featurequiz_title,
            description = Res.string.featurequiz_description,
            icon = Icons.Default.Psychology,
            route = Route.FeatureQuiz,
            inDev = GameId.FEATURE_QUIZ.indev,
            gameId = GameId.FEATURE_QUIZ,
        ),




        GameScreenElement(
            title = Res.string.games_dartcounter_title,
            description = Res.string.games_dartcounter_description,
            icon = Icons.Default.AdsClick, // ma darf sich gern was besseres usdenka
            route = Route.DartCounter,
            inDev = GameId.DART_COUNTER.indev,
            gameId = GameId.DART_COUNTER
        ),
        GameScreenElement(
            title = Res.string.games_jasscounter_title,
            description = Res.string.games_jasscounter_description,
            icon = Icons.Default.Style,
            route = Route.JassCounter,
            inDev = GameId.JASS_COUNTER.indev,
            gameId = GameId.JASS_COUNTER
        ),
        GameScreenElement(
            title = Res.string.games_undercover_title,
            description = Res.string.games_undercover_description,
            icon = Icons.Default.Blind,
            route = Route.Undercover,
            inDev = GameId.UNDERCOVER.indev,
            gameId = GameId.UNDERCOVER
        ),
        GameScreenElement(
            title = Res.string.games_tictactoe_title,
            description = Res.string.games_tictactoe_description,
            icon = Icons.Default.Grid3x3,
            route = Route.TicTacToe,
            inDev = GameId.TIC_TAC_TOE.indev,
            gameId = GameId.TIC_TAC_TOE
        ),
        GameScreenElement(
            title = Res.string.games_fourinarow_title,
            description = Res.string.games_fourinarow_description,
            icon = Icons.Default.ViewColumn,
            route = Route.FourInARow,
            inDev = GameId.FOUR_IN_A_ROW.indev,
            gameId = GameId.FOUR_IN_A_ROW
        ),
        GameScreenElement(
            title = Res.string.games_yahtzee_title,
            description = Res.string.games_yahtzee_description,
            icon = Icons.Default.Star,
            route = Route.Yatzi,
            inDev = GameId.YATZI.indev,
            gameId = GameId.YATZI
        ),
    )

    /**
     * Utilities rather than games: nothing here is played, scored or has a leaderboard, so they
     * live behind their own tab instead of a "games without highscores" leftover section.
     */
    val toolsList = listOf(
        GameScreenElement(
            title = Res.string.games_coinflip_title,
            description = Res.string.tools_coinflip_description,
            icon = Icons.Default.MonetizationOn,
            route = Route.CoinFlip,
            inDev = false
        ),
        GameScreenElement(
            title = Res.string.games_fingerpicker_title,
            description = Res.string.tools_fingerpicker_description,
            icon = Icons.Default.TouchApp,
            route = Route.FingerPicker,
            inDev = false
        ),
        GameScreenElement(
            title = Res.string.tools_fuel_title,
            description = Res.string.tools_fuel_description,
            icon = Icons.Default.LocalGasStation,
            route = Route.FuelCalculator,
            inDev = false
        ),
    )
}
