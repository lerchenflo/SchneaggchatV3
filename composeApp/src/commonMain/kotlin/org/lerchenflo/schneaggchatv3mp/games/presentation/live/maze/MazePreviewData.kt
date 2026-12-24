package org.lerchenflo.schneaggchatv3mp.games.presentation.live.maze

import org.lerchenflo.schneaggchatv3mp.games.domain.live.Maze
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeActor
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeDirection
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazePosition
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeRoundEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeRoundReason
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeScore
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SnailTrack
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
            MazeActor(0, "anna", isRunner = true),
            MazeActor(1, "ben", isRunner = false),
            MazeActor(2, "clara", isRunner = false),
            MazeActor(3, null, isRunner = false),
        ),
        tracks = mapOf(
            0 to SnailTrack(MazePosition(8.4f, 15f, MazeDirection.RIGHT)),
            1 to SnailTrack(MazePosition(5.3f, 11f, MazeDirection.RIGHT)),
            2 to SnailTrack(MazePosition(4f, 3.8f, MazeDirection.DOWN)),
            3 to SnailTrack(MazePosition(9f, 9f)),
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
