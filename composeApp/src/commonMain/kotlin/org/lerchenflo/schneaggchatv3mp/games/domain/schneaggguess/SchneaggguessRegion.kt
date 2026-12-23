package org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess

import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting
import org.lerchenflo.schneaggchatv3mp.utilities.geo.GeoPolygon
import org.lerchenflo.schneaggchatv3mp.utilities.geo.contains

/** Region the daily challenge is played in (Vorarlberg); a daily result also counts on its board. */
const val SCHNEAGGGUESS_DAILY_REGION_ID = "AT-8"

/** From the widest to the smallest; the selector map shows the next level when zooming in. */
enum class RegionLevel {
    WORLD,
    CONTINENT,
    COUNTRY,
    STATE,
    DISTRICT,
    MUNICIPALITY,

    /** Only the built-up part of a municipality; just a few municipalities have one. */
    TOWN,
}

data class SchneaggguessRegion(
    val id: String,
    val parentId: String?,
    val level: RegionLevel,
    /** Keyed by language code: "en", "de", "it". */
    val names: Map<String, String>,
    /** Null for the World: it has no border, a guess may go anywhere. */
    val outline: List<GeoPolygon>?,
    /** Diagonal of the outline's bounding box, the distance scale of [roundPoints]. */
    val diagonalMeters: Long,
) {
    fun acceptsGuessAt(position: LatLong): Boolean = outline?.let { position in it } ?: true

    fun localizedName(language: LanguageSetting): String =
        names[language.regionNameKey()] ?: names[ENGLISH_NAME_KEY] ?: names.values.firstOrNull() ?: id
}

/** A region in the opened list; [depth] counts the regions around it that are in the list too. */
data class RegionTreeRow(
    val region: SchneaggguessRegion,
    val depth: Int,
    val hasSmallerRegions: Boolean,
    val isExpanded: Boolean,
)

/**
 * The regions as a tree, World to town, where only the [expandedIds] show what is inside them. By name, but the
 * way to Vorarlberg comes first everywhere: most people play there.
 */
fun List<SchneaggguessRegion>.toTreeRows(expandedIds: Set<String>, language: LanguageSetting): List<RegionTreeRow> {
    val ids = mapTo(mutableSetOf()) { it.id }
    val homeIds = pathTo(SCHNEAGGGUESS_DAILY_REGION_ID).mapTo(mutableSetOf()) { it.id }
    val order = compareBy<SchneaggguessRegion>({ it.id !in homeIds }, { it.localizedName(language).toSortKey() })
    // A region whose parent is not in the list stands at the top
    val childrenByParent = sortedWith(order).groupBy { region -> region.parentId.takeIf { it in ids } }

    fun rowsBelow(parentId: String?, depth: Int): List<RegionTreeRow> = childrenByParent[parentId].orEmpty().flatMap { region ->
        val hasSmallerRegions = region.id in childrenByParent
        val isExpanded = hasSmallerRegions && region.id in expandedIds
        listOf(RegionTreeRow(region, depth, hasSmallerRegions, isExpanded)) + if (isExpanded) rowsBelow(region.id, depth + 1) else emptyList()
    }
    return rowsBelow(parentId = null, depth = 0)
}

/** From the widest region down to [regionId] itself; empty if it is not in the list. */
fun List<SchneaggguessRegion>.pathTo(regionId: String): List<SchneaggguessRegion> {
    val byId = associateBy { it.id }
    return generateSequence(byId[regionId]) { byId[it.parentId] }.toList().asReversed()
}

/** Every region with [query] in its name, by name. */
fun List<SchneaggguessRegion>.matchingName(query: String, language: LanguageSetting): List<SchneaggguessRegion> =
    filter { it.localizedName(language).contains(query.trim(), ignoreCase = true) }
        .sortedBy { it.localizedName(language).toSortKey() }

/** Österreich belongs to O, not behind Z. */
private fun String.toSortKey(): String = lowercase().replace('ä', 'a').replace('ö', 'o').replace('ü', 'u')

private const val ENGLISH_NAME_KEY = "en"

private fun LanguageSetting.regionNameKey(): String = when (this) {
    LanguageSetting.GERMAN, LanguageSetting.VORI -> "de"
    LanguageSetting.ITALIAN -> "it"
    LanguageSetting.ENGLISH, LanguageSetting.SYSTEM -> ENGLISH_NAME_KEY
}
