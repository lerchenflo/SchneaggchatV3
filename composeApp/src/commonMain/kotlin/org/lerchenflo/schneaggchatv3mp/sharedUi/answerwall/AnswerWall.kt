package org.lerchenflo.schneaggchatv3mp.sharedUi.answerwall

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.answer_wall_title

/**
 * The answer wall (plans/answer-wall-plan.md): what the user still has to answer, pinned above the
 * bottom bar on the tab screens. Its own panel in the bar's color; the heading is a strip in the primary
 * color, because the panel alone hardly stands out from the screen behind it.
 *
 * Each feature brings its own section as [content] (event invites now, chat messages later) and draws
 * nothing while it has no entries, so an empty wall takes no space. Never taller than
 * [MAX_HEIGHT_FRACTION] of the window and scrolls inside, so many entries can't cover the screen or
 * push the floating button away.
 */
@Composable
fun AnswerWall(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    // The sections know themselves whether they have entries; without any, the heading goes too
    var hasEntries by remember { mutableStateOf(false) }
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = 8.dp,
    ) {
        Column(modifier = Modifier.heightIn(max = windowHeight * MAX_HEIGHT_FRACTION)) {
            if (hasEntries) {
                Text(
                    text = stringResource(Res.string.answer_wall_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp)
                    .onSizeChanged { hasEntries = it.height > 0 },
                content = content,
            )
        }
    }
}

private const val MAX_HEIGHT_FRACTION = 0.5f
