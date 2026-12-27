package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import org.lerchenflo.schneaggchatv3mp.app.theme.contrastRatio
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoSlot

private const val FULL_CIRCLE = 360f

/** How much darker the wall of a slab is than its top. */
private const val WALL_SHADE = 0.35f

private const val TRAIL_STRENGTH = 0.5f
private const val GLOW_STRENGTH = 0.7f
private const val SHADOW_ALPHA = 0.18f
private const val SNOW_SHADE = 0.35f

/** Always blue, so everybody knows at once that it is water. Darker or paler than any team. */
private const val WATER_HUE = 205f
private const val WATER_SATURATION = 0.6f
private const val WATER_LIGHTNESS_ON_DARK = 0.45f
private const val WATER_LIGHTNESS_ON_LIGHT = 0.68f

/** Stone and sand are paler than any team. */
private const val ROCK_HUE = 225f
private const val ROCK_SATURATION = 0.14f
private const val SAND_HUE = 40f
private const val SAND_SATURATION = 0.38f
private const val FOAM_BRIGHTNESS = 0.6f

/** How much a name is mixed with the color of normal text, so it can be read. */
private const val NAME_INK = 0.4f
private const val TEAM_SATURATION = 0.7f
private const val TEAM_LIGHTNESS_ON_DARK = 0.6f
private const val TEAM_LIGHTNESS_ON_LIGHT = 0.5f

/** The board in the colors of the app's theme: the ground from its surfaces, the teams from its primary color. */
class IoColors(
    val background: Color,
    /** Where nobody can drive any more. */
    val zone: Color,
    val zoneEdge: Color,
    /** What the own snail has just run into. */
    val blocked: Color,
    val label: Color,
    val labelBackground: Color,
    /** Unlike any team, so an extra never looks like somebody's land. */
    val extra: Color,
    val onExtra: Color,
    /** Below what stands up from the ground. */
    val shadow: Color,
    val ground: Color,
    /** Pale, they only change how far one sees. */
    val hill: Color,
    val forest: Color,
    /** The side of a mountain in the light. */
    val rock: Color,
    val rockShade: Color,
    val snow: Color,
    val water: Color,
    /** The bank around the [water]. */
    val sand: Color,
    private val fallback: Color,
    private val snails: Map<Int, Color>,
    private val teams: Map<Int, Color>,
) {
    val groundWall = ground.asWall()
    val rockMiddle = lerp(rock, rockShade, 0.35f)
    val rockFoot = lerp(rock, rockShade, 0.7f)
    val snowShade = lerp(snow, rockShade, SNOW_SHADE)
    val deepWater = lerp(water, water.asWall(), 0.7f)
    val foam = lerp(water, snow, FOAM_BRIGHTNESS)
    val sandWall = sand.asWall()
    val extraWall = extra.asWall()
    val blockedWall = blocked.asWall()
    private val landWalls = snails.mapValues { it.value.asWall() }
    private val teamWalls = teams.mapValues { it.value.asWall() }

    private val trails = snails.mapValues { lerp(ground, it.value, TRAIL_STRENGTH) }

    /** Of a snail and its land. */
    fun snail(slot: Int): Color = snails[slot] ?: fallback

    /** Like the see-through color of its snail on the ground. */
    fun trail(slot: Int): Color = trails[slot] ?: fallback

    private val light = listOf(label, labelBackground).maxBy { it.luminance() }
    private val glows = snails.mapValues { lerp(it.value, light, GLOW_STRENGTH) }

    /** The bright edge of land that is just being filled. */
    fun glow(slot: Int): Color = glows[slot] ?: fallback

    private val nameColors = snails.mapValues { lerp(it.value, label, NAME_INK) }

    /** For text on [snail]. */
    fun onSnail(slot: Int): Color = listOf(label, labelBackground).maxBy { contrastRatio(it, snail(slot)) }

    /** For text on the ground. */
    fun name(slot: Int): Color = nameColors[slot] ?: label

    fun landWall(slot: Int): Color = landWalls[slot] ?: fallback

    /** Of a team, all its snails and all their land. */
    fun team(team: Int): Color = teams[team] ?: fallback

    fun teamWall(team: Int): Color = teamWalls[team] ?: fallback
}

/** Team mates have the same color. The own team has the theme's primary hue, the others are spread evenly over the rest of the color circle. */
@Composable
fun rememberIoColors(slots: List<IoSlot>, ownTeam: Int?): IoColors {
    val scheme = MaterialTheme.colorScheme
    // Who steers a snail can change, its color can't
    val teamBySlot = slots.associate { it.slot to it.team }
    return remember(scheme, teamBySlot, ownTeam) {
        val teamCount = (teamBySlot.values.maxOrNull() ?: 0) + 1
        val isDark = scheme.surface.luminance() < 0.5f
        val ownHue = scheme.primary.hue()
        // The own team only swaps with the first one: whoever takes over a bot changes sides, the others keep their colors
        fun placeOf(team: Int) = when (team) {
            ownTeam -> 0
            0 -> ownTeam ?: 0
            else -> team
        }
        fun hueOf(team: Int) = ownHue + FULL_CIRCLE * placeOf(team) / teamCount
        val teams = teamBySlot.values.distinct().associateWith { teamColor(hueOf(it), isDark) }
        val ground = if (isDark) lerp(scheme.surfaceContainerHigh, scheme.secondary, 0.1f) else lerp(scheme.surface, scheme.secondaryContainer, 0.2f)
        val brightest = listOf(scheme.surface, scheme.onSurface).maxBy { it.luminance() }
        val water = Color.hsl(WATER_HUE, WATER_SATURATION, if (isDark) WATER_LIGHTNESS_ON_DARK else WATER_LIGHTNESS_ON_LIGHT)
        IoColors(
            background = lerp(scheme.surface, scheme.secondary, if (isDark) 0.15f else 0.35f),
            zone = scheme.error,
            zoneEdge = scheme.onError,
            blocked = scheme.error,
            label = scheme.onSurface,
            labelBackground = scheme.surface,
            extra = if (isDark) scheme.inverseSurface else scheme.surfaceContainerLowest,
            onExtra = if (isDark) scheme.inverseOnSurface else scheme.onSurface,
            shadow = Color.Black.copy(alpha = SHADOW_ALPHA),
            ground = ground,
            hill = lerp(ground, scheme.onSurface, 0.03f),
            forest = lerp(ground, scheme.onSurface, 0.07f),
            rock = Color.hsl(ROCK_HUE, ROCK_SATURATION, if (isDark) 0.62f else 0.68f),
            rockShade = Color.hsl(ROCK_HUE, ROCK_SATURATION, if (isDark) 0.34f else 0.42f),
            snow = brightest,
            water = water,
            sand = Color.hsl(SAND_HUE, SAND_SATURATION, if (isDark) 0.66f else 0.78f),
            fallback = scheme.onSurfaceVariant,
            snails = teamBySlot.mapValues { (_, team) -> teams.getValue(team) },
            teams = teams,
        )
    }
}

private fun Color.asWall(): Color = lerp(this, Color.Black, WALL_SHADE)

private fun teamColor(hue: Float, isDark: Boolean): Color = Color.hsl(
    hue = hue.mod(FULL_CIRCLE),
    saturation = TEAM_SATURATION,
    lightness = if (isDark) TEAM_LIGHTNESS_ON_DARK else TEAM_LIGHTNESS_ON_LIGHT,
)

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
