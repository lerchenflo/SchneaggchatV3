package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoSlot

private const val FULL_CIRCLE = 360f

/** How much darker the wall of a slab is than its top. */
private const val WALL_SHADE = 0.35f
private const val TEAM_SATURATION = 0.7f
private const val TEAM_LIGHTNESS_ON_DARK = 0.6f
private const val TEAM_LIGHTNESS_ON_LIGHT = 0.42f

/** Team mates differ this much in lightness. */
private const val SHADE_STEP = 0.09f
private const val MAX_SHADES = 3

/** The board in the colors of the app's theme: the ground from its surfaces, the teams from its primary color. */
class IoColors(
    val background: Color,
    val zone: Color,
    val label: Color,
    val labelBackground: Color,
    /** Unlike any team, so an extra never looks like somebody's land. */
    val extra: Color,
    val onExtra: Color,
    /** The free ground goes softly from one to the other. */
    val groundTop: Color,
    val groundBottom: Color,
    val water: Color,
    val mountain: Color,
    val symbol: Color,
    private val snails: Map<Int, Color>,
    private val teams: Map<Int, Color>,
) {
    val groundWall = groundBottom.asWall()
    val mountainWall = mountain.asWall()
    private val landWalls = snails.mapValues { it.value.asWall() }

    /** Of a snail, its trail and its land. */
    fun snail(slot: Int): Color = snails[slot] ?: symbol

    fun landWall(slot: Int): Color = landWalls[slot] ?: symbol

    fun team(team: Int): Color = teams[team] ?: symbol
}

/** The own team has the theme's primary hue, the others are spread evenly over the rest of the color circle. */
@Composable
fun rememberIoColors(slots: List<IoSlot>, ownTeam: Int?): IoColors {
    val scheme = MaterialTheme.colorScheme
    // Who steers a snail can change, its color can't
    val teams = slots.map { Triple(it.slot, it.team, it.shade) }
    return remember(scheme, teams, ownTeam) {
        val teamCount = (teams.maxOfOrNull { it.second } ?: 0) + 1
        val isDark = scheme.surface.luminance() < 0.5f
        val ownHue = scheme.primary.hue()
        fun hueOf(team: Int) = ownHue + FULL_CIRCLE * (team - (ownTeam ?: 0)).mod(teamCount) / teamCount
        val snails = teams.associate { (slot, team, shade) -> slot to teamColor(hueOf(team), shade, isDark) }
        IoColors(
            background = scheme.surfaceContainerLowest,
            zone = scheme.error,
            label = scheme.onSurface,
            labelBackground = scheme.surface,
            extra = scheme.inverseSurface,
            onExtra = scheme.inverseOnSurface,
            groundTop = lerp(scheme.surface, scheme.secondaryContainer, 0.25f),
            groundBottom = lerp(scheme.surface, scheme.tertiaryContainer, 0.45f),
            water = lerp(scheme.surface, scheme.secondary, 0.45f),
            mountain = lerp(scheme.surface, scheme.onSurface, 0.35f),
            symbol = scheme.onSurfaceVariant,
            snails = snails,
            teams = teams.associate { (_, team, _) -> team to teamColor(hueOf(team), shade = 0, isDark = isDark) },
        )
    }
}

private fun Color.asWall(): Color = lerp(this, Color.Black, WALL_SHADE)

private fun teamColor(hue: Float, shade: Int, isDark: Boolean): Color {
    val lightness = if (isDark) TEAM_LIGHTNESS_ON_DARK else TEAM_LIGHTNESS_ON_LIGHT
    return Color.hsl(
        hue = hue.mod(FULL_CIRCLE),
        saturation = TEAM_SATURATION,
        lightness = lightness + (shade % MAX_SHADES) * SHADE_STEP,
    )
}

/** Position on the color circle in degrees. */
private fun Color.hue(): Float {
    val max = maxOf(red, green, blue)
    val range = max - minOf(red, green, blue)
    if (range == 0f) return 0f
    val sector = when (max) {
        red -> (green - blue) / range
        green -> (blue - red) / range + 2
        else -> (red - green) / range + 4
    }
    return (sector * 60).mod(FULL_CIRCLE)
}
