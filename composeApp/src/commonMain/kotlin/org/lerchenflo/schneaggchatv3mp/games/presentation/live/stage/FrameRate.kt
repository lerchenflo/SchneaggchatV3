package org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudSurface
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_picture_fps
import kotlin.math.roundToInt

/** So seldom that one can read it, and that composing it costs nothing. */
private const val COUNTED_NANOS = 500_000_000L

/** Counts how many pictures a second the [StageView] really draws, for [FrameRateText]. */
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
 * Small at the edge of the picture.
 * Keywords: fps, frame rate, text, display, performance
 */
@Composable
internal fun FrameRateText(frameRate: FrameRate, modifier: Modifier = Modifier) {
    val perSecond = frameRate.perSecond ?: return
    HudSurface(shape = MaterialTheme.shapes.small, modifier = modifier.windowInsetsPadding(WindowInsets.displayCutout).padding(4.dp)) {
        Text(text = stringResource(Res.string.live_picture_fps, perSecond), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
    }
}

@Preview
@Composable
private fun FrameRateTextPreview() {
    val frameRate = remember { FrameRate().apply { (0..30).forEach { onPicture(1 + it * 16_666_667L) } } }
    SchneaggchatTheme { FrameRateText(frameRate) }
}
