package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.PictureQuality
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudSurface
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_racer_quality_proposal
import schneaggchatv3mp.composeapp.generated.resources.live_racer_quality_switched
import schneaggchatv3mp.composeapp.generated.resources.no
import schneaggchatv3mp.composeapp.generated.resources.yes

/** Nobody has a hand free for it for long. */
private const val PROPOSED_FOR_MILLIS = 20_000L
private const val TOLD_FOR_MILLIS = 5_000L

/**
 * Asks whether a simpler picture should be switched on, or tells that it was. Goes away by itself.
 * Keywords: slow, fps, message, proposal, simple picture, yes, no
 */
@Composable
internal fun SlowPictureMessage(help: SlowPictureHelp, onAction: (RacerLiveAction) -> Unit, modifier: Modifier = Modifier) {
    val currentOnAction by rememberUpdatedState(onAction)
    LaunchedEffect(help) {
        delay(if (help.isSwitched) TOLD_FOR_MILLIS else PROPOSED_FOR_MILLIS)
        currentOnAction(RacerLiveAction.OnSlowPictureDismiss(isDeclined = false))
    }
    HudSurface(modifier = modifier.widthIn(max = 280.dp)) {
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            val text = if (help.isSwitched) Res.string.live_racer_quality_switched else Res.string.live_racer_quality_proposal
            Text(text = stringResource(text, stringResource(help.quality.label)), style = MaterialTheme.typography.titleSmall)
            if (!help.isSwitched) Row {
                TextButton(onClick = { onAction(RacerLiveAction.OnSlowPictureDismiss(isDeclined = true)) }) { Text(stringResource(Res.string.no)) }
                TextButton(onClick = { onAction(RacerLiveAction.OnPictureQualityChoose(help.quality)) }) { Text(stringResource(Res.string.yes)) }
            }
        }
    }
}

@Preview
@Composable
private fun SlowPictureProposalPreview() {
    SchneaggchatTheme { SlowPictureMessage(SlowPictureHelp(PictureQuality.SIMPLE, isSwitched = false), onAction = {}) }
}

@Preview
@Composable
private fun SlowPictureSwitchedPreview() {
    SchneaggchatTheme { SlowPictureMessage(SlowPictureHelp(PictureQuality.SIMPLE, isSwitched = true), onAction = {}) }
}
