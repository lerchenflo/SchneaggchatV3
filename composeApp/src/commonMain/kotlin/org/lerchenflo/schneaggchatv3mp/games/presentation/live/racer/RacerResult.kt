package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarLook
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.KMH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudText
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.HandTurn
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_racer_ahead_of_second
import schneaggchatv3mp.composeapp.generated.resources.live_racer_behind_winner
import schneaggchatv3mp.composeapp.generated.resources.live_racer_close_passes
import schneaggchatv3mp.composeapp.generated.resources.live_racer_crashes
import schneaggchatv3mp.composeapp.generated.resources.live_racer_own_race
import schneaggchatv3mp.composeapp.generated.resources.live_racer_rams
import schneaggchatv3mp.composeapp.generated.resources.live_racer_speed_kmh
import schneaggchatv3mp.composeapp.generated.resources.live_racer_top_speed
import kotlin.math.abs
import kotlin.math.roundToInt

private val CAR_PICTURE_HEIGHT = 240.dp

/** What the own phone and the server know about the own race, for [OwnRaceCard]. [aheadMillis]: of the second, below 0 behind the winner, null without two times. */
internal data class OwnRaceResult(val topSpeedKmh: Int, val crashes: Int, val rams: Int, val closePasses: Int, val aheadMillis: Long?)

/**
 * The numbers of the own race, null for who only watched.
 * Keywords: result, statistics, top speed, crashes, own, race
 */
internal fun RacerLiveState.ownRaceResult(standings: List<RacerStanding>): OwnRaceResult? {
    val standing = standings.find { it.userId == ownUserId } ?: return null
    val drive = race?.own ?: return null
    return OwnRaceResult((drive.topSpeed / KMH).roundToInt(), drive.crashes, standing.rams, standing.closePasses, standing.millisAheadOf(standings))
}

/**
 * How far the winner is ahead of the second, or how far somebody else is behind the winner (below 0). Null if one of both has no time.
 * Keywords: time, gap, difference, winner, second, ahead, behind
 */
private fun RacerStanding.millisAheadOf(standings: List<RacerStanding>): Long? {
    val own = millis ?: return null
    val other = standings.filter { it.userId != userId }.mapNotNull { it.millis }.minOrNull() ?: return null
    return other - own
}

/**
 * The own car after the race on a stand, with its [place]. It can be turned by hand.
 * Keywords: podium, stand, car, 3d, result, place
 */
@Composable
internal fun OwnCarOnStand(car: CarLook, place: Int, onFailed: () -> Unit) {
    val hand = remember { HandTurn() }
    Box(modifier = Modifier.fillMaxWidth().height(CAR_PICTURE_HEIGHT).clip(MaterialTheme.shapes.large)) {
        GarageScene(car = car, hand = hand, onShown = {}, onFailed = onFailed, modifier = Modifier.fillMaxSize().turnByHand(hand), isOnStand = true)
        HudText(text = "$place.", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.align(Alignment.TopStart).padding(12.dp))
    }
}

/** What somebody did in the race that is over. */
@Composable
internal fun OwnRaceCard(result: OwnRaceResult, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(16.dp)) {
            Text(text = stringResource(Res.string.live_racer_own_race), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            result.aheadMillis?.let {
                ResultRow(stringResource(if (it >= 0) Res.string.live_racer_ahead_of_second else Res.string.live_racer_behind_winner), secondsText(it))
            }
            ResultRow(stringResource(Res.string.live_racer_top_speed), stringResource(Res.string.live_racer_speed_kmh, result.topSpeedKmh))
            ResultRow(stringResource(Res.string.live_racer_close_passes), result.closePasses.toString())
            ResultRow(stringResource(Res.string.live_racer_rams), result.rams.toString())
            ResultRow(stringResource(Res.string.live_racer_crashes), result.crashes.toString())
        }
    }
}

/** With one digit behind the point: many races are decided by less than a second. */
private fun secondsText(millis: Long): String = (abs(millis) / 100).let { "${it / 10}.${it % 10} s" }

@Composable
private fun ResultRow(label: String, value: String) = Row(modifier = Modifier.fillMaxWidth()) {
    Text(text = label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    Text(text = value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
}

@Preview
@Composable
private fun OwnRaceCardPreview() {
    SchneaggchatTheme { OwnRaceCard(OwnRaceResult(topSpeedKmh = 238, crashes = 2, rams = 4, closePasses = 5, aheadMillis = -2_700)) }
}
