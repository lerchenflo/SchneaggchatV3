package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudSurface
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_racer_boost
import schneaggchatv3mp.composeapp.generated.resources.live_racer_handbrake
import schneaggchatv3mp.composeapp.generated.resources.live_racer_hazard_lights
import schneaggchatv3mp.composeapp.generated.resources.live_racer_keys_arrows
import schneaggchatv3mp.composeapp.generated.resources.live_racer_keys_blink
import schneaggchatv3mp.composeapp.generated.resources.live_racer_keys_drive
import schneaggchatv3mp.composeapp.generated.resources.live_racer_keys_shift
import schneaggchatv3mp.composeapp.generated.resources.live_racer_keys_space
import schneaggchatv3mp.composeapp.generated.resources.live_racer_light_horn
import schneaggchatv3mp.composeapp.generated.resources.live_racer_look_back
import schneaggchatv3mp.composeapp.generated.resources.live_racer_trick

private val KEY_WIDTH = 84.dp

/**
 * All keys of the race with what they do, for a computer. The same ones as in [driveWithKeys]. [hasDrift]: there is a handbrake. [hasTricks]: the own vehicle is a motorcycle.
 * Keywords: keys, keyboard, guide, help, controls, computer
 */
@Composable
internal fun KeyGuide(hasDrift: Boolean, hasTricks: Boolean, modifier: Modifier = Modifier) = HudSurface(modifier = modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
        KeyLine(stringResource(Res.string.live_racer_keys_arrows), stringResource(Res.string.live_racer_keys_drive))
        if (hasDrift) KeyLine(stringResource(Res.string.live_racer_keys_space), stringResource(Res.string.live_racer_handbrake))
        KeyLine(stringResource(Res.string.live_racer_keys_shift), stringResource(Res.string.live_racer_boost))
        if (hasTricks) KeyLine("T", stringResource(Res.string.live_racer_trick))
        KeyLine("L", stringResource(Res.string.live_racer_light_horn))
        KeyLine("Q  E", stringResource(Res.string.live_racer_keys_blink))
        KeyLine("H", stringResource(Res.string.live_racer_hazard_lights))
        KeyLine("B", stringResource(Res.string.live_racer_look_back))
    }
}

@Composable
private fun KeyLine(key: String, meaning: String) = Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer, shape = MaterialTheme.shapes.small) {
        Text(text = key, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = KEY_WIDTH).padding(horizontal = 8.dp, vertical = 4.dp))
    }
    Text(text = meaning, style = MaterialTheme.typography.bodyMedium)
}

@Preview
@Composable
private fun KeyGuidePreview() {
    SchneaggchatTheme { KeyGuide(hasDrift = true, hasTricks = true) }
}
