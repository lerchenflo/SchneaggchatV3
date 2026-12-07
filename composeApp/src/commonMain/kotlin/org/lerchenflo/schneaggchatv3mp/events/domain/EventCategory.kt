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

    // Seed ids (`plans/TAGS_PLAN.md` starter list), in a fixed order for the calendar dot color
    private val icons: List<Pair<String, ImageVector>> = listOf(
        "sport" to Icons.Default.FitnessCenter,
        "winter-sports" to Icons.Default.DownhillSkiing,
        "outdoor" to Icons.Default.Terrain,
        "motor" to Icons.Default.DirectionsCar,
        "music" to Icons.Default.MusicNote,
        "creative" to Icons.Default.Brush,
        "games" to Icons.Default.SportsEsports,
        "tech" to Icons.Default.Memory,
        "food" to Icons.Default.Restaurant,
        "culture" to Icons.Default.TheaterComedy,
        "media" to Icons.Default.Movie,
        "community" to Icons.Default.VolunteerActivism,
        "animals" to Icons.Default.Pets,
        "other" to Icons.Default.Event,
        "party" to Icons.Default.Celebration,
        "trip" to Icons.Default.Luggage,
        "work" to Icons.Default.Work,
    )
    private val iconById: Map<String, ImageVector> = icons.toMap()
    private val orderById: Map<String, Int> = icons.mapIndexed { index, (id, _) -> id to index }.toMap()

    /** The catalog categories an event can have, in picker order: the seed order, then new ones A-Z. */
    fun sorted(catalog: List<Tag>): List<Tag> =
        catalog
            .filter { it.isCategory && it.group?.forEvents == true }
            .sortedWith(compareBy<Tag> { orderById[it.id] ?: Int.MAX_VALUE }.thenBy { it.names.english.lowercase() })

    fun icon(categoryId: String): ImageVector = iconById[categoryId] ?: Icons.Default.Event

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
