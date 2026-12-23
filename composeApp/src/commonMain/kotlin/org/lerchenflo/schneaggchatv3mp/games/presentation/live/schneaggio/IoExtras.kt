package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoExtra
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoHeldExtra
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberShareOfTimeLeft
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_io_boost
import schneaggchatv3mp.composeapp.generated.resources.live_io_extra_life
import schneaggchatv3mp.composeapp.generated.resources.live_io_lantern

/** How long the server lets a snail keep an extra. */
private const val HELD_MILLIS = 35_000L

/** This long before it is gone, a buzz reminds of an extra nobody has used yet. */
private const val REMIND_MILLIS = 5_000L

internal val IoExtra.icon: ImageVector
    get() = when (this) {
        IoExtra.EXTRA_LIFE -> Icons.Default.Favorite
        IoExtra.BOOST -> Icons.Default.Bolt
        IoExtra.LANTERN -> Icons.Default.FlashlightOn
    }

private val IoExtra.label: StringResource
    get() = when (this) {
        IoExtra.EXTRA_LIFE -> Res.string.live_io_extra_life
        IoExtra.BOOST -> Res.string.live_io_boost
        IoExtra.LANTERN -> Res.string.live_io_lantern
    }

/** The extra the own snail carries, in a ring of the time left. An extra life only shows, the others are used with a tap. */
@Composable
internal fun IoExtraButton(held: IoHeldExtra, serverNow: () -> Long, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shareLeft by rememberShareOfTimeLeft(endsAt = held.expiresAt, wholeMillis = HELD_MILLIS, serverNow = serverNow)
    val color = if (held.extra.isUsedByTap) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    ExtraBuzz(held = held, serverNow = serverNow)
    Surface(onClick = onClick, enabled = held.extra.isUsedByTap, shape = CircleShape, color = color, modifier = modifier.size(88.dp)) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { shareLeft },
                color = contentColorFor(color),
                trackColor = Color.Transparent,
                modifier = Modifier.fillMaxSize(),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(imageVector = held.extra.icon, contentDescription = null, modifier = Modifier.size(32.dp))
                Text(
                    text = stringResource(held.extra.label),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Nobody looks at the button while steering: one buzz for a new extra, another one before it is gone. */
@Composable
private fun ExtraBuzz(held: IoHeldExtra, serverNow: () -> Long) {
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(held) {
        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
        if (!held.extra.isUsedByTap) return@LaunchedEffect
        delay(held.expiresAt - REMIND_MILLIS - serverNow())
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
}

@Preview
@Composable
private fun IoExtraButtonPreview() {
    SchneaggchatTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IoExtra.entries.forEach { IoExtraButton(held = IoHeldExtra(0, it, expiresAt = 20_000), serverNow = { 0L }, onClick = {}) }
        }
    }
}
