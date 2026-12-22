package org.lerchenflo.schneaggchatv3mp.games.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId

/** What every arcade game can be told, whatever its own moves are. */
sealed interface CommonGameAction {
    data object Start : CommonGameAction

    /** Ends the run without submitting a score, back to the start screen. */
    data object Stop : CommonGameAction
    data object Restart : CommonGameAction
    data object TogglePause : CommonGameAction

    /** The screen is left: pause the run and keep it for the next visit. */
    data object Leave : CommonGameAction
}

/** Start-screen state of a game plus its [CommonGameAction] entry point; see [rememberGameRun]. */
class GameRun(
    val showStartOverlay: Boolean,
    val onAction: (CommonGameAction) -> Unit,
    /** Ends the run while the screen is being left, without bringing the start screen back. */
    val endForExit: () -> Unit,
)

/**
 * The part of a game screen that is the same everywhere: shows the start screen until a run was
 * started, waits for the saved run before doing so ([restoreChecked]), starts a fresh run after
 * process death when the start screen was already dismissed, and pauses and keeps the run when
 * the screen is left.
 */
@Composable
fun rememberGameRun(
    restoreChecked: Boolean,
    isStarted: Boolean,
    onAction: (CommonGameAction) -> Unit,
): GameRun {
    var explanationDismissed by rememberSaveable { mutableStateOf(false) }
    val currentOnAction by rememberUpdatedState(onAction)

    LaunchedEffect(restoreChecked) {
        if (restoreChecked && explanationDismissed && !isStarted) currentOnAction(CommonGameAction.Start)
    }
    DisposableEffect(Unit) {
        onDispose { currentOnAction(CommonGameAction.Leave) }
    }

    return GameRun(
        showStartOverlay = restoreChecked && !explanationDismissed && !isStarted,
        onAction = { action ->
            when (action) {
                CommonGameAction.Start -> explanationDismissed = true
                CommonGameAction.Stop -> explanationDismissed = false
                else -> Unit
            }
            currentOnAction(action)
        },
        endForExit = { currentOnAction(CommonGameAction.Stop) },
    )
}

/** Start, pause and game over screen of a game; goes on top of the board inside its Box. */
@Composable
fun GameRunOverlays(
    run: GameRun,
    game: GameId,
    title: String,
    explanation: String,
    isPaused: Boolean,
    isGameOver: Boolean,
    finalScore: Long,
    finalTimeMillis: Long,
    playedDifficulty: GameDifficulty?,
    onExit: () -> Unit,
) {
    if (run.showStartOverlay) {
        GameStartOverlay(
            title = title,
            explanation = explanation,
            onStart = { run.onAction(CommonGameAction.Start) },
        )
    }
    if (isGameOver) {
        GameOverOverlay(
            game = game,
            finalScore = finalScore,
            finalTimeMillis = finalTimeMillis,
            playedDifficulty = playedDifficulty,
            onRestart = { run.onAction(CommonGameAction.Restart) },
            onExit = {
                run.endForExit()
                onExit()
            },
        )
    } else if (isPaused) {
        GamePauseOverlay(onResume = { run.onAction(CommonGameAction.TogglePause) })
    }
}
