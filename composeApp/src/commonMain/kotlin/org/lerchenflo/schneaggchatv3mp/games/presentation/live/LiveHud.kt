package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.round
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_io_watch_next
import schneaggchatv3mp.composeapp.generated.resources.live_io_watching

// What lies on the picture of the games that fill the whole screen

internal const val HUD_ALPHA = 0.85f

/** Readable on every picture. */
@Composable
internal fun HudSurface(modifier: Modifier = Modifier, shape: Shape = MaterialTheme.shapes.medium, content: @Composable () -> Unit) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = HUD_ALPHA),
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
        content = content,
    )
}

@Composable
internal fun HudText(text: String, style: TextStyle, modifier: Modifier = Modifier) {
    HudSurface(modifier = modifier) {
        Text(text = text, style = style, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
    }
}

/** For who has nobody of their own to look at. [isWide]: the button beside the text, that hides less of a low picture. */
@Composable
internal fun HudWatchingBar(watchedName: String, onNextClick: () -> Unit, modifier: Modifier = Modifier, isWide: Boolean = false) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
        maxItemsInEachRow = if (isWide) 2 else 1,
        modifier = modifier,
    ) {
        HudText(text = stringResource(Res.string.live_io_watching, watchedName), style = MaterialTheme.typography.titleMedium)
        NormalButton(text = stringResource(Res.string.live_io_watch_next), onClick = onNextClick, primary = false)
    }
}

/** The app keeps every screen between the bars of the system, this reaches out behind them. */
internal fun Modifier.behindSystemBars(bars: WindowInsets): Modifier = layout { measurable, constraints ->
    val left = bars.getLeft(this, layoutDirection)
    val top = bars.getTop(this)
    val placeable = measurable.measure(
        constraints.offset(horizontal = left + bars.getRight(this, layoutDirection), vertical = top + bars.getBottom(this))
    )
    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(-left, -top) }
}

/** Over the whole window, also over whatever the app shows above and below the game. */
@Composable
internal fun Modifier.overWholeWindow(): Modifier {
    val window = LocalWindowInfo.current.containerSize
    return layout { measurable, constraints ->
        val placeable = measurable.measure(Constraints.fixed(window.width, window.height))
        layout(constraints.maxWidth, constraints.maxHeight) {
            val offset = coordinates?.positionInWindow()?.round() ?: IntOffset.Zero
            placeable.place(-offset)
        }
    }
}

@Preview
@Composable
private fun HudWatchingBarPreview() {
    SchneaggchatTheme { HudWatchingBar(watchedName = "Anna", onNextClick = {}) }
}

@Preview
@Composable
private fun HudWatchingBarWidePreview() {
    SchneaggchatTheme { HudWatchingBar(watchedName = "Anna", onNextClick = {}, isWide = true) }
}
