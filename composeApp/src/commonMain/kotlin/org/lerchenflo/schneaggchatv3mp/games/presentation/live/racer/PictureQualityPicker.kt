package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.PictureQuality
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerPicture
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudSurface
import org.lerchenflo.schneaggchatv3mp.sharedUi.pickers.ValueSlider
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.close
import schneaggchatv3mp.composeapp.generated.resources.live_picture_fps
import schneaggchatv3mp.composeapp.generated.resources.live_racer_drivers_view
import schneaggchatv3mp.composeapp.generated.resources.live_racer_quality
import schneaggchatv3mp.composeapp.generated.resources.live_racer_quality_automatic
import schneaggchatv3mp.composeapp.generated.resources.live_racer_quality_automatic_now
import schneaggchatv3mp.composeapp.generated.resources.live_racer_quality_best
import schneaggchatv3mp.composeapp.generated.resources.live_racer_quality_high
import schneaggchatv3mp.composeapp.generated.resources.live_racer_quality_low
import schneaggchatv3mp.composeapp.generated.resources.live_racer_quality_medium
import schneaggchatv3mp.composeapp.generated.resources.live_racer_quality_recommended
import schneaggchatv3mp.composeapp.generated.resources.live_racer_quality_simple
import schneaggchatv3mp.composeapp.generated.resources.live_racer_quality_very_low
import kotlin.math.roundToInt

internal val PictureQuality.label: StringResource
    get() = when (this) {
        PictureQuality.SIMPLE -> Res.string.live_racer_quality_simple
        PictureQuality.VERY_LOW -> Res.string.live_racer_quality_very_low
        PictureQuality.LOW -> Res.string.live_racer_quality_low
        PictureQuality.MEDIUM -> Res.string.live_racer_quality_medium
        PictureQuality.HIGH -> Res.string.live_racer_quality_high
        PictureQuality.BEST -> Res.string.live_racer_quality_best
    }

/**
 * The [PictureQualityPicker] on the running race, with the [picturesPerSecond] that the choice leads to. Null until they are counted.
 * Keywords: picture, quality, card, race, settings, close
 */
@Composable
internal fun PictureQualityCard(picture: RacerPicture, picturesPerSecond: Int?, onAction: (RacerLiveAction) -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    HudSurface(modifier = modifier.widthIn(max = 320.dp)) {
        Row(modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 4.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                PictureQualityPicker(picture, onAction)
                picturesPerSecond?.let { Text(text = stringResource(Res.string.live_picture_fps, it), style = MaterialTheme.typography.bodySmall) }
            }
            IconButton(onClick = onClose) { Icon(imageVector = Icons.Default.Close, contentDescription = stringResource(Res.string.close)) }
        }
    }
}

/**
 * A slider from the fastest to the most beautiful picture, and what this device should take. Moving it switches the automatic choice off.
 * Keywords: slider, picture, quality, automatic, recommended, graphics
 */
@Composable
internal fun PictureQualityPicker(picture: RacerPicture, onAction: (RacerLiveAction) -> Unit, modifier: Modifier = Modifier) {
    val shown = picture.chosen ?: picture.recommended ?: PictureQuality.BEST
    val title = stringResource(Res.string.live_racer_quality)
    val name = stringResource(shown.label)
    val choose = { quality: PictureQuality? -> if (quality != picture.chosen) onAction(RacerLiveAction.OnPictureQualityChoose(quality)) }
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(text = if (picture.chosen == null) stringResource(Res.string.live_racer_quality_automatic_now, name) else name, style = MaterialTheme.typography.bodyMedium)
            }
            FilterChip(
                selected = picture.chosen == null,
                onClick = { choose(if (picture.chosen == null) shown else null) },
                label = { Text(stringResource(Res.string.live_racer_quality_automatic)) },
            )
        }
        ValueSlider(
            value = shown.ordinal.toFloat(),
            onValueChange = { position -> PictureQuality.entries[position.roundToInt()].takeIf { it != shown }?.let(choose) },
            valueRange = 0f..PictureQuality.entries.lastIndex.toFloat(),
            steps = PictureQuality.entries.size - 2,
            modifier = Modifier.semantics {
                contentDescription = title
                stateDescription = name
            },
        )
        FilterChip(
            selected = picture.isFromInside,
            onClick = { onAction(RacerLiveAction.OnDriversViewChange(!picture.isFromInside)) },
            label = { Text(stringResource(Res.string.live_racer_drivers_view)) },
        )
        picture.recommended?.let { Text(text = stringResource(Res.string.live_racer_quality_recommended, stringResource(it.label)), style = MaterialTheme.typography.bodySmall) }
    }
}

@Preview
@Composable
private fun PictureQualityAutomaticPreview() {
    SchneaggchatTheme { PictureQualityCard(RacerPicture(recommended = PictureQuality.HIGH), picturesPerSecond = 58, onAction = {}, onClose = {}) }
}

@Preview
@Composable
private fun PictureQualityChosenPreview() {
    SchneaggchatTheme { PictureQualityCard(RacerPicture(chosen = PictureQuality.BEST, recommended = PictureQuality.LOW), picturesPerSecond = null, onAction = {}, onClose = {}) }
}
