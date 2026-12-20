package org.lerchenflo.schneaggchatv3mp.events.domain

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DownhillSkiing
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag

/**
 * An event's type is a category of the server's tag catalog (user, 2026-11-29: the fixed
 * `EventType` enum went away). The name comes with the catalog; the icon is the app's, by the
 * category id. A category this build doesn't know yet gets the default icon until an update.
 */
object EventCategories {
    /** New events start in "other"; it always exists in the catalog. */
    const val DEFAULT_ID = "other"

    /** How the app draws a category: its icon and the fixed color of its tile. */
    private class Look(val id: String, val icon: ImageVector, val tileColor: Color)

    // Fixed (non-theme) tile colors (user, 2026-12-20): the same in every app theme, dark enough for a
    // white icon. Related categories share one, 17 clearly different colors don't exist.
    private val Blue = Color(0xFF1565C0)
    private val Green = Color(0xFF2E7D32)
    private val Purple = Color(0xFF7B1FA2)
    private val Orange = Color(0xFFC43E00)
    private val Crimson = Color(0xFFA3195B)
    private val Indigo = Color(0xFF4A3AB5)
    private val Teal = Color(0xFF00796B)
    private val Slate = Color(0xFF546E7A)

    /** Icons and text on a [tileColor]. */
    val onTileColor: Color = Color.White

    // Seed ids (the starter list), in a fixed order for the calendar dot color
    private val looks: List<Look> = listOf(
        Look("sport", Icons.Default.FitnessCenter, Blue),
        Look("winter-sports", Icons.Default.DownhillSkiing, Blue),
        Look("outdoor", Icons.Default.Terrain, Green),
        Look("motor", Icons.Default.DirectionsCar, Slate),
        Look("music", Icons.Default.MusicNote, Purple),
        Look("creative", Icons.Default.Brush, Crimson),
        Look("games", Icons.Default.SportsEsports, Indigo),
        Look("tech", Icons.Default.Memory, Indigo),
        Look("food", Icons.Default.Restaurant, Orange),
        Look("culture", Icons.Default.TheaterComedy, Crimson),
        Look("media", Icons.Default.Movie, Crimson),
        Look("community", Icons.Default.VolunteerActivism, Teal),
        Look("animals", Icons.Default.Pets, Green),
        Look("other", Icons.Default.Event, Slate),
        Look("party", Icons.Default.Celebration, Purple),
        Look("trip", Icons.Default.Luggage, Teal),
        Look("work", Icons.Default.Work, Slate),
    )
    private val lookById: Map<String, Look> = looks.associateBy { it.id }
    private val orderById: Map<String, Int> = looks.mapIndexed { index, look -> look.id to index }.toMap()

    /** The catalog categories an event can have, in picker order: the seed order, then new ones A-Z. */
    fun sorted(catalog: List<Tag>): List<Tag> =
        catalog
            .filter { it.isCategory && it.group?.forEvents == true }
            .sortedWith(compareBy<Tag> { orderById[it.id] ?: Int.MAX_VALUE }.thenBy { it.names.english.lowercase() })

    fun icon(categoryId: String): ImageVector = lookById[categoryId]?.icon ?: Icons.Default.Event

    /** Background of the category's icon everywhere an event is shown (map, list, event sheet, group picture), with [onTileColor] on it. */
    fun tileColor(categoryId: String): Color = lookById[categoryId]?.tileColor ?: Slate

    /**
     * Calendar-view dot color. Cycles through the theme's three accent roles - not a decodable
     * per-category legend, just "something is on this day". The `error` role is deliberately
     * excluded so a dot never reads as an error state.
     */
    @Composable
    fun color(categoryId: String): Color = when ((orderById[categoryId] ?: categoryId.hashCode()).mod(3)) {
        0 -> MaterialTheme.colorScheme.primary
        1 -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.tertiary
    }
}
