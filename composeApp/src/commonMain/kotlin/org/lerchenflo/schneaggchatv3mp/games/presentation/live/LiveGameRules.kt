package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.CarCrash
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Abc
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Grid3x3
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.Stairs
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.TripOrigin
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoExtra
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassCall
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerItem
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.jass.JassCallSign
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.HighBeamIcon
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.icon
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.title
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio.icon
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggo.icon
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_rules_elements
import schneaggchatv3mp.composeapp.generated.resources.live_rules_elements_respawn
import schneaggchatv3mp.composeapp.generated.resources.live_rules_elements_pools
import schneaggchatv3mp.composeapp.generated.resources.live_rules_elements_pools_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_elements_machines
import schneaggchatv3mp.composeapp.generated.resources.live_rules_elements_machines_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_elements_stars
import schneaggchatv3mp.composeapp.generated.resources.live_rules_elements_stars_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_elements_race
import schneaggchatv3mp.composeapp.generated.resources.live_rules_elements_race_text
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_stoeck
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_weis
import schneaggchatv3mp.composeapp.generated.resources.live_boom_bomb
import schneaggchatv3mp.composeapp.generated.resources.live_boom_move
import schneaggchatv3mp.composeapp.generated.resources.live_io_boost
import schneaggchatv3mp.composeapp.generated.resources.live_io_extra_life
import schneaggchatv3mp.composeapp.generated.resources.live_io_lantern
import schneaggchatv3mp.composeapp.generated.resources.live_jass_call_bock
import schneaggchatv3mp.composeapp.generated.resources.live_jass_call_geiss
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_bank
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_double
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_split
import schneaggchatv3mp.composeapp.generated.resources.live_game_blackjack_title
import schneaggchatv3mp.composeapp.generated.resources.live_rules_blackjack
import schneaggchatv3mp.composeapp.generated.resources.live_rules_blackjack_bank_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_blackjack_blackjack_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_blackjack_double_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_blackjack_insurance
import schneaggchatv3mp.composeapp.generated.resources.live_rules_blackjack_insurance_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_blackjack_split_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_blackjack_values
import schneaggchatv3mp.composeapp.generated.resources.live_rules_blackjack_values_text
import schneaggchatv3mp.composeapp.generated.resources.live_racer_boost
import schneaggchatv3mp.composeapp.generated.resources.live_racer_light_horn
import schneaggchatv3mp.composeapp.generated.resources.live_rules_boom
import schneaggchatv3mp.composeapp.generated.resources.live_rules_boom_bomb_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_boom_crash
import schneaggchatv3mp.composeapp.generated.resources.live_rules_boom_crash_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_boom_edge
import schneaggchatv3mp.composeapp.generated.resources.live_rules_boom_edge_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_boom_ghost_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_boom_step_text
import schneaggchatv3mp.composeapp.generated.resources.live_draw_like
import schneaggchatv3mp.composeapp.generated.resources.live_rules_draw
import schneaggchatv3mp.composeapp.generated.resources.live_rules_draw_like_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_draw_points
import schneaggchatv3mp.composeapp.generated.resources.live_rules_draw_points_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_draw_twists_text
import schneaggchatv3mp.composeapp.generated.resources.live_rodeo_ravens_text
import schneaggchatv3mp.composeapp.generated.resources.live_rodeo_send
import schneaggchatv3mp.composeapp.generated.resources.live_rules_party
import schneaggchatv3mp.composeapp.generated.resources.live_rules_party_late
import schneaggchatv3mp.composeapp.generated.resources.live_rules_party_late_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_party_wins
import schneaggchatv3mp.composeapp.generated.resources.live_rules_party_wins_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_racer
import schneaggchatv3mp.composeapp.generated.resources.live_rules_racer_boost_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_racer_light_horn_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_racer_health
import schneaggchatv3mp.composeapp.generated.resources.live_rules_racer_health_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_racer_ram
import schneaggchatv3mp.composeapp.generated.resources.live_rules_racer_ram_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_rodeo
import schneaggchatv3mp.composeapp.generated.resources.live_rules_rodeo_hits
import schneaggchatv3mp.composeapp.generated.resources.live_rules_rodeo_hits_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_rodeo_win
import schneaggchatv3mp.composeapp.generated.resources.live_rules_rodeo_win_last
import schneaggchatv3mp.composeapp.generated.resources.live_rules_rodeo_win_points
import schneaggchatv3mp.composeapp.generated.resources.live_rules_ghost
import schneaggchatv3mp.composeapp.generated.resources.live_rules_io
import schneaggchatv3mp.composeapp.generated.resources.live_rules_io_areas
import schneaggchatv3mp.composeapp.generated.resources.live_rules_io_areas_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_io_boost_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_io_extra_life_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_io_lantern_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_io_terrain
import schneaggchatv3mp.composeapp.generated.resources.live_rules_io_terrain_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_io_zone_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_jass
import schneaggchatv3mp.composeapp.generated.resources.live_rules_jass_bock_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_jass_double
import schneaggchatv3mp.composeapp.generated.resources.live_rules_jass_double_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_jass_geiss_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_jass_slalom
import schneaggchatv3mp.composeapp.generated.resources.live_rules_jass_slalom_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_jass_stoeck_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_jass_trump
import schneaggchatv3mp.composeapp.generated.resources.live_rules_jass_trump_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_jass_weis_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_runner
import schneaggchatv3mp.composeapp.generated.resources.live_rules_runner_double_points_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_runner_high_jump_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_runner_propeller_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_runner_magnet_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_runner_platform
import schneaggchatv3mp.composeapp.generated.resources.live_rules_runner_platform_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_runner_push_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_runner_shield_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_runner_slime_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_runner_strong_push_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_salt
import schneaggchatv3mp.composeapp.generated.resources.live_rules_salt_bell
import schneaggchatv3mp.composeapp.generated.resources.live_rules_salt_bell_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_salt_ghost_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_salt_puddle
import schneaggchatv3mp.composeapp.generated.resources.live_rules_salt_puddle_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_salt_sabotage
import schneaggchatv3mp.composeapp.generated.resources.live_rules_salt_sabotage_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_salt_slime
import schneaggchatv3mp.composeapp.generated.resources.live_rules_salt_slime_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_salt_vents
import schneaggchatv3mp.composeapp.generated.resources.live_rules_salt_vents_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_schneaggo
import schneaggchatv3mp.composeapp.generated.resources.live_rules_schneaggo_all_draw_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_schneaggo_call_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_schneaggo_hunt_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_schneaggo_jump_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_schneaggo_pass_on_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_schneaggo_points
import schneaggchatv3mp.composeapp.generated.resources.live_rules_schneaggo_points_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_schneaggo_stacking_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_schneaggo_throw_in_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_steigern_five
import schneaggchatv3mp.composeapp.generated.resources.live_rules_steigern_three
import schneaggchatv3mp.composeapp.generated.resources.live_rules_tarock
import schneaggchatv3mp.composeapp.generated.resources.live_rules_tarock_bonus
import schneaggchatv3mp.composeapp.generated.resources.live_rules_tarock_bonus_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_tarock_games
import schneaggchatv3mp.composeapp.generated.resources.live_rules_tarock_games_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_tarock_points
import schneaggchatv3mp.composeapp.generated.resources.live_rules_tarock_points_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_tarock_talon
import schneaggchatv3mp.composeapp.generated.resources.live_rules_tarock_talon_text
import schneaggchatv3mp.composeapp.generated.resources.live_runner_lives
import schneaggchatv3mp.composeapp.generated.resources.live_runner_push
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_all_draw
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_call
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_hunt
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_jump
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_pass_on
import schneaggchatv3mp.composeapp.generated.resources.live_rules_categories
import schneaggchatv3mp.composeapp.generated.resources.live_rules_categories_list
import schneaggchatv3mp.composeapp.generated.resources.live_rules_categories_list_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_categories_vote
import schneaggchatv3mp.composeapp.generated.resources.live_rules_categories_vote_text
import schneaggchatv3mp.composeapp.generated.resources.live_rules_categories_points
import schneaggchatv3mp.composeapp.generated.resources.live_rules_categories_points_text
import schneaggchatv3mp.composeapp.generated.resources.live_setting_hints
import schneaggchatv3mp.composeapp.generated.resources.live_setting_hints_description
import schneaggchatv3mp.composeapp.generated.resources.live_setting_levels
import schneaggchatv3mp.composeapp.generated.resources.live_setting_levels_description
import schneaggchatv3mp.composeapp.generated.resources.live_setting_twists
import schneaggchatv3mp.composeapp.generated.resources.live_setting_stacking
import schneaggchatv3mp.composeapp.generated.resources.live_setting_throw_in
import schneaggchatv3mp.composeapp.generated.resources.live_setting_zone

private val SIGN_SIZE = 28.dp

private const val STEIGERN = "STEIGERN"
private const val FIVE_SEATS = "5"

/** How a game works, for who doesn't know it: [intro] as a text, then what there is to know about, each with the sign it has in the game. */
internal class LiveGameRules(val intro: StringResource, val points: List<LiveRulePoint>)

internal class LiveRulePoint(val title: StringResource, val text: StringResource, val sign: @Composable () -> Unit)

private fun point(icon: ImageVector, title: StringResource, text: StringResource) = LiveRulePoint(title, text) {
    Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(SIGN_SIZE))
}

private fun point(call: JassCall, title: StringResource, text: StringResource) = LiveRulePoint(title, text) { JassCallSign(call = call, size = SIGN_SIZE) }

/** Null for a card without an icon. */
private fun point(kind: SchneaggoKind, title: StringResource, text: StringResource) = kind.icon?.let { point(it, title, text) }

/** With the settings of this lobby. Null for a game that needs no explanation. */
internal val LiveLobby.rules: LiveGameRules?
    get() = when (chosenGameId) {
        LiveGameId.SCHNEAGG_IO -> schneaggIoRules
        LiveGameId.JASS_LIVE -> jassRules(settings)
        LiveGameId.TAROCK_LIVE -> tarockRules
        LiveGameId.SCHNEAGGO_LIVE -> schneaggoRules(settings)
        LiveGameId.BLACKJACK_LIVE -> blackjackRules
        LiveGameId.SALT_LIVE -> saltRules
        LiveGameId.DRAW_GUESS_LIVE -> drawGuessRules(settings)
        LiveGameId.SCHNEAGG_RODEO_LIVE -> rodeoRules(settings)
        LiveGameId.BOOM_GRID_LIVE -> boomGridRules
        LiveGameId.RUNNER_LIVE -> runnerRules(settings)
        LiveGameId.ELEMENTS_LIVE -> elementsRules(settings)
        LiveGameId.RACER_LIVE -> racerRules
        LiveGameId.CATEGORIES_LIVE -> categoriesRules
        LiveGameId.PARTY_LIVE -> partyRules
        else -> null
    }

private fun elementsRules(settings: Map<String, String>) = LiveGameRules(
    intro = if (settings["onDeath"] == "RESPAWN") Res.string.live_rules_elements_respawn else Res.string.live_rules_elements,
    points = listOfNotNull(
        point(Icons.Default.WaterDrop, Res.string.live_rules_elements_pools, Res.string.live_rules_elements_pools_text),
        point(Icons.Default.TouchApp, Res.string.live_rules_elements_machines, Res.string.live_rules_elements_machines_text),
        point(Icons.Default.Star, Res.string.live_rules_elements_stars, Res.string.live_rules_elements_stars_text),
        point(Icons.Default.Stairs, Res.string.live_setting_levels, Res.string.live_setting_levels_description),
        point(Icons.Default.Groups, Res.string.live_rules_elements_race, Res.string.live_rules_elements_race_text).takeIf { settings["mode"] == "RACE" },
    ),
)

private val partyRules = LiveGameRules(
    intro = Res.string.live_rules_party,
    points = listOf(
        point(Icons.Default.EmojiEvents, Res.string.live_rules_party_wins, Res.string.live_rules_party_wins_text),
        point(Icons.Default.PersonAdd, Res.string.live_rules_party_late, Res.string.live_rules_party_late_text),
    ),
)

private val schneaggIoRules = LiveGameRules(
    intro = Res.string.live_rules_io,
    points = listOf(
        LiveRulePoint(Res.string.live_rules_io_areas, Res.string.live_rules_io_areas_text) {
            Text(text = "+2", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        },
        point(IoExtra.EXTRA_LIFE.icon, Res.string.live_io_extra_life, Res.string.live_rules_io_extra_life_text),
        point(IoExtra.BOOST.icon, Res.string.live_io_boost, Res.string.live_rules_io_boost_text),
        point(IoExtra.LANTERN.icon, Res.string.live_io_lantern, Res.string.live_rules_io_lantern_text),
        point(Icons.Default.TripOrigin, Res.string.live_setting_zone, Res.string.live_rules_io_zone_text),
        point(Icons.Default.Terrain, Res.string.live_rules_io_terrain, Res.string.live_rules_io_terrain_text),
    ),
)

private fun jassRules(settings: Map<String, String>): LiveGameRules {
    val isSteigern = settings["variant"] == STEIGERN
    val isForFive = settings["seats"] == FIVE_SEATS
    val withTrump = listOf(
        point(Icons.Default.Style, Res.string.live_rules_jass_trump, Res.string.live_rules_jass_trump_text),
        point(Icons.Default.FormatListNumbered, Res.string.jasscounter_weis, Res.string.live_rules_jass_weis_text),
        point(Icons.Default.Favorite, Res.string.jasscounter_stoeck, Res.string.live_rules_jass_stoeck_text),
    )
    val bock = point(JassCall.BOCK, Res.string.live_jass_call_bock, Res.string.live_rules_jass_bock_text)
    val double = point(Icons.Default.Star, Res.string.live_rules_jass_double, Res.string.live_rules_jass_double_text)
    return when {
        isSteigern && isForFive -> LiveGameRules(Res.string.live_rules_steigern_five, withTrump + bock + double)
        isSteigern -> LiveGameRules(Res.string.live_rules_steigern_three, withTrump + double)
        settings["noTrump"] == "true" -> LiveGameRules(
            intro = Res.string.live_rules_jass,
            points = withTrump + bock +
                point(JassCall.GEISS, Res.string.live_jass_call_geiss, Res.string.live_rules_jass_geiss_text) +
                point(JassCall.SLALOM_BOCK, Res.string.live_rules_jass_slalom, Res.string.live_rules_jass_slalom_text),
        )
        else -> LiveGameRules(Res.string.live_rules_jass, withTrump)
    }
}

private val tarockRules = LiveGameRules(
    intro = Res.string.live_rules_tarock,
    points = listOf(
        point(Icons.Default.Star, Res.string.live_rules_tarock_points, Res.string.live_rules_tarock_points_text),
        point(Icons.Default.Layers, Res.string.live_rules_tarock_talon, Res.string.live_rules_tarock_talon_text),
        point(Icons.Default.Style, Res.string.live_rules_tarock_games, Res.string.live_rules_tarock_games_text),
        point(Icons.Default.Campaign, Res.string.live_rules_tarock_bonus, Res.string.live_rules_tarock_bonus_text),
    ),
)

private val blackjackRules = LiveGameRules(
    intro = Res.string.live_rules_blackjack,
    points = listOf(
        point(Icons.Default.Style, Res.string.live_rules_blackjack_values, Res.string.live_rules_blackjack_values_text),
        point(Icons.Default.Star, Res.string.live_game_blackjack_title, Res.string.live_rules_blackjack_blackjack_text),
        point(Icons.Default.Layers, Res.string.live_blackjack_double, Res.string.live_rules_blackjack_double_text),
        point(Icons.Default.SwapHoriz, Res.string.live_blackjack_split, Res.string.live_rules_blackjack_split_text),
        point(Icons.Default.PanTool, Res.string.live_rules_blackjack_insurance, Res.string.live_rules_blackjack_insurance_text),
        point(Icons.Default.Casino, Res.string.live_blackjack_bank, Res.string.live_rules_blackjack_bank_text),
    ),
)

/** Only what the settings of the lobby allow. */
private fun schneaggoRules(settings: Map<String, String>): LiveGameRules {
    val withoutPenalty = settings["penaltyCards"] == "0"
    return LiveGameRules(
        intro = Res.string.live_rules_schneaggo,
        points = listOfNotNull(
            point(Icons.Default.Campaign, Res.string.live_schneaggo_call, Res.string.live_rules_schneaggo_call_text).takeUnless { withoutPenalty },
            point(Icons.Default.Layers, Res.string.live_setting_stacking, Res.string.live_rules_schneaggo_stacking_text).takeIf { settings["stacking"] == "true" },
            point(Icons.Default.Bolt, Res.string.live_setting_throw_in, Res.string.live_rules_schneaggo_throw_in_text).takeIf { settings["throwIn"] == "true" },
            point(Icons.Default.Star, Res.string.live_rules_schneaggo_points, Res.string.live_rules_schneaggo_points_text),
        ) + if (settings["schneaggCards"] == "true") schneaggCardRules else emptyList(),
    )
}

private val schneaggCardRules = listOfNotNull(
    point(SchneaggoKind.ALL_DRAW, Res.string.live_schneaggo_all_draw, Res.string.live_rules_schneaggo_all_draw_text),
    point(SchneaggoKind.PASS_ON, Res.string.live_schneaggo_pass_on, Res.string.live_rules_schneaggo_pass_on_text),
    point(SchneaggoKind.JUMP, Res.string.live_schneaggo_jump, Res.string.live_rules_schneaggo_jump_text),
    point(SchneaggoKind.HUNT, Res.string.live_schneaggo_hunt, Res.string.live_rules_schneaggo_hunt_text),
)

private val categoriesRules = LiveGameRules(
    intro = Res.string.live_rules_categories,
    points = listOf(
        point(Icons.Default.Abc, Res.string.live_rules_categories_list, Res.string.live_rules_categories_list_text),
        point(Icons.Default.Groups, Res.string.live_rules_categories_vote, Res.string.live_rules_categories_vote_text),
        point(Icons.Default.Star, Res.string.live_rules_categories_points, Res.string.live_rules_categories_points_text),
    ),
)

private fun drawGuessRules(settings: Map<String, String>) = LiveGameRules(
    intro = Res.string.live_rules_draw,
    points = listOfNotNull(
        point(Icons.Default.Star, Res.string.live_rules_draw_points, Res.string.live_rules_draw_points_text),
        point(Icons.Default.Abc, Res.string.live_setting_hints, Res.string.live_setting_hints_description).takeIf { settings["hints"] == "true" },
        point(Icons.Default.Casino, Res.string.live_setting_twists, Res.string.live_rules_draw_twists_text).takeIf { settings["twists"] == "true" },
        point(Icons.Default.Favorite, Res.string.live_draw_like, Res.string.live_rules_draw_like_text),
    ),
)

private fun rodeoRules(settings: Map<String, String>) = LiveGameRules(
    intro = Res.string.live_rules_rodeo,
    points = listOfNotNull(
        point(Icons.Default.Favorite, Res.string.live_rules_rodeo_hits, Res.string.live_rules_rodeo_hits_text),
        point(Icons.Default.Whatshot, Res.string.live_rodeo_send, Res.string.live_rodeo_ravens_text).takeIf { settings["attacks"] == "true" },
        point(Icons.Default.Star, Res.string.live_rules_rodeo_win, if (settings["mode"] == "POINTS") Res.string.live_rules_rodeo_win_points else Res.string.live_rules_rodeo_win_last),
    ),
)

private val saltRules = LiveGameRules(
    intro = Res.string.live_rules_salt,
    points = listOf(
        point(Icons.Default.WaterDrop, Res.string.live_rules_salt_puddle, Res.string.live_rules_salt_puddle_text),
        point(Icons.Default.Notifications, Res.string.live_rules_salt_bell, Res.string.live_rules_salt_bell_text),
        point(Icons.Default.Gesture, Res.string.live_rules_salt_slime, Res.string.live_rules_salt_slime_text),
        point(Icons.Default.FlashlightOff, Res.string.live_rules_salt_sabotage, Res.string.live_rules_salt_sabotage_text),
        point(Icons.Default.Air, Res.string.live_rules_salt_vents, Res.string.live_rules_salt_vents_text),
        point(Icons.Default.PersonOff, Res.string.live_rules_ghost, Res.string.live_rules_salt_ghost_text),
    ),
)

private val boomGridRules = LiveGameRules(
    intro = Res.string.live_rules_boom,
    points = listOf(
        point(Icons.Default.OpenWith, Res.string.live_boom_move, Res.string.live_rules_boom_step_text),
        point(Icons.Default.Whatshot, Res.string.live_boom_bomb, Res.string.live_rules_boom_bomb_text),
        point(Icons.Default.SwapHoriz, Res.string.live_rules_boom_crash, Res.string.live_rules_boom_crash_text),
        point(Icons.Default.Grid3x3, Res.string.live_rules_boom_edge, Res.string.live_rules_boom_edge_text),
        point(Icons.Default.PersonOff, Res.string.live_rules_ghost, Res.string.live_rules_boom_ghost_text),
    ),
)

/**
 * What is said about Snail Rush, only with what is switched on in the [settings] of the lobby.
 * Keywords: rules, snail, runner, push, items, lobby
 */
private fun runnerRules(settings: Map<String, String>): LiveGameRules {
    val hasPushing = settings[PUSHING_SETTING] != "false"
    val hasItems = settings["items"] == "true"
    val hasPoints = settings["mode"] == RunnerMode.POINTS.name
    return LiveGameRules(
        intro = Res.string.live_rules_runner,
        points = listOfNotNull(
            point(Icons.Default.PanTool, Res.string.live_runner_push, Res.string.live_rules_runner_push_text).takeIf { hasPushing },
            point(Icons.Default.LocalShipping, Res.string.live_rules_runner_platform, Res.string.live_rules_runner_platform_text),
            *(if (hasItems) runnerItemRules else emptyList()).toTypedArray(),
            strongPushRule.takeIf { hasItems && hasPushing },
            doublePointsRule.takeIf { hasItems && hasPoints },
        ),
    )
}

private val doublePointsRule = point(RunnerItem.DOUBLE_POINTS.icon, RunnerItem.DOUBLE_POINTS.title, Res.string.live_rules_runner_double_points_text)

private val strongPushRule = point(RunnerItem.STRONG_PUSH.icon, RunnerItem.STRONG_PUSH.title, Res.string.live_rules_runner_strong_push_text)

private val runnerItemRules = listOf(
    point(RunnerItem.MAGNET.icon, RunnerItem.MAGNET.title, Res.string.live_rules_runner_magnet_text),
    point(RunnerItem.SHIELD.icon, RunnerItem.SHIELD.title, Res.string.live_rules_runner_shield_text),
    point(RunnerItem.HIGH_JUMP.icon, RunnerItem.HIGH_JUMP.title, Res.string.live_rules_runner_high_jump_text),
    point(RunnerItem.SLIME.icon, RunnerItem.SLIME.title, Res.string.live_rules_runner_slime_text),
    point(RunnerItem.PROPELLER.icon, RunnerItem.PROPELLER.title, Res.string.live_rules_runner_propeller_text),
)

private val racerRules = LiveGameRules(
    intro = Res.string.live_rules_racer,
    points = listOf(
        point(Icons.Default.CarCrash, Res.string.live_rules_racer_ram, Res.string.live_rules_racer_ram_text),
        point(HighBeamIcon, Res.string.live_racer_light_horn, Res.string.live_rules_racer_light_horn_text),
        point(Icons.Default.Bolt, Res.string.live_racer_boost, Res.string.live_rules_racer_boost_text),
        point(Icons.Default.Favorite, Res.string.live_rules_racer_health, Res.string.live_rules_racer_health_text),
    ),
)

/** [target]: the points to reach, only some intros name them. */
@Composable
internal fun LiveGameRulesText(rules: LiveGameRules, target: String, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = modifier) {
        Text(text = stringResource(rules.intro, target), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
        rules.points.forEach { point ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.widthIn(min = SIGN_SIZE)) { point.sign() }
                Column {
                    Text(text = stringResource(point.title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                    Text(text = stringResource(point.text), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
                }
            }
        }
    }
}

@Preview
@Composable
private fun SchneaggIoRulesPreview() {
    SchneaggchatTheme { Surface(color = MaterialTheme.colorScheme.background) { LiveGameRulesText(rules = schneaggIoRules, target = "") } }
}

@Preview
@Composable
private fun JassRulesPreview() {
    SchneaggchatTheme { Surface(color = MaterialTheme.colorScheme.background) { LiveGameRulesText(rules = jassRules(mapOf("noTrump" to "true")), target = "1000") } }
}
