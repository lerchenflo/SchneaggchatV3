package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberSecondsUntil
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_get_ready

// What the rounds of different live games have in common

/** One number over the game, such as the time left. */
@Composable
internal fun LiveStatusValue(icon: ImageVector, description: String, text: String, isWarning: Boolean = false) {
    val color = if (isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = description, tint = color, modifier = Modifier.size(20.dp))
        Text(text = text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
    }
}

/** Covers the screen until [startsAt], so everyone sees the round at the same time. */
@Composable
internal fun LiveRoundCountdown(
    startsAt: Long,
    serverNow: () -> Long,
    modifier: Modifier = Modifier,
    /** Below the seconds. */
    details: @Composable () -> Unit = {},
) {
    val seconds by rememberSecondsUntil(startsAt, serverNow)
    if (seconds <= 0) return
    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier.fillMaxSize().pointerInput(Unit) { }) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            Text(text = stringResource(Res.string.live_get_ready), style = MaterialTheme.typography.titleLarge)
            Text(
                text = seconds.toString(),
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            details()
        }
    }
}

@Preview
@Composable
private fun LiveStatusValuePreview() {
    SchneaggchatTheme { LiveStatusValue(icon = Icons.Default.Timer, description = "", text = "9 s", isWarning = true) }
}

@Preview
@Composable
private fun LiveRoundCountdownPreview() {
    SchneaggchatTheme { LiveRoundCountdown(startsAt = 3_000, serverNow = { 0L }) }
}
