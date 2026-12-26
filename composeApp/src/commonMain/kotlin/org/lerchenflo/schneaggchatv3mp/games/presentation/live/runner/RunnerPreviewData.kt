package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner

import org.lerchenflo.schneaggchatv3mp.games.domain.live.PushSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerStatus
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerItem
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerRace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewLobbyState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewUsers

// Sample data for the previews of Snail Rush only

private const val PREVIEW_NOW = 30_000L

internal val previewRunnerNumbers = RunnerNumbers(
    metres = 412,
    lives = 2,
    points = 872,
    earned = 460,
    coins = 31,
    pushSide = PushSide.RIGHT,
    pushReadyAt = PREVIEW_NOW + 900,
    held = RunnerItem.SLIME,
    effects = listOf(RunnerEffect(RunnerItem.SHIELD, PREVIEW_NOW + 14_000), RunnerEffect(RunnerItem.MAGNET, PREVIEW_NOW + 3_000)),
)

internal fun previewRunnerState(mode: RunnerMode = RunnerMode.LAST_RUNNER): RunnerLiveState {
    val match = RunnerMatch(
        startsAt = 0,
        endsAt = if (mode == RunnerMode.POINTS) 90_000 else null,
        mode = mode,
        runners = listOf(
            RunnerStatus("anna", lane = 2, lives = 2, points = 460, coins = 31),
            RunnerStatus("ben", lane = 3, lives = 3, points = 390, coins = 34),
            RunnerStatus("clara", lane = 0, lives = 0, points = 120, coins = 12, outAt = 21_000),
        ),
    )
    return RunnerLiveState(
        ownUserId = "anna",
        lobby = previewLobbyState().lobby,
        match = match,
        race = RunnerRace(match, ownUserId = "anna", serverNow = PREVIEW_NOW, send = {}),
        users = previewUsers,
    )
}

internal val previewRunnerEnd = RunnerEnd(
    winnerIds = listOf("ben"),
    standings = listOf(
        RunnerStanding("ben", place = 1, points = 810, coins = 71, pushes = 2, metres = 1_204, lives = 1),
        RunnerStanding("anna", place = 2, points = 640, coins = 54, pushes = 1, metres = 1_131, lives = 0),
        RunnerStanding("clara", place = 3, points = 120, coins = 12, pushes = 0, metres = 260, lives = 0),
    ),
)
