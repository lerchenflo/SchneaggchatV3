package org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.sp
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveBoardLayout
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMoveTimer
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveWatchingNote
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text

/** Wider tables only put the players further apart. */
private val TABLE_MAX_WIDTH = 720.dp

/** The outer cards of the hand lean over their edge. */
private val HAND_PADDING = 8.dp

/** On a phone held sideways the hand gets more room than the table. */
private const val TABLE_SHARE = 0.4f

/** A desktop window or a big tablet from this size on has room for time and score beside the table. */
private val WIDE_MIN_SIZE = DpSize(1000.dp, 600.dp)

/** In a window of this size everything has its normal size, in a bigger one it grows along. */
private val WIDE_NORMAL_SIZE = DpSize(1240.dp, 720.dp)
private const val WIDE_MAX_SCALE = 1.5f

/** A whole Tarock hand fits side by side. */
private val WIDE_TABLE_MAX_WIDTH = 960.dp

/** About as wide as a phone, which the scores are made for. */
private val WIDE_HEADER_WIDTH = 320.dp

/** True with time and score beside the table: they have little width there, but all the height. */
internal val LocalIsCardTableWide = compositionLocalOf { false }

/** Time and score, the table, and below it the own hand or the note for who watches. On a desktop time and score stand beside the table. */
@Composable
internal fun CardGameLayout(
    turnEndsAt: Long?,
    lobby: LiveLobby?,
    serverNow: () -> Long,
    isPlaying: Boolean,
    score: @Composable () -> Unit,
    hand: @Composable (Modifier) -> Unit,
    table: @Composable (Modifier) -> Unit,
) {
    val header: @Composable ColumnScope.() -> Unit = {
        LiveMoveTimer(
            turnEndsAt = turnEndsAt,
            lobby = lobby,
            serverNow = serverNow,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
        )
        score()
    }
    val controls: @Composable ColumnScope.() -> Unit = { if (isPlaying) hand(Modifier.padding(horizontal = HAND_PADDING)) else LiveWatchingNote() }
    CompositionLocalProvider(LocalCardDrop provides remember { CardDrop() }) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            if (isWide) {
                BiggerInBigWindow(scale = wideScale) { WideCardLayout(header = header, controls = controls, table = table) }
            } else {
                LiveBoardLayout(
                    header = header,
                    controls = controls,
                    columnMaxWidth = TABLE_MAX_WIDTH,
                    contentPadding = PaddingValues(),
                    spacing = 0.dp,
                    boardShare = TABLE_SHARE,
                    isScrollable = false,
                ) {
                    table(Modifier.fillMaxSize().padding(horizontal = 8.dp))
                }
            }
        }
    }
}

/**
 * Whether there is room for time and score beside the table, see [WIDE_MIN_SIZE].
 * Keywords: wide, desktop, tablet, window, layout
 */
private val BoxWithConstraintsScope.isWide: Boolean get() = maxWidth >= WIDE_MIN_SIZE.width && maxHeight >= WIDE_MIN_SIZE.height

/**
 * How much bigger than normal everything is drawn: 1 up to [WIDE_NORMAL_SIZE], at most [WIDE_MAX_SCALE].
 * Keywords: scale, wide, desktop, window, size
 */
private val BoxWithConstraintsScope.wideScale: Float
    get() = minOf(maxWidth / WIDE_NORMAL_SIZE.width, maxHeight / WIDE_NORMAL_SIZE.height).coerceIn(1f, WIDE_MAX_SCALE)

/**
 * Cards, players and texts all grow by the same [scale], so they keep fitting together.
 * Keywords: scale, density, bigger, window, desktop
 */
@Composable
private fun BiggerInBigWindow(scale: Float, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density * scale, density.fontScale), content = content)
}

/**
 * The table and the hand get the whole height, time and score stand on the right.
 * Keywords: wide, desktop, layout, table, hand, score
 */
@Composable
private fun WideCardLayout(
    header: @Composable ColumnScope.() -> Unit,
    controls: @Composable ColumnScope.() -> Unit,
    table: @Composable (Modifier) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f, fill = false).widthIn(max = WIDE_TABLE_MAX_WIDTH).fillMaxHeight()) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) { table(Modifier.fillMaxSize()) }
            controls()
        }
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.width(WIDE_HEADER_WIDTH)) {
            CompositionLocalProvider(LocalIsCardTableWide provides true) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 8.dp), content = header)
            }
        }
    }
}

/** A choice or a result on top of the table. The [buttons] stay in sight when the rest is higher than the table of a small phone. */
@Composable
internal fun CardPanel(modifier: Modifier = Modifier, buttons: (@Composable RowScope.() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, shadowElevation = 6.dp, modifier = modifier) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(12.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                content = content,
            )
            if (buttons != null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), content = buttons)
        }
    }
}

/** A line of the result of a round: what for, and the points of everyone. */
@Composable
internal fun CardResultLine(title: String, values: List<String>, isStrong: Boolean = false) {
    val weight = FontWeight.Bold.takeIf { isStrong }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = title, fontWeight = weight, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1.2f))
        values.forEach {
            Text(
                text = it,
                fontWeight = weight,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                // Here also stand names
                autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = MaterialTheme.typography.bodyLarge.fontSize),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Preview(widthDp = 1600, heightDp = 900)
@Composable
private fun CardGameLayoutWidePreview() {
    SchneaggchatTheme {
        CardGameLayout(
            turnEndsAt = 20_000,
            lobby = null,
            serverNow = { 0L },
            isPlaying = false,
            score = { Text(text = "Score", color = MaterialTheme.colorScheme.onSurface) },
            hand = {},
        ) { Surface(color = cardTableColor, shape = MaterialTheme.shapes.extraLarge, modifier = it) {} }
    }
}
