package org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.SignalCellularAlt1Bar
import androidx.compose.material.icons.filled.SignalCellularAlt2Bar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.HudColors
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudSurface
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_picture_fps
import schneaggchatv3mp.composeapp.generated.resources.live_ping
import kotlin.math.roundToInt

/** So seldom that one can read it, and that composing it costs nothing. */
private const val COUNTED_NANOS = 500_000_000L

/** Up to here nobody notices it, and up to here the other cars still drive smoothly. */
private const val GOOD_PING_MILLIS = 80
private const val MIDDLE_PING_MILLIS = 160

/** Of the whole small surface, about. */
private val TEXT_HEIGHT = 20.dp

/** The corners of a phone are round. */
private val ROUND_CORNER = 20.dp

/** The way out and the numbers of a game are above it. */
private val BELOW_TOP_BAR = 76.dp

/** Counts how many pictures a second the [StageView] really draws, for [GameMeter]. */
internal class FrameRate {
    /** Null until the first ones are counted. */
    var perSecond by mutableStateOf<Int?>(null)
        private set
    private var since = 0L
    private var pictures = 0

    /**
     * One more picture, at so many [nanos].
     * Keywords: fps, frame rate, count, pictures, second
     */
    fun onPicture(nanos: Long) {
        if (since == 0L) since = nanos
        val passed = nanos - since
        if (passed >= COUNTED_NANOS) {
            perSecond = (pictures * 1e9f / passed).roundToInt()
            since = nanos
            pictures = 0
        }
        pictures++
    }
}

/**
 * The [GameMeter] in the top right corner: beside the camera of the phone if there is room, otherwise where the displays of the game leave it.
 * Keywords: fps, frame rate, corner, place, display, cutout
 */
@Composable
internal fun FrameRateCorner(frameRate: FrameRate, modifier: Modifier = Modifier, pingMillis: Int? = null) = BoxWithConstraints(contentAlignment = Alignment.TopEnd, modifier = modifier) {
    val besideCamera = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    val top = when {
        besideCamera >= TEXT_HEIGHT -> (besideCamera - TEXT_HEIGHT) / 2
        maxWidth > maxHeight -> 4.dp
        else -> BELOW_TOP_BAR
    }
    GameMeter(
        frameRate = frameRate,
        pingMillis = pingMillis,
        modifier = Modifier.windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.End)).padding(top = top, end = ROUND_CORNER),
    )
}

/**
 * How many pictures a second there are and how long the server takes ([pingMillis]). Whatever is not measured yet is left out.
 * Keywords: fps, frame rate, ping, latency, text, display, performance
 */
@Composable
internal fun GameMeter(frameRate: FrameRate, pingMillis: Int?, modifier: Modifier = Modifier) {
    val perSecond = frameRate.perSecond
    if (perSecond == null && pingMillis == null) return
    HudSurface(shape = MaterialTheme.shapes.small, modifier = modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)) {
            perSecond?.let { Text(text = stringResource(Res.string.live_picture_fps, it), style = MaterialTheme.typography.labelSmall) }
            pingMillis?.let { Ping(it) }
        }
    }
}

/**
 * The way to the server and back in [millis], with bars like those of the mobile network: green, yellow or red.
 * Keywords: ping, latency, network, bars, signal, connection, color
 */
@Composable
private fun Ping(millis: Int) {
    val (bars, color) = when {
        millis <= GOOD_PING_MILLIS -> Icons.Default.SignalCellularAlt to HudColors.healthGood
        millis <= MIDDLE_PING_MILLIS -> Icons.Default.SignalCellularAlt2Bar to HudColors.healthMiddle
        else -> Icons.Default.SignalCellularAlt1Bar to HudColors.life
    }
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = bars, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        Text(text = stringResource(Res.string.live_ping, millis), style = MaterialTheme.typography.labelSmall)
    }
}

@Preview
@Composable
private fun GameMeterPreview() {
    val frameRate = remember { FrameRate().apply { (0..30).forEach { onPicture(1 + it * 16_666_667L) } } }
    SchneaggchatTheme {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { listOf(42, 120, 300).forEach { GameMeter(frameRate, pingMillis = it) } }
    }
}
