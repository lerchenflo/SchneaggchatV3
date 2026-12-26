package org.lerchenflo.schneaggchatv3mp.games.presentation.live.elements

import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsLevelName
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsLevelResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsPlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsProgress
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsSample
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsStage
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsTeamResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsElement
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsLevel
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsPlay
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewLobbyState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewUsers

// Sample data for the previews of Fire & Water only

internal const val PREVIEW_ELEMENTS_NOW = 43_000L

private val previewLevel = ElementsLevel.of(
    rows = """
        ########################################
        #.........................#............#
        #.........................#............#
        #.........................#............#
        #......................................#
        #.....................*................#
        #................................F..W..#
        #......#################################
        #......................................#
        #....==................................#
        #......................................#
        ####......b............a...............#
        ####...................................#
        #######wwwwwwww#####ffffffff######.....#
        #.............#........................#
        #.............#........................#
        #....................b..a..............#
        #......................................#
        #.1.2...........*......................#
        ########################################
    """.trimIndent().lines(),
    machines = """
        button b1 x=10 y=19
        button b2 x=18 y=19
        wall g1 x=14 y=16 width=1 height=3 wayY=-2.7 speed=5 by=b1,b2 color=0
        button b3 x=28 y=19
        button b4 x=31 y=13
        lift l1 x=34 y=18.75 width=5 height=0.25 wayY=-5.75 speed=3 by=b3,b4 color=1
        button b5 x=17 y=13
        lift p1 x=25 y=13 width=3 height=0.25 wayX=-5 speed=3 by=b5 color=2
        button b6 x=5 y=13
        lift p2 x=12 y=13 width=3 height=0.25 wayX=-5 speed=3 by=b6 color=3
        button b7 x=13 y=7 stays=3000
        button b8 x=17 y=7 stays=3000
        wall g2 x=26 y=4 width=1 height=3 wayY=-2.7 speed=6 by=b7,b8 needs=all color=4
    """.trimIndent().lines(),
)

private val previewPlayers = listOf(
    ElementsPlayer("anna", ElementsElement.FIRE, team = 0),
    ElementsPlayer("ben", ElementsElement.WATER, team = 0),
    ElementsPlayer("clara", ElementsElement.FIRE, team = 1),
    ElementsPlayer("david", ElementsElement.WATER, team = 1),
)

internal fun previewElementsMatch(mode: ElementsMode = ElementsMode.TOGETHER): ElementsMatch {
    val isRace = mode == ElementsMode.RACE
    return ElementsMatch(
        mode = mode,
        stage = ElementsStage(
            epoch = 1,
            number = 2,
            count = 5,
            startsAt = 0,
            name = ElementsLevelName(en = "One for the other", de = "Eins fürs andere", it = "Uno per l’altro"),
            level = previewLevel,
            targetSeconds = 60,
            players = if (isRace) previewPlayers else previewPlayers.filter { it.team == 0 },
            team = 0,
            isRespawning = false,
        ),
        samples = mapOf("ben" to listOf(standingAt(16.5, 13.0)), "clara" to listOf(standingAt(28.0, 19.0)), "david" to listOf(standingAt(8.0, 19.0))),
        activeSwitchIds = setOf("b5"),
        takenGems = mapOf(1 to "ben"),
        progress = if (isRace) listOf(ElementsProgress(team = 0, number = 1, stars = 3), ElementsProgress(team = 1, number = 1, stars = 2)) else emptyList(),
    )
}

private fun standingAt(x: Double, y: Double) = ElementsSample(at = PREVIEW_ELEMENTS_NOW, x = x, y = y, speedX = 0.0, speedY = 0.0, isGrounded = true)

internal fun previewElementsState(mode: ElementsMode = ElementsMode.TOGETHER): ElementsState {
    val match = previewElementsMatch(mode)
    return ElementsState(
        ownUserId = "anna",
        lobby = previewLobbyState().lobby,
        match = match,
        play = match.stage?.let { stage -> ElementsPlay(match, stage, ownUserId = "anna", send = {}) },
        users = previewUsers,
    )
}

internal fun previewElementsEndState(): ElementsState {
    val state = previewElementsState()
    val end = ElementsEnd(
        winnerIds = setOf("anna", "ben"),
        levels = listOf(ElementsLevelResult(number = 1, stars = 3, millis = 28_000, deaths = 0), ElementsLevelResult(number = 2, stars = 2, millis = 71_000, deaths = 4)),
        teams = listOf(ElementsTeamResult(team = 0, userIds = listOf("anna", "ben"), levels = 2, stars = 5)),
    )
    return state.copy(match = ElementsMatch(end = end), play = null)
}
