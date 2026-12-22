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

private const val ENGLISH_NAME_KEY = "en"

private fun LanguageSetting.regionNameKey(): String = when (this) {
    LanguageSetting.GERMAN, LanguageSetting.VORI -> "de"
    LanguageSetting.ITALIAN -> "it"
    LanguageSetting.ENGLISH, LanguageSetting.SYSTEM -> ENGLISH_NAME_KEY
}
