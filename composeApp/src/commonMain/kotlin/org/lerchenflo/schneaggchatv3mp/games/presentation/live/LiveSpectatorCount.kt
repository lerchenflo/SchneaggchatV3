package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_spectator_count

/** How many watch the running game, 0 where nobody can. */
internal val LocalSpectatorCount = compositionLocalOf { 0 }

/**
 * An eye and how many watch the running game, nothing while nobody does. In [LiveGameTitle] for all games with a title bar.
 * Keywords: spectators, watching, viewers, count, eye
 */
@Composable
internal fun LiveSpectatorCount(modifier: Modifier = Modifier) {
    val count = LocalSpectatorCount.current
    if (count == 0) return
    val description = pluralStringResource(Res.plurals.live_spectator_count, count, count)
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.clearAndSetSemantics { contentDescription = description }.padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Icon(imageVector = Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
        Text(text = count.toString(), style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

/**
 * [LiveSpectatorCount] for the games whose picture fills the whole screen, readable on every picture.
 * Keywords: spectators, watching, viewers, count, hud
 */
@Composable
internal fun HudSpectatorCount(modifier: Modifier = Modifier) {
    if (LocalSpectatorCount.current > 0) HudSurface(modifier = modifier) { LiveSpectatorCount() }
}

@Preview
@Composable
private fun LiveSpectatorCountPreview() {
    SchneaggchatTheme {
        CompositionLocalProvider(LocalSpectatorCount provides 3) {
            Column {
                LiveGameTitle(title = "Jass", onBackClick = {})
                HudSpectatorCount()
            }
        }
    }
}
