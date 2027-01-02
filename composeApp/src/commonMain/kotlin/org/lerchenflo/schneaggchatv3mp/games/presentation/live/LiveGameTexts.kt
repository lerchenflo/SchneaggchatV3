package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Abc
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.BedroomBaby
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Castle
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Filter4
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Grid3x3
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Skateboarding
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.datasource.network.socket.notificationNameOf
import org.lerchenflo.schneaggchatv3mp.games.domain.fourinarow.FourInARowConfig
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BOT_COUNT_SETTING
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DOUBLING_SETTING
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveNotice
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveVisibility
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CrashImpact
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RoadCurves
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.games.domain.tictactoe.TicTacToeConfig
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText
import schneaggchatv3mp.composeapp.generated.resources.*
import schneaggchatv3mp.composeapp.generated.resources.live_option_dense
import schneaggchatv3mp.composeapp.generated.resources.live_option_easy
import schneaggchatv3mp.composeapp.generated.resources.live_option_everyone
import schneaggchatv3mp.composeapp.generated.resources.live_option_asphalt
import schneaggchatv3mp.composeapp.generated.resources.live_option_dirt
import schneaggchatv3mp.composeapp.generated.resources.live_option_finish
import schneaggchatv3mp.composeapp.generated.resources.live_option_free_ride
import schneaggchatv3mp.composeapp.generated.resources.live_option_mixed
import schneaggchatv3mp.composeapp.generated.resources.live_option_hard
import schneaggchatv3mp.composeapp.generated.resources.live_option_kilometers
import schneaggchatv3mp.composeapp.generated.resources.live_option_kreuzjass
import schneaggchatv3mp.composeapp.generated.resources.live_option_last_driver
import schneaggchatv3mp.composeapp.generated.resources.live_option_light
import schneaggchatv3mp.composeapp.generated.resources.live_option_new_viewers
import schneaggchatv3mp.composeapp.generated.resources.live_option_nobody
import schneaggchatv3mp.composeapp.generated.resources.live_option_race
import schneaggchatv3mp.composeapp.generated.resources.live_option_respawn
import schneaggchatv3mp.composeapp.generated.resources.live_option_restart
import schneaggchatv3mp.composeapp.generated.resources.live_option_no_traffic
import schneaggchatv3mp.composeapp.generated.resources.live_option_rush_hour
import schneaggchatv3mp.composeapp.generated.resources.live_option_steigern
import schneaggchatv3mp.composeapp.generated.resources.live_option_together
import schneaggchatv3mp.composeapp.generated.resources.live_setting_bot_count
import schneaggchatv3mp.composeapp.generated.resources.live_setting_bot_count_description
import schneaggchatv3mp.composeapp.generated.resources.live_setting_bot_level
import schneaggchatv3mp.composeapp.generated.resources.live_setting_clock
import schneaggchatv3mp.composeapp.generated.resources.live_setting_drop_in_description
import schneaggchatv3mp.composeapp.generated.resources.live_setting_guess_seconds
import schneaggchatv3mp.composeapp.generated.resources.live_setting_impostors
import schneaggchatv3mp.composeapp.generated.resources.live_setting_jass_variant
import schneaggchatv3mp.composeapp.generated.resources.live_setting_kilometers
import schneaggchatv3mp.composeapp.generated.resources.live_setting_levels
import schneaggchatv3mp.composeapp.generated.resources.live_setting_levels_description
import schneaggchatv3mp.composeapp.generated.resources.live_setting_live_pins
import schneaggchatv3mp.composeapp.generated.resources.live_setting_live_pins_description
import schneaggchatv3mp.composeapp.generated.resources.live_setting_meeting_seconds
import schneaggchatv3mp.composeapp.generated.resources.live_setting_min_bid
import schneaggchatv3mp.composeapp.generated.resources.live_setting_must_move
import schneaggchatv3mp.composeapp.generated.resources.live_setting_must_move_description
import schneaggchatv3mp.composeapp.generated.resources.live_setting_on_death
import schneaggchatv3mp.composeapp.generated.resources.live_setting_pushing
import schneaggchatv3mp.composeapp.generated.resources.live_setting_pushing_description
import schneaggchatv3mp.composeapp.generated.resources.live_setting_rare_letters
import schneaggchatv3mp.composeapp.generated.resources.live_setting_runners
import schneaggchatv3mp.composeapp.generated.resources.live_setting_start_chips
import schneaggchatv3mp.composeapp.generated.resources.live_setting_stop_early
import schneaggchatv3mp.composeapp.generated.resources.live_setting_stop_early_description
import schneaggchatv3mp.composeapp.generated.resources.live_setting_tasks
import schneaggchatv3mp.composeapp.generated.resources.live_setting_towers
import schneaggchatv3mp.composeapp.generated.resources.live_setting_rails
import schneaggchatv3mp.composeapp.generated.resources.live_setting_rails_description
import schneaggchatv3mp.composeapp.generated.resources.live_setting_surface
import schneaggchatv3mp.composeapp.generated.resources.live_setting_surface_description
import schneaggchatv3mp.composeapp.generated.resources.live_setting_traffic
import schneaggchatv3mp.composeapp.generated.resources.live_setting_traffic_description
import schneaggchatv3mp.composeapp.generated.resources.live_setting_vents
import schneaggchatv3mp.composeapp.generated.resources.live_setting_vents_description
import schneaggchatv3mp.composeapp.generated.resources.live_setting_write_seconds

/** The one setting whose options are map regions; it gets the searchable region list. */
const val REGION_SETTING = "region"

/** How many rounds a match has at most; its options are plain numbers. */
private const val BEST_OF_SETTING = "bestOf"

/** Schneaggguess: who watches sees the pins while the others still guess. */
internal const val LIVE_PINS_SETTING = "livePins"

/** Boom Grid: nobody can stay on their tile. */
internal const val MUST_MOVE_SETTING = "mustMove"

/** Brennerautobahn: how far it is to the finish. */
internal const val KILOMETERS_SETTING = "kilometers"
internal const val LANES_SETTING = "lanes"

/** Of Snail Rush, where nobody comes towards the players. */
internal const val TRACK_LANES_SETTING = "trackLanes"
internal const val PUSHING_SETTING = "pushing"
private const val CRASH_IMPACT_SETTING = "impact"
private const val CURVES_SETTING = "curves"
private const val TRAFFIC_SETTING = "traffic"
private const val DRIFT_SETTING = "drift"
internal const val RAILS_SETTING = "rails"
private const val SURFACE_SETTING = "surface"

/** Settings in seconds, their options are plain numbers. */
private val SECONDS_SETTINGS = setOf("roundSeconds", "roundLength", "moveSeconds", "clueSeconds", "voteSeconds", "writeSeconds", "guessSeconds", "meetingSeconds", "turnSeconds", "seconds", "drawSeconds")

internal val LiveGameId?.icon: ImageVector
    get() = when (this) {
        LiveGameId.SCHNEAGGGUESS_LIVE -> Icons.Default.TravelExplore
        LiveGameId.SCHNEAGG_IO -> Icons.Default.Gesture
        LiveGameId.JASS_LIVE -> Icons.Default.Style
        LiveGameId.WORDLE_LIVE -> Icons.Default.Abc
        LiveGameId.BLOCKFALL_LIVE -> Icons.Default.ViewModule
        LiveGameId.TIC_TAC_TOE_LIVE -> Icons.Default.Grid3x3
        LiveGameId.FOUR_IN_A_ROW_LIVE -> Icons.Default.ViewColumn
        LiveGameId.CHESS_LIVE -> Icons.Default.Castle
        LiveGameId.ODD_ONE_OUT_LIVE -> Icons.Default.Search
        LiveGameId.YATZI_LIVE -> Icons.Default.Star
        LiveGameId.UNDERCOVER_LIVE -> Icons.Default.TheaterComedy
        LiveGameId.BOOM_GRID_LIVE -> Icons.Default.Whatshot
        LiveGameId.TOWER_LIVE -> Icons.Default.Layers
        LiveGameId.WHO_WROTE_IT_LIVE -> Icons.Default.HistoryEdu
        LiveGameId.MAZE_LIVE -> Icons.AutoMirrored.Filled.DirectionsRun
        LiveGameId.SALT_LIVE -> Icons.Default.PersonSearch
        LiveGameId.SWIPE_LIVE -> Icons.Default.Swipe
        LiveGameId.TAROCK_LIVE -> Icons.Default.AutoStories
        LiveGameId.SCHNEAGGO_LIVE -> Icons.Default.Filter4
        LiveGameId.BLACKJACK_LIVE -> Icons.Default.Casino
        LiveGameId.DRAW_GUESS_LIVE -> Icons.Default.Brush
        LiveGameId.SCHNEAGG_RODEO_LIVE -> Icons.Default.BedroomBaby
        LiveGameId.RUNNER_LIVE -> Icons.Default.Skateboarding
        LiveGameId.ELEMENTS_LIVE -> Icons.Default.LocalFireDepartment
        LiveGameId.RACER_LIVE -> Icons.Default.Speed
        LiveGameId.CATEGORIES_LIVE -> Icons.Default.EditNote
        LiveGameId.PARTY_LIVE -> Icons.Default.Celebration
        null -> Icons.Default.SportsEsports
    }

internal val LiveVisibility.label: StringResource
    get() = when (this) {
        LiveVisibility.PUBLIC -> Res.string.live_visibility_public
        LiveVisibility.FRIENDS -> Res.string.live_visibility_friends
        LiveVisibility.PRIVATE -> Res.string.live_visibility_private
    }

/** Name of a setting. One the app has no text for shows its key, so a new server setting is still usable. */
@Composable
internal fun settingTitle(key: String): String = when (key) {
    "mode" -> stringResource(Res.string.live_setting_mode)
    REGION_SETTING -> stringResource(Res.string.live_setting_region)
    "roundSeconds" -> stringResource(Res.string.live_setting_round_seconds)
    "rush" -> stringResource(Res.string.live_setting_rush)
    LIVE_PINS_SETTING -> stringResource(Res.string.live_setting_live_pins)
    MUST_MOVE_SETTING -> stringResource(Res.string.live_setting_must_move)
    "teamCount" -> stringResource(Res.string.live_setting_team_count)
    "teamAssignment" -> stringResource(Res.string.live_setting_team_assignment)
    "zone" -> stringResource(Res.string.live_setting_zone)
    "roundLength" -> stringResource(Res.string.live_setting_round_length)
    "respawn" -> stringResource(Res.string.live_setting_respawn)
    "mapSize" -> stringResource(Res.string.live_setting_map_size)
    "fillWithBots", "bots" -> stringResource(Res.string.live_setting_bots)
    BOT_COUNT_SETTING -> stringResource(Res.string.live_setting_bot_count)
    "botLevel" -> stringResource(Res.string.live_setting_bot_level)
    "rounds" -> stringResource(Res.string.live_setting_rounds)
    "extras" -> stringResource(Res.string.live_setting_extras)
    "joinRunning" -> stringResource(Res.string.live_setting_drop_in)
    "target" -> stringResource(Res.string.jasscounter_target_title)
    "variant" -> stringResource(Res.string.live_setting_jass_variant)
    "seats" -> stringResource(Res.string.live_setting_seats)
    "minBid" -> stringResource(Res.string.live_setting_min_bid)
    "noTrump" -> stringResource(Res.string.live_setting_no_trump)
    "firstRoundTrumpOnly" -> stringResource(Res.string.live_setting_first_round_trump)
    "stacking" -> stringResource(Res.string.live_setting_stacking)
    "throwIn" -> stringResource(Res.string.live_setting_throw_in)
    "schneaggCards" -> stringResource(Res.string.live_setting_schneagg_cards)
    "messyPile" -> stringResource(Res.string.live_setting_messy_pile)
    DOUBLING_SETTING -> stringResource(Res.string.live_setting_doubling)
    "penaltyCards" -> stringResource(Res.string.live_setting_penalty_cards)
    "towers" -> stringResource(Res.string.live_setting_towers)
    "runners" -> stringResource(Res.string.live_setting_runners)
    "impostors" -> stringResource(Res.string.live_setting_impostors)
    "tasks" -> stringResource(Res.string.live_setting_tasks)
    "vents" -> stringResource(Res.string.live_setting_vents)
    "seconds" -> stringResource(Res.string.live_setting_match_seconds)
    "levels" -> stringResource(Res.string.live_setting_levels)
    "onDeath" -> stringResource(Res.string.live_setting_on_death)
    "speed" -> stringResource(Res.string.live_setting_speed)
    KILOMETERS_SETTING -> stringResource(Res.string.live_setting_kilometers)
    TRAFFIC_SETTING -> stringResource(Res.string.live_setting_traffic)
    LANES_SETTING -> stringResource(Res.string.live_setting_lanes)
    TRACK_LANES_SETTING -> stringResource(Res.string.live_setting_track_lanes)
    PUSHING_SETTING -> stringResource(Res.string.live_setting_pushing)
    CRASH_IMPACT_SETTING -> stringResource(Res.string.live_setting_impact)
    CURVES_SETTING -> stringResource(Res.string.live_setting_curves)
    DRIFT_SETTING -> stringResource(Res.string.live_setting_drift)
    RAILS_SETTING -> stringResource(Res.string.live_setting_rails)
    SURFACE_SETTING -> stringResource(Res.string.live_setting_surface)
    "items" -> stringResource(Res.string.live_setting_items)
    "startChips" -> stringResource(Res.string.live_setting_start_chips)
    "meetingSeconds" -> stringResource(Res.string.live_setting_meeting_seconds)
    "writeSeconds" -> stringResource(Res.string.live_setting_write_seconds)
    "guessSeconds" -> stringResource(Res.string.live_setting_guess_seconds)
    "rareLetters" -> stringResource(Res.string.live_setting_rare_letters)
    "stopEarly" -> stringResource(Res.string.live_setting_stop_early)
    "moveSeconds", "turnSeconds" -> stringResource(Res.string.live_setting_move_seconds)
    "clock" -> stringResource(Res.string.live_setting_clock)
    "drawSeconds" -> stringResource(Res.string.live_setting_draw_seconds)
    "hints" -> stringResource(Res.string.live_setting_hints)
    "twists" -> stringResource(Res.string.live_setting_twists)
    "attacks" -> stringResource(Res.string.live_rodeo_send)
    "language" -> stringResource(Res.string.live_setting_language)
    "garbage" -> stringResource(Res.string.live_setting_garbage)
    "minutes" -> stringResource(Res.string.live_setting_minutes)
    BEST_OF_SETTING -> stringResource(Res.string.fourinarow_series_title)
    "level", "difficulty" -> stringResource(Res.string.difficulty)
    "vanishing" -> stringResource(Res.string.tictactoe_twist_vanishing)
    "gravity" -> stringResource(Res.string.tictactoe_twist_gravity)
    "bombs" -> stringResource(Res.string.tictactoe_twist_bombs)
    "chaos" -> stringResource(Res.string.tictactoe_twist_chaos)
    "powerDiscs" -> stringResource(Res.string.fourinarow_power_discs)
    "boardTwist" -> stringResource(Res.string.fourinarow_board_twist)
    "popOut" -> stringResource(Res.string.fourinarow_pop_out)
    "undercovers" -> stringResource(Res.string.live_setting_undercovers)
    "mrWhites" -> stringResource(Res.string.live_setting_mr_whites)
    "mrWhiteTip" -> stringResource(Res.string.undercover_mr_white_tip_title)
    "clueSeconds" -> stringResource(Res.string.live_setting_clue_seconds)
    "voteSeconds" -> stringResource(Res.string.live_setting_vote_seconds)
    else -> key
}

/** One more line for settings whose name doesn't say enough. */
@Composable
internal fun settingDescription(key: String): String? = when (key) {
    "rush" -> stringResource(Res.string.live_setting_rush_description)
    PUSHING_SETTING -> stringResource(Res.string.live_setting_pushing_description)
    LANES_SETTING -> stringResource(Res.string.live_setting_lanes_description)
    CRASH_IMPACT_SETTING -> stringResource(Res.string.live_setting_impact_description)
    CURVES_SETTING -> stringResource(Res.string.live_setting_curves_description)
    TRAFFIC_SETTING -> stringResource(Res.string.live_setting_traffic_description)
    DRIFT_SETTING -> stringResource(Res.string.live_setting_drift_description)
    RAILS_SETTING -> stringResource(Res.string.live_setting_rails_description)
    SURFACE_SETTING -> stringResource(Res.string.live_setting_surface_description)
    LIVE_PINS_SETTING -> stringResource(Res.string.live_setting_live_pins_description)
    MUST_MOVE_SETTING -> stringResource(Res.string.live_setting_must_move_description)
    "fillWithBots", "bots" -> stringResource(Res.string.live_setting_bots_description)
    BOT_COUNT_SETTING -> stringResource(Res.string.live_setting_bot_count_description)
    "joinRunning" -> stringResource(Res.string.live_setting_drop_in_description)
    "noTrump" -> stringResource(Res.string.live_setting_no_trump_description)
    "firstRoundTrumpOnly" -> stringResource(Res.string.live_setting_first_round_trump_description)
    "extras" -> stringResource(Res.string.live_setting_extras_description)
    "stacking" -> stringResource(Res.string.live_setting_stacking_description)
    "throwIn" -> stringResource(Res.string.live_setting_throw_in_description)
    "schneaggCards" -> stringResource(Res.string.live_setting_schneagg_cards_description)
    "messyPile" -> stringResource(Res.string.live_setting_messy_pile_description)
    DOUBLING_SETTING -> stringResource(Res.string.live_setting_doubling_description)
    "penaltyCards" -> stringResource(Res.string.live_setting_penalty_cards_description)
    "vents" -> stringResource(Res.string.live_setting_vents_description)
    "stopEarly" -> stringResource(Res.string.live_setting_stop_early_description)
    "hints" -> stringResource(Res.string.live_setting_hints_description)
    "levels" -> stringResource(Res.string.live_setting_levels_description)
    "twists" -> stringResource(Res.string.live_setting_twists_description)
    "attacks" -> stringResource(Res.string.live_rodeo_ravens_text)
    "items" -> stringResource(Res.string.live_setting_items_description)
    "garbage" -> stringResource(Res.string.live_setting_garbage_description)
    "vanishing" -> stringResource(Res.string.tictactoe_twist_vanishing_description, TicTacToeConfig(playerCount = 2).marksKept)
    "gravity" -> stringResource(Res.string.tictactoe_twist_gravity_description)
    "bombs" -> stringResource(Res.string.tictactoe_twist_bombs_description)
    "chaos" -> stringResource(Res.string.tictactoe_twist_chaos_description, TicTacToeConfig(playerCount = 2).turnsPerShift)
    "powerDiscs" -> stringResource(Res.string.fourinarow_power_discs_description)
    "boardTwist" -> stringResource(Res.string.fourinarow_board_twist_description, FourInARowConfig(playerCount = 2).turnsPerTwist)
    "popOut" -> stringResource(Res.string.fourinarow_pop_out_description)
    else -> null
}

@Composable
internal fun settingOptionLabel(key: String, option: String, regions: List<SchneaggguessRegion>): String = when {
    key == REGION_SETTING -> regions.find { it.id == option }?.localizedName(currentAppLanguage()) ?: option
    key in SECONDS_SETTINGS -> secondsLabel(option)
    key == "minutes" || key == "clock" -> stringResource(Res.string.live_minutes, option)
    key == BEST_OF_SETTING -> bestOfLabel(option)
    key == KILOMETERS_SETTING -> stringResource(Res.string.live_option_kilometers, option)
    key == CRASH_IMPACT_SETTING -> impactLabelResource(option)?.let { stringResource(it) } ?: option
    key == CURVES_SETTING -> curvesLabelResource(option)?.let { stringResource(it) } ?: option
    else -> optionLabelResource(key, option)?.let { stringResource(it) } ?: option
}

/** From two minutes on in minutes, if it is a whole number of them. */
@Composable
private fun secondsLabel(option: String): String {
    val seconds = option.toIntOrNull() ?: return option
    return if (seconds >= 120 && seconds % 60 == 0) {
        stringResource(Res.string.live_minutes, (seconds / 60).toString())
    } else {
        stringResource(Res.string.live_seconds, option)
    }
}

@Composable
private fun bestOfLabel(option: String): String = when (val rounds = option.toIntOrNull()) {
    null -> option
    1 -> stringResource(Res.string.live_option_one_round)
    else -> stringResource(Res.string.fourinarow_best_of, rounds)
}

private fun impactLabelResource(option: String): StringResource? = when (option) {
    CrashImpact.NONE.name -> Res.string.live_option_impact_none
    CrashImpact.SOFT.name -> Res.string.live_option_impact_soft
    CrashImpact.NORMAL.name -> Res.string.live_option_normal
    CrashImpact.HARD.name -> Res.string.live_option_impact_hard
    else -> null
}

private fun curvesLabelResource(option: String): StringResource? = when (option) {
    RoadCurves.NONE.name -> Res.string.live_option_impact_none
    RoadCurves.NORMAL.name -> Res.string.live_option_normal
    RoadCurves.STRONG.name -> Res.string.live_option_curves_strong
    RoadCurves.EXTREME.name -> Res.string.live_option_curves_extreme
    else -> null
}

private fun optionLabelResource(key: String, option: String): StringResource? = when (option) {
    "FREE" -> if (key == "mode") Res.string.live_option_free_ride else Res.string.live_option_respawn_free
    "ASPHALT" -> Res.string.live_option_asphalt
    "MIXED" -> Res.string.live_option_mixed
    "DIRT" -> Res.string.live_option_dirt
    "POINTS" -> Res.string.live_option_points
    "DUEL" -> Res.string.live_option_duel
    "LAST_RIDER" -> Res.string.live_option_last_rider
    "LAST_RUNNER" -> Res.string.live_option_last_runner
    "FINISH" -> Res.string.live_option_finish
    "LAST_DRIVER" -> Res.string.live_option_last_driver
    "LIGHT" -> Res.string.live_option_light
    "DENSE" -> Res.string.live_option_dense
    "RUSH_HOUR" -> Res.string.live_option_rush_hour
    "NONE" -> if (key == TRAFFIC_SETTING) Res.string.live_option_no_traffic else null
    "TEAMS" -> Res.string.live_option_teams
    "TOGETHER" -> Res.string.live_option_together
    "RACE" -> Res.string.live_option_race
    "RESTART" -> Res.string.live_option_restart
    "RESPAWN" -> Res.string.live_option_respawn
    "SOLO" -> Res.string.live_option_solo
    "AUTO" -> Res.string.live_option_auto
    "RANDOM" -> Res.string.live_option_random
    "PICK" -> Res.string.live_option_pick
    "SHRINK_AND_STOP" -> Res.string.live_option_zone_shrink
    "CLOSE_COMPLETELY" -> Res.string.live_option_zone_close
    "BOT" -> Res.string.live_option_respawn_bot
    "NOBODY" -> Res.string.live_option_nobody
    "NEW_VIEWERS" -> Res.string.live_option_new_viewers
    "EVERYONE" -> Res.string.live_option_everyone
    "KREUZJASS" -> Res.string.live_option_kreuzjass
    "STEIGERN" -> Res.string.live_option_steigern
    "SMALL" -> Res.string.live_option_small
    "LARGE" -> Res.string.live_option_large
    "LOW" -> Res.string.difficulty_low
    "EASY" -> Res.string.live_option_easy
    "NORMAL" -> Res.string.live_option_normal
    "HARD" -> Res.string.live_option_hard
    "MEDIUM" -> Res.string.difficulty_medium
    "HIGH" -> Res.string.difficulty_high
    "DE" -> Res.string.games_wordle_language_german
    "EN" -> Res.string.games_wordle_language_english
    "IT" -> Res.string.italian_language
    "OFF" -> if (key == "respawn") Res.string.live_option_respawn_off else Res.string.live_option_off
    else -> null
}

/** Null for refusals nobody has to read, such as a second tap on a button. */
internal suspend fun LiveNotice.toUiText(): UiText? {
    when (this) {
        is LiveNotice.VotedOut -> return UiText.StringResourceText(Res.string.live_vote_kicked, arrayOf(notificationNameOf(userId)))
        is LiveNotice.KickVoteExpired -> return UiText.StringResourceText(Res.string.live_vote_expired, arrayOf(notificationNameOf(userId)))
        else -> Unit
    }
    val resource = when (this) {
        LiveNotice.Kicked -> Res.string.live_notice_kicked
        LiveNotice.LobbyClosed -> Res.string.live_notice_lobby_closed
        LiveNotice.MissedMatch -> Res.string.live_notice_missed_match
        LiveNotice.ServerRestarts -> Res.string.live_notice_server_restarts
        LiveNotice.NoAnswer -> Res.string.live_notice_no_answer
        is LiveNotice.Refused -> refusalText(code)
        is LiveNotice.VotedOut, is LiveNotice.KickVoteExpired -> null
    }
    return resource?.let { UiText.StringResourceText(it) }
}

private fun refusalText(code: String): StringResource? = when (code) {
    "LOBBY_NOT_FOUND", "INVITE_EXPIRED" -> Res.string.live_notice_lobby_closed
    "NOT_ALLOWED", "NOT_FRIENDS" -> Res.string.live_error_not_allowed
    "KICKED" -> Res.string.live_notice_kicked
    "LOBBY_FULL", "NO_FREE_SEAT", "SERVER_FULL" -> Res.string.live_error_full
    "ALREADY_INVITED" -> Res.string.live_error_already_invited
    "TOO_MANY_INVITES" -> Res.string.live_error_too_many_invites
    "TOO_FEW_PLAYERS" -> Res.string.live_error_too_few_players
    "TOO_MANY_PLAYERS" -> Res.string.live_error_too_many_players
    "NOT_ALL_READY" -> Res.string.live_error_not_all_ready
    "NO_REGION" -> Res.string.schneaggguess_no_regions
    "PHOTOS_UNAVAILABLE" -> Res.string.live_error_photos
    "MATCH_ABORTED" -> Res.string.live_error_match_aborted
    "BAD_GUESS" -> Res.string.live_error_bad_guess
    "BAD_CLUE" -> Res.string.live_error_bad_clue
    "BAD_BET" -> Res.string.live_error_bad_bet
    "BAD_DRAWING" -> Res.string.live_draw_full
    "BUSY" -> Res.string.live_rodeo_busy
    "BAD_SETTINGS", "UNKNOWN_GAME" -> Res.string.live_error_settings
    else -> null
}
