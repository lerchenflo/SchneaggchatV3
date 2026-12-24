package org.lerchenflo.schneaggchatv3mp.games.presentation.live.drawguess

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.Drawing
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.DrawingElement
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.DrawingKind
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.WHITE_INK
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawGuessMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawGuessPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawTwist
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveRole
import org.lerchenflo.schneaggchatv3mp.games.presentation.drawing.DrawingTool

const val DRAW_GUESS_MAX_LENGTH = 60

@Stable
data class DrawGuessState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    /** Null until the match starts. */
    val match: DrawGuessMatch? = null,
    val users: Map<String, UserIdentity> = emptyMap(),
    val typed: String = "",
    val chosenTool: DrawingTool = DrawingTool(),
    val isAskingToClear: Boolean = false,
) {
    val isPlayer: Boolean get() = lobby?.member(ownUserId)?.role == LiveRole.PLAYER

    val isDrawer: Boolean get() = match?.drawerId == ownUserId

    /** Also who has joined since the last turn, and who has left with points. */
    val playerIds: List<String>
        get() = (match?.scores.orEmpty().map { it.userId } + lobby?.players.orEmpty().map { it.userId }).distinct()

    val hasGuessed: Boolean get() = ownUserId in match?.guessedIds.orEmpty()

    val canGuess: Boolean get() = isPlayer && !isDrawer && !hasGuessed && match?.phase == DrawGuessPhase.DRAW

    val canDraw: Boolean get() = isDrawer && match?.phase == DrawGuessPhase.DRAW

    /** A drawing out of one line can't be continued. */
    val canBeginElement: Boolean get() = drawing.isEmpty || !(isOneLine && drawing.elements.isNotEmpty() || drawing.isFull)

    val canLike: Boolean
        get() = isPlayer && !isDrawer && ownUserId !in match?.likedIds.orEmpty() && match != null && match.turn > 0 && match.phase != DrawGuessPhase.CHOOSE

    val drawing: Drawing get() = match?.drawing ?: Drawing()

    val isOneLine: Boolean get() = match?.twist == DrawTwist.ONE_LINE

    /** The first element decides, null while every color is free. */
    val onlyColor: Int?
        get() = if (match?.twist == DrawTwist.ONE_COLOR) drawing.elements.find { !it.isWhitePen }?.color else null

    val tool: DrawingTool get() = chosenTool.copy(color = onlyColor ?: chosenTool.color, hasWhiteEraser = match?.twist == DrawTwist.ONE_COLOR)
}

private val DrawingElement.isWhitePen: Boolean get() = kind == DrawingKind.PEN && color == WHITE_INK

sealed interface DrawGuessAction {
    data class OnWordClick(val index: Int) : DrawGuessAction
    data class OnPieceDrawn(val piece: DrawingElement) : DrawGuessAction
    data class OnToolChange(val tool: DrawingTool) : DrawGuessAction
    data object OnPaperClick : DrawGuessAction
    data object OnUndoClick : DrawGuessAction
    data object OnClearClick : DrawGuessAction
    data object OnClearConfirm : DrawGuessAction
    data object OnClearDismiss : DrawGuessAction
    data class OnTextChange(val text: String) : DrawGuessAction
    data object OnGuessClick : DrawGuessAction
    data object OnLikeClick : DrawGuessAction
    data object OnPlayAgainClick : DrawGuessAction
    data object OnBackToLobbyClick : DrawGuessAction
}
