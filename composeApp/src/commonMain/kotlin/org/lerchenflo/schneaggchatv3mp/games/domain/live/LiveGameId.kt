package org.lerchenflo.schneaggchatv3mp.games.domain.live

import org.jetbrains.compose.resources.StringResource
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.games_fourinarow_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_fourinarow_title
import schneaggchatv3mp.composeapp.generated.resources.games_oddoneout_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_oddoneout_title
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggguess_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggguess_title
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggrodeo_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggrodeo_title
import schneaggchatv3mp.composeapp.generated.resources.games_stack_tower
import schneaggchatv3mp.composeapp.generated.resources.games_stack_tower_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_tetris_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_tetris_title
import schneaggchatv3mp.composeapp.generated.resources.games_tictactoe_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_tictactoe_title
import schneaggchatv3mp.composeapp.generated.resources.games_undercover_description
import schneaggchatv3mp.composeapp.generated.resources.games_undercover_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_undercover_title
import schneaggchatv3mp.composeapp.generated.resources.games_wordle_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_wordle_title
import schneaggchatv3mp.composeapp.generated.resources.games_yahtzee_keywords
import schneaggchatv3mp.composeapp.generated.resources.games_yahtzee_title
import schneaggchatv3mp.composeapp.generated.resources.live_game_blackjack_description
import schneaggchatv3mp.composeapp.generated.resources.live_game_blackjack_keywords
import schneaggchatv3mp.composeapp.generated.resources.live_game_blackjack_title
import schneaggchatv3mp.composeapp.generated.resources.live_game_blockfall_description
import schneaggchatv3mp.composeapp.generated.resources.live_game_boom_description
import schneaggchatv3mp.composeapp.generated.resources.live_game_boom_keywords
import schneaggchatv3mp.composeapp.generated.resources.live_game_boom_title
import schneaggchatv3mp.composeapp.generated.resources.live_game_categories_description
import schneaggchatv3mp.composeapp.generated.resources.live_game_categories_keywords
import schneaggchatv3mp.composeapp.generated.resources.live_game_categories_title
import schneaggchatv3mp.composeapp.generated.resources.live_game_chess_description
import schneaggchatv3mp.composeapp.generated.resources.live_game_chess_keywords
import schneaggchatv3mp.composeapp.generated.resources.live_game_chess_title
import schneaggchatv3mp.composeapp.generated.resources.live_game_draw_description
import schneaggchatv3mp.composeapp.generated.resources.live_game_draw_keywords
import schneaggchatv3mp.composeapp.generated.resources.live_game_draw_title
import schneaggchatv3mp.composeapp.generated.resources.live_game_elements_description
import schneaggchatv3mp.composeapp.generated.resources.live_game_elements_keywords
import schneaggchatv3mp.composeapp.generated.resources.live_game_elements_title
import schneaggchatv3mp.composeapp.generated.resources.live_game_fourinarow_description
import schneaggchatv3mp.composeapp.generated.resources.live_game_guess_description
import schneaggchatv3mp.composeapp.generated.resources.live_game_io_description
import schneaggchatv3mp.composeapp.generated.resources.live_game_io_keywords
import schneaggchatv3mp.composeapp.generated.resources.live_game_io_title
import schneaggchatv3mp.composeapp.generated.resources.live_game_jass_description
import schneaggchatv3mp.composeapp.generated.resources.live_game_jass_keywords
import schneaggchatv3mp.composeapp.generated.resources.live_game_jass_title
import schneaggchatv3mp.composeapp.generated.resources.live_game_maze_description
import schneaggchatv3mp.composeapp.generated.resources.live_game_maze_keywords
import schneaggchatv3mp.composeapp.generated.resources.live_game_maze_title
import schneaggchatv3mp.composeapp.generated.resources.live_game_oddoneout_description
import schneaggchatv3mp.composeapp.generated.resources.live_game_party_description
import schneaggchatv3mp.composeapp.generated.resources.live_game_party_keywords
import schneaggchatv3mp.composeapp.generated.resources.live_game_party_title
import schneaggchatv3mp.composeapp.generated.resources.live_game_racer_description
import schneaggchatv3mp.composeapp.generated.resources.live_game_racer_keywords
import schneaggchatv3mp.composeapp.generated.resources.live_game_racer_title
import schneaggchatv3mp.composeapp.generated.resources.live_game_rodeo_description
import schneaggchatv3mp.composeapp.generated.resources.live_game_runner_description
import schneaggchatv3mp.composeapp.generated.resources.live_game_runner_keywords
import schneaggchatv3mp.composeapp.generated.resources.live_game_runner_title
import schneaggchatv3mp.composeapp.generated.resources.live_game_salt_description
import schneaggchatv3mp.composeapp.generated.resources.live_game_salt_keywords
import schneaggchatv3mp.composeapp.generated.resources.live_game_salt_title
import schneaggchatv3mp.composeapp.generated.resources.live_game_schneaggo_description
import schneaggchatv3mp.composeapp.generated.resources.live_game_schneaggo_keywords
import schneaggchatv3mp.composeapp.generated.resources.live_game_schneaggo_title
import schneaggchatv3mp.composeapp.generated.resources.live_game_swipe_description
import schneaggchatv3mp.composeapp.generated.resources.live_game_swipe_keywords
import schneaggchatv3mp.composeapp.generated.resources.live_game_swipe_title
import schneaggchatv3mp.composeapp.generated.resources.live_game_tarock_description
import schneaggchatv3mp.composeapp.generated.resources.live_game_tarock_keywords
import schneaggchatv3mp.composeapp.generated.resources.live_game_tarock_title
import schneaggchatv3mp.composeapp.generated.resources.live_game_tictactoe_description
import schneaggchatv3mp.composeapp.generated.resources.live_game_tower_description
import schneaggchatv3mp.composeapp.generated.resources.live_game_unknown
import schneaggchatv3mp.composeapp.generated.resources.live_game_who_description
import schneaggchatv3mp.composeapp.generated.resources.live_game_who_keywords
import schneaggchatv3mp.composeapp.generated.resources.live_game_who_title
import schneaggchatv3mp.composeapp.generated.resources.live_game_wordle_description
import schneaggchatv3mp.composeapp.generated.resources.live_game_yatzi_description
import schneaggchatv3mp.composeapp.generated.resources.live_update_required

/** The live games this app version can play; a lobby with any other game asks for an app update. */
enum class LiveGameId {
    SCHNEAGGGUESS_LIVE,
    SCHNEAGG_IO,
    JASS_LIVE,
    WORDLE_LIVE,
    BLOCKFALL_LIVE,
    TIC_TAC_TOE_LIVE,
    FOUR_IN_A_ROW_LIVE,
    CHESS_LIVE,
    UNDERCOVER_LIVE,
    ODD_ONE_OUT_LIVE,
    YATZI_LIVE,
    BOOM_GRID_LIVE,
    TOWER_LIVE,
    WHO_WROTE_IT_LIVE,
    MAZE_LIVE,
    SALT_LIVE,
    SWIPE_LIVE,
    TAROCK_LIVE,
    SCHNEAGGO_LIVE,
    BLACKJACK_LIVE,
    DRAW_GUESS_LIVE,
    SCHNEAGG_RODEO_LIVE,
    RUNNER_LIVE,
    ELEMENTS_LIVE,
    RACER_LIVE,
    CATEGORIES_LIVE,

    /** Several of the others in a row: only a lobby has it, its matches have the game that was drawn. */
    PARTY_LIVE;

    companion object {
        fun ofWireId(wireId: String): LiveGameId? = entries.find { it.name == wireId }
    }
}

/** A game this app version doesn't know shows as "another game". */
val LiveGameId?.title: StringResource
    get() = when (this) {
        LiveGameId.SCHNEAGGGUESS_LIVE -> Res.string.games_schneaggguess_title
        LiveGameId.SCHNEAGG_IO -> Res.string.live_game_io_title
        LiveGameId.JASS_LIVE -> Res.string.live_game_jass_title
        LiveGameId.WORDLE_LIVE -> Res.string.games_wordle_title
        LiveGameId.BLOCKFALL_LIVE -> Res.string.games_tetris_title
        LiveGameId.TIC_TAC_TOE_LIVE -> Res.string.games_tictactoe_title
        LiveGameId.FOUR_IN_A_ROW_LIVE -> Res.string.games_fourinarow_title
        LiveGameId.CHESS_LIVE -> Res.string.live_game_chess_title
        LiveGameId.ODD_ONE_OUT_LIVE -> Res.string.games_oddoneout_title
        LiveGameId.YATZI_LIVE -> Res.string.games_yahtzee_title
        LiveGameId.UNDERCOVER_LIVE -> Res.string.games_undercover_title
        LiveGameId.BOOM_GRID_LIVE -> Res.string.live_game_boom_title
        LiveGameId.TOWER_LIVE -> Res.string.games_stack_tower
        LiveGameId.WHO_WROTE_IT_LIVE -> Res.string.live_game_who_title
        LiveGameId.MAZE_LIVE -> Res.string.live_game_maze_title
        LiveGameId.SALT_LIVE -> Res.string.live_game_salt_title
        LiveGameId.SWIPE_LIVE -> Res.string.live_game_swipe_title
        LiveGameId.TAROCK_LIVE -> Res.string.live_game_tarock_title
        LiveGameId.SCHNEAGGO_LIVE -> Res.string.live_game_schneaggo_title
        LiveGameId.BLACKJACK_LIVE -> Res.string.live_game_blackjack_title
        LiveGameId.DRAW_GUESS_LIVE -> Res.string.live_game_draw_title
        LiveGameId.SCHNEAGG_RODEO_LIVE -> Res.string.games_schneaggrodeo_title
        LiveGameId.RUNNER_LIVE -> Res.string.live_game_runner_title
        LiveGameId.ELEMENTS_LIVE -> Res.string.live_game_elements_title
        LiveGameId.RACER_LIVE -> Res.string.live_game_racer_title
        LiveGameId.CATEGORIES_LIVE -> Res.string.live_game_categories_title
        LiveGameId.PARTY_LIVE -> Res.string.live_game_party_title
        null -> Res.string.live_game_unknown
    }

/**
 * Hidden words the search finds this game by, comma separated, with the known game it is like. Never shown: the names of other games are trademarks.
 * The same game alone and online shares them.
 * Keywords: search, find, game, synonyms, known names, hidden
 */
val LiveGameId?.keywords: StringResource
    get() = when (this) {
        LiveGameId.SCHNEAGGGUESS_LIVE -> Res.string.games_schneaggguess_keywords
        LiveGameId.SCHNEAGG_IO -> Res.string.live_game_io_keywords
        LiveGameId.JASS_LIVE -> Res.string.live_game_jass_keywords
        LiveGameId.WORDLE_LIVE -> Res.string.games_wordle_keywords
        LiveGameId.BLOCKFALL_LIVE -> Res.string.games_tetris_keywords
        LiveGameId.TIC_TAC_TOE_LIVE -> Res.string.games_tictactoe_keywords
        LiveGameId.FOUR_IN_A_ROW_LIVE -> Res.string.games_fourinarow_keywords
        LiveGameId.CHESS_LIVE -> Res.string.live_game_chess_keywords
        LiveGameId.ODD_ONE_OUT_LIVE -> Res.string.games_oddoneout_keywords
        LiveGameId.YATZI_LIVE -> Res.string.games_yahtzee_keywords
        LiveGameId.UNDERCOVER_LIVE -> Res.string.games_undercover_keywords
        LiveGameId.BOOM_GRID_LIVE -> Res.string.live_game_boom_keywords
        LiveGameId.TOWER_LIVE -> Res.string.games_stack_tower_keywords
        LiveGameId.WHO_WROTE_IT_LIVE -> Res.string.live_game_who_keywords
        LiveGameId.MAZE_LIVE -> Res.string.live_game_maze_keywords
        LiveGameId.SALT_LIVE -> Res.string.live_game_salt_keywords
        LiveGameId.SWIPE_LIVE -> Res.string.live_game_swipe_keywords
        LiveGameId.TAROCK_LIVE -> Res.string.live_game_tarock_keywords
        LiveGameId.SCHNEAGGO_LIVE -> Res.string.live_game_schneaggo_keywords
        LiveGameId.BLACKJACK_LIVE -> Res.string.live_game_blackjack_keywords
        LiveGameId.DRAW_GUESS_LIVE -> Res.string.live_game_draw_keywords
        LiveGameId.SCHNEAGG_RODEO_LIVE -> Res.string.games_schneaggrodeo_keywords
        LiveGameId.RUNNER_LIVE -> Res.string.live_game_runner_keywords
        LiveGameId.ELEMENTS_LIVE -> Res.string.live_game_elements_keywords
        LiveGameId.RACER_LIVE -> Res.string.live_game_racer_keywords
        LiveGameId.CATEGORIES_LIVE -> Res.string.live_game_categories_keywords
        LiveGameId.PARTY_LIVE -> Res.string.live_game_party_keywords
        null -> Res.string.live_game_unknown
    }

val LiveGameId?.description: StringResource
    get() = when (this) {
        LiveGameId.SCHNEAGGGUESS_LIVE -> Res.string.live_game_guess_description
        LiveGameId.SCHNEAGG_IO -> Res.string.live_game_io_description
        LiveGameId.JASS_LIVE -> Res.string.live_game_jass_description
        LiveGameId.WORDLE_LIVE -> Res.string.live_game_wordle_description
        LiveGameId.BLOCKFALL_LIVE -> Res.string.live_game_blockfall_description
        LiveGameId.TIC_TAC_TOE_LIVE -> Res.string.live_game_tictactoe_description
        LiveGameId.FOUR_IN_A_ROW_LIVE -> Res.string.live_game_fourinarow_description
        LiveGameId.CHESS_LIVE -> Res.string.live_game_chess_description
        LiveGameId.ODD_ONE_OUT_LIVE -> Res.string.live_game_oddoneout_description
        LiveGameId.YATZI_LIVE -> Res.string.live_game_yatzi_description
        LiveGameId.UNDERCOVER_LIVE -> Res.string.games_undercover_description
        LiveGameId.BOOM_GRID_LIVE -> Res.string.live_game_boom_description
        LiveGameId.TOWER_LIVE -> Res.string.live_game_tower_description
        LiveGameId.WHO_WROTE_IT_LIVE -> Res.string.live_game_who_description
        LiveGameId.MAZE_LIVE -> Res.string.live_game_maze_description
        LiveGameId.SALT_LIVE -> Res.string.live_game_salt_description
        LiveGameId.SWIPE_LIVE -> Res.string.live_game_swipe_description
        LiveGameId.TAROCK_LIVE -> Res.string.live_game_tarock_description
        LiveGameId.SCHNEAGGO_LIVE -> Res.string.live_game_schneaggo_description
        LiveGameId.BLACKJACK_LIVE -> Res.string.live_game_blackjack_description
        LiveGameId.DRAW_GUESS_LIVE -> Res.string.live_game_draw_description
        LiveGameId.SCHNEAGG_RODEO_LIVE -> Res.string.live_game_rodeo_description
        LiveGameId.RUNNER_LIVE -> Res.string.live_game_runner_description
        LiveGameId.ELEMENTS_LIVE -> Res.string.live_game_elements_description
        LiveGameId.RACER_LIVE -> Res.string.live_game_racer_description
        LiveGameId.CATEGORIES_LIVE -> Res.string.live_game_categories_description
        LiveGameId.PARTY_LIVE -> Res.string.live_game_party_description
        null -> Res.string.live_update_required
    }
