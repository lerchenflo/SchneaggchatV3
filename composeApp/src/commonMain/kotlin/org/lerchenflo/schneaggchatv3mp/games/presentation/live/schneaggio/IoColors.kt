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

/** How much a name is mixed with the color of normal text, so it can be read. */
private const val NAME_INK = 0.4f
private const val TEAM_SATURATION = 0.7f
private const val TEAM_LIGHTNESS_ON_DARK = 0.6f
private const val TEAM_LIGHTNESS_ON_LIGHT = 0.5f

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
    /** Below what stands up from the ground. */
    val shadow: Color,
    val ground: Color,
    /** Pale, they only change how far one sees. */
    val hill: Color,
    val forest: Color,
    val mountain: Color,
    private val fallback: Color,
    private val snails: Map<Int, Color>,
    private val teams: Map<Int, Color>,
) {
    val groundWall = ground.asWall()
    val mountainWall = mountain.asWall()
    val extraWall = extra.asWall()
    private val landWalls = snails.mapValues { it.value.asWall() }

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

    fun team(team: Int): Color = teams[team] ?: fallback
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
        val ground = if (isDark) lerp(scheme.surfaceContainerHigh, scheme.secondary, 0.1f) else lerp(scheme.surface, scheme.secondaryContainer, 0.2f)
        IoColors(
            background = lerp(scheme.surface, scheme.secondary, if (isDark) 0.15f else 0.35f),
            zone = scheme.error,
            label = scheme.onSurface,
            labelBackground = scheme.surface,
            extra = if (isDark) scheme.inverseSurface else scheme.surfaceContainerLowest,
            onExtra = if (isDark) scheme.inverseOnSurface else scheme.onSurface,
            shadow = Color.Black.copy(alpha = SHADOW_ALPHA),
            ground = ground,
            hill = lerp(ground, scheme.onSurface, 0.03f),
            forest = lerp(ground, scheme.onSurface, 0.07f),
            mountain = lerp(scheme.surface, scheme.onSurface, 0.35f),
            fallback = scheme.onSurfaceVariant,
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
