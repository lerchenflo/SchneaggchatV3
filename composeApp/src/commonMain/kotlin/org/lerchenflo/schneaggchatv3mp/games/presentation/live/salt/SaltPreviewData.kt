package org.lerchenflo.schneaggchatv3mp.games.presentation.live.salt

import org.lerchenflo.schneaggchatv3mp.games.domain.live.Maze
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltMeeting
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltPlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltSaid
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltTask
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltTrail
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewLobbyState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewUsers

// Sample data for the previews of Salt! only

private val previewFarm = Maze(
    columns = 27,
    rows = listOf(
        "###########################",
        "#        #       #        #",
        "#  1     #   2   #     3  #",
        "#        #       #        #",
        "#                         #",
        "#        #       #        #",
        "####  ########  #####  ####",
        "#                         #",
        "#                         #",
        "#   ######       ######   #",
        "#   #                 #   #",
        "#   #      SSSSS      #   #",
        "#          S   S          #",
        "#          S B S          #",
        "#          S   S          #",
        "#   #      SSSSS      #   #",
        "#   #                 #   #",
        "#   ######       ######   #",
        "#                         #",
        "#                         #",
        "####  #####  ########  ####",
        "#        #       #        #",
        "#        #   8   #        #",
        "#  4  5                6  #",
        "#        #       #        #",
        "#        #       #  7     #",
        "###########################",
    ),
)

internal fun previewSaltState(isImpostor: Boolean = false) = SaltState(
    ownUserId = "anna",
    lobby = previewLobbyState().lobby,
    match = SaltMatch(
        map = previewFarm,
        players = listOf(SaltPlayer(0, "anna", 111), SaltPlayer(1, "ben", 113), SaltPlayer(2, "clara", 58), SaltPlayer(3, "david", 194), SaltPlayer(4, "emma", 201)),
        isImpostor = isImpostor,
        tasks = listOf(SaltTask(1, isDone = false), SaltTask(2, isDone = true), SaltTask(6, isDone = false), SaltTask(8, isDone = false)),
        done = 5,
        total = 16,
        saltAt = 12_000,
        bellsLeft = 1,
        trails = (0..6).map { SaltTrail(id = 1, tile = 195 + it, to = 196 + it, at = it * 1_000L - 6_000L) } +
            (0..3).map { SaltTrail(id = 1, tile = 202 - 27 * it, to = 175 - 27 * it, at = it * 300L) },
        busyAt = mapOf(2 to 1),
        puddles = mapOf(3 to 166),
        outIds = setOf(3),
    ),
    users = previewUsers,
)

internal val previewSaltMeeting = SaltMeeting(
    byId = 1,
    puddleOfId = 3,
    endsAt = 60_000,
    said = listOf(SaltSaid(1, "In front of the cow!"), SaltSaid(4, "I was in the hot tub the whole time"), SaltSaid(2, "Ben was right next to it…")),
    votedIds = setOf(4),
)

internal val previewSaltEnd = SaltEnd(
    haveSnailsWon = true,
    impostorIds = listOf("ben"),
    winnerIds = listOf("anna", "clara", "david", "emma"),
    standings = listOf(
        SaltStanding("anna", place = 1, tasks = 4, salted = 0, isImpostor = false),
        SaltStanding("clara", place = 1, tasks = 4, salted = 0, isImpostor = false),
        SaltStanding("emma", place = 1, tasks = 3, salted = 0, isImpostor = false),
        SaltStanding("david", place = 1, tasks = 1, salted = 0, isImpostor = false),
        SaltStanding("ben", place = 5, tasks = 0, salted = 1, isImpostor = true),
    ),
)
