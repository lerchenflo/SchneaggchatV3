package org.lerchenflo.schneaggchatv3mp.games.presentation.live.maze

import org.lerchenflo.schneaggchatv3mp.games.domain.live.Maze
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeActor
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeRoundEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeRoundReason
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeScore
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeStep
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewLobbyState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewUsers

// Sample data for the previews of Schneaggman only

private val previewMaze = Maze(
    columns = 19,
    rows = listOf(
        "###################",
        "#........#........#",
        "#o##.###.#.###.##o#",
        "#.................#",
        "#.##.#.#####.#.##.#",
        "#....#...#...#....#",
        "####.### # ###.####",
        "####.#       #.####",
        "####.# ##=## #.####",
        "    .  #   #  .    ",
        "####.# ##### #.####",
        "####.#       #.####",
        "####.# ##### #.####",
        "#........#........#",
        "#.##.###.#.###.##.#",
        "#o.#...........#.o#",
        "##.#.#.#####.#.#.##",
        "#....#...#...#....#",
        "#.######.#.######.#",
        "#.................#",
        "###################",
    ),
)

internal fun previewMazeState() = MazeLiveState(
    ownUserId = "anna",
    lobby = previewLobbyState().lobby,
    match = MazeMatch(
        round = 2,
        rounds = 3,
        startsAt = 0,
        endsAt = 90_000,
        maze = previewMaze,
        dots = previewMaze.tilesWith(Maze.DOT).filter { it > 60 }.toSet(),
        bigDots = previewMaze.tilesWith(Maze.BIG_DOT),
        actors = listOf(
            MazeActor(0, "anna", isRunner = true, startTile = 291),
            MazeActor(1, "ben", isRunner = false, startTile = 180),
            MazeActor(2, "clara", isRunner = false, startTile = 142),
            MazeActor(3, null, isRunner = false, startTile = 66),
        ),
        steps = mapOf(
            0 to listOf(MazeStep(from = 293, to = 294, at = 1_400, millis = 190, isWrap = false)),
            1 to listOf(MazeStep(from = 251, to = 252, at = 1_400, millis = 200, isWrap = false)),
            2 to listOf(MazeStep(from = 80, to = 99, at = 1_400, millis = 200, isWrap = false)),
        ),
        lives = mapOf(0 to 2),
        scores = listOf(MazeScore("anna", 84, 31), MazeScore("ben", 65, 35), MazeScore("clara", 50, 50)),
    ),
    users = previewUsers,
)

internal val previewMazeRoundEnd = MazeRoundEnd(hasRunnersWon = false, reason = MazeRoundReason.CAUGHT, nextAt = 6_000)

internal val previewMazeEnd = MazeEnd(
    winnerIds = listOf("anna"),
    standings = listOf(
        MazeStanding("anna", place = 1, points = 184, dots = 120, catches = 2),
        MazeStanding("ben", place = 2, points = 131, dots = 64, catches = 3),
        MazeStanding("clara", place = 3, points = 98, dots = 41, catches = 1),
    ),
)
