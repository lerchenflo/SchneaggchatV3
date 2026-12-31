package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.ObstacleKind
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.HouseLook
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.SceneryMarks
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.SceneryStyle
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish

/** Calmer colors than in Snail Rush, as the land of the race has them. A lacquer takes the marks as the number of a [Finish]. */
internal val RacerStyle = SceneryStyle(
    trunk = Color(0xFF4A3A2C), darkWood = Color(0xFF5E4630), lightWood = Color(0xFF8A6B4A), plaster = Color(0xFFE4DDCF), iron = Color(0xFF33383D), stone = Color(0xFF9A958A),
    tire = Color(0xFF1F2123), hay = Color(0xFFB79C52), hayEnd = Color(0xFFCDB678), brass = Color(0xFFB08A3A), pane = Color(0xFF14191F), lamp = Color(0xFFF3EAD2),
    marks = SceneryMarks(
        leaves = Finish.LEAVES.mark, petals = Finish.DULL.mark, brass = Finish.DULL.mark, water = Finish.GLASS.mark, pane = Finish.GLASS.mark, lamp = Finish.HEADLIGHT.mark,
    ),
)

/** As wide and as deep as the box that one runs into. */
private val SIDE = 2 * ObstacleKind.HOUSE.halfWidth.toFloat()

/** Down into the ground, which is not quite flat. */
private const val FOUNDATION = 1.5f

/** The houses on the land. */
internal val FarmHouses = listOf(
    HouseLook(wall = RacerStyle.plaster, roof = Color(0xFF7A4334), shutters = Color(0xFF3F5B46), width = SIDE, depth = SIDE, hasBalcony = true, foundation = FOUNDATION),
    HouseLook(wall = Color(0xFF8A6A4C), roof = Color(0xFF5B4A44), shutters = Color(0xFF6B2F2A), shingles = Color(0xFF735640), width = SIDE, depth = SIDE, hasBalcony = true, foundation = FOUNDATION),
    HouseLook(wall = Color(0xFFD9C9A8), roof = Color(0xFF8A5140), shutters = Color(0xFF5A4632), width = SIDE, depth = SIDE, foundation = FOUNDATION),
    // The barn
    HouseLook(wall = Color(0xFF75583D), roof = Color(0xFF4E5358), shutters = Color(0xFF4F3A28), shingles = Color(0xFF624830), width = SIDE, floors = 1, depth = SIDE, foundation = FOUNDATION),
)
