package org.lerchenflo.schneaggchatv3mp.games.presentation.live.salt

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SALT_YARD
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltFarm
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltHiding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.placeOf
import org.lerchenflo.schneaggchatv3mp.games.domain.live.vents
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ventsConnectedTo
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberSecondsUntil
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_salt_act_vent
import schneaggchatv3mp.composeapp.generated.resources.live_salt_act_vent_wait
import schneaggchatv3mp.composeapp.generated.resources.live_salt_vent_choose
import kotlin.math.PI
import kotlin.math.sin

private const val LID_MILLIS = 700

// As a share of a tile
private const val VENT_SIZE = 0.8f
private const val LID_WAY = 0.6f

private const val LID_SLITS = 3
private const val VENTS_PER_ROW = 2

/** Into the vent the own impostor stands on. */
@Composable
internal fun VentButton(ventAt: Long, serverNow: () -> Long, onClick: () -> Unit) {
    val seconds by rememberSecondsUntil(ventAt, serverNow)
    NormalButton(
        text = if (seconds > 0) stringResource(Res.string.live_salt_act_vent_wait, seconds) else stringResource(Res.string.live_salt_act_vent),
        onClick = onClick,
        disabled = seconds > 0,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** The rooms the hidden impostor can come out in. */
@Composable
internal fun VentChoice(hiding: SaltHiding, farm: SaltFarm, serverNow: () -> Long, onChoose: (tile: Int) -> Unit) {
    val seconds by rememberSecondsUntil(hiding.until, serverNow)
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
            Text(text = stringResource(Res.string.live_salt_vent_choose, seconds), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
            farm.map.ventsConnectedTo(hiding.tile).sorted().chunked(VENTS_PER_ROW).forEach { vents ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    vents.forEach { vent ->
                        NormalButton(
                            text = stringResource(saltAreaTitle(farm.areas[vent] ?: SALT_YARD)),
                            onClick = { onChoose(vent) },
                            primary = vent != hiding.tile,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/** Vent to when its lid began to move, by the server's clock. [lidMoves]: how often each one has moved so far. */
@Composable
internal fun rememberMovingLids(lidMoves: Map<Int, Int>, serverNow: () -> Long): Map<Int, Long> {
    val movingSince = remember { mutableStateMapOf<Int, Long>() }
    var shownMoves by remember { mutableStateOf(lidMoves) }
    LaunchedEffect(lidMoves) {
        lidMoves.filter { (vent, moves) -> moves != (shownMoves[vent] ?: 0) }.keys.forEach { movingSince[it] = serverNow() }
        shownMoves = lidMoves
    }
    return movingSince
}

/** The lid slides aside and back. */
internal fun DrawScope.drawVents(farm: SaltFarm, movingSince: Map<Int, Long>, now: Long, tile: Float, colors: ColorScheme) {
    val size = Size(tile * VENT_SIZE, tile * VENT_SIZE)
    val corners = CornerRadius(tile * 0.12f)
    farm.map.vents().forEach { vent ->
        val place = farm.map.placeOf(vent)
        val edge = (1f - VENT_SIZE) / 2
        val corner = Offset(place.x + edge, place.y + edge) * tile
        val moved = movingSince[vent]?.let { ((now - it) / LID_MILLIS.toFloat()).coerceIn(0f, 1f) } ?: 0f
        val lid = corner + Offset(sin(moved * PI.toFloat()) * LID_WAY * tile, 0f)
        drawRoundRect(colors.scrim, corner, size, corners)
        drawRoundRect(colors.outline, lid, size, corners)
        repeat(LID_SLITS) { slit ->
            val height = size.height * (slit + 1) / (LID_SLITS + 1)
            drawLine(colors.scrim, lid + Offset(size.width * 0.2f, height), lid + Offset(size.width * 0.8f, height), tile * 0.07f)
        }
    }
}
