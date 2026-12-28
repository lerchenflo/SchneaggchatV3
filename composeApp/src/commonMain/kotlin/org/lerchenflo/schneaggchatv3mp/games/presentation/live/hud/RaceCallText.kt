package org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_runner_go

/** A short word for what just happened. [number] tells two equal ones apart. [isMinor]: happens so often that it is only said quietly. */
@Immutable
internal data class RaceCall(val number: Int, val text: StringResource, val points: Int? = null, val isMinor: Boolean = false)

/**
 * Says the [call] for a moment, see [PopsUp].
 * Keywords: race, call, word, text, pop up
 */
@Composable
internal fun RaceCallText(call: RaceCall, modifier: Modifier = Modifier) = PopsUp(number = call.number, modifier = modifier) {
    ArcadeText(
        text = listOfNotNull(stringResource(call.text), call.points?.let { "+$it" }).joinToString(" "),
        style = if (call.isMinor) MaterialTheme.typography.titleLarge else MaterialTheme.typography.displaySmall,
    )
}

@Preview
@Composable
private fun RaceCallTextPreview() {
    SchneaggchatTheme { RaceCallText(call = RaceCall(number = 1, text = Res.string.live_runner_go)) }
}
