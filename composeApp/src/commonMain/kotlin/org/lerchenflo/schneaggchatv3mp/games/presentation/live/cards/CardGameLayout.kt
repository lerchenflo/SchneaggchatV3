package org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

/** Time and score, the table, and below it the own hand or the note for who watches. */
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
    CompositionLocalProvider(LocalCardDrop provides remember { CardDrop() }) {
        LiveBoardLayout(
            header = {
                LiveMoveTimer(
                    turnEndsAt = turnEndsAt,
                    lobby = lobby,
                    serverNow = serverNow,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                )
                score()
            },
            controls = { if (isPlaying) hand(Modifier.padding(horizontal = HAND_PADDING)) else LiveWatchingNote() },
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
