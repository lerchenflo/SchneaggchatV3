package org.lerchenflo.schneaggchatv3mp.sharedUi.answerwall

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp

/**
 * The answer wall (plans/answer-wall-plan.md): what the user still has to answer, pinned above the
 * bottom bar on every tab screen. Each feature brings its own section as [content] (event invites
 * now, chat messages later) and draws nothing while it has no entries, so an empty wall takes no
 * space. Never taller than [MAX_HEIGHT_FRACTION] of the window and scrolls inside, so many entries
 * can't cover the screen or push the floating button away.
 */
@Composable
fun AnswerWall(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = windowHeight * MAX_HEIGHT_FRACTION)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 8.dp),
        content = content,
    )
}

private const val MAX_HEIGHT_FRACTION = 0.5f
