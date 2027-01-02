package org.lerchenflo.schneaggchatv3mp.games.data.remote.dto

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.RegionLevel
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessPlayerGuess
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessGuess
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessPhoto
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegionOverview
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.QueuedAction
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.utilities.geo.GeoPolygon

/** [regions] is null when the app's cached [version] (a hash, sent back unchanged) is still current. */
@Serializable
data class SchneaggguessRegionsResponse(
    val version: String,
    val regions: List<SchneaggguessRegionResponse>? = null,
)

@Serializable
data class SchneaggguessRegionResponse(
    val id: String,
    val parentId: String? = null,
    val level: String,
    val names: Map<String, String> = emptyMap(),
    /** GeoJSON MultiPolygon coordinates: polygons → rings → [long, lat]; null for the World. */
    val outline: List<List<List<List<Double>>>>? = null,
    val diagonalMeters: Long,
)

@Serializable
data class SchneaggguessPhotoResponse(
    val imageId: String,
    val url: String,
    val lat: Double,
    val long: Double,
    val photographer: String = "",
    val mapillaryUrl: String = "",
    val urlExpiresAt: Long,
    val panorama: Boolean = false,
    val compassAngle: Double? = null,
    val rotation: List<Double>? = null,
    val originalUrl: String? = null,
)

@Serializable
data class SchneaggguessStartRequest(
    val regionId: String,
)

@Serializable
data class SchneaggguessStartResponse(
    val regionId: String,
    val photos: List<SchneaggguessPhotoResponse>,
)

/** [guesses] are the rounds already played in this day's attempt (on any device). */
@Serializable
data class SchneaggguessDailyStartResponse(
    val day: Long,
    val regionId: String,
    val photos: List<SchneaggguessPhotoResponse>,
    val guesses: List<SchneaggguessDailyGuessResponse> = emptyList(),
    val scoreSubmitted: Boolean = false,
)

@Serializable
data class SchneaggguessDailyGuessRequest(
    val day: Long,
    val round: Int,
    val lat: Double,
    val long: Double,
    val points: Int,
    val timeMillis: Long,
)

@Serializable
data class SchneaggguessDailyGuessResponse(
    val round: Int,
    val lat: Double,
    val long: Double,
    val points: Int,
    val timeMillis: Long,
)

@Serializable
data class SchneaggguessPlayerGuessResponse(
    val userId: String,
    val lat: Double,
    val long: Double,
    val points: Int,
    val timeMillis: Long,
)

@Serializable
data class SchneaggguessDailyRankingResponse(
    val day: Long,
    val entries: List<HighscoreEntryResponse> = emptyList(),
)

@Serializable
data class SchneaggguessRegionOverviewResponse(
    val regionId: String,
    val myBestScore: Long? = null,
    val myBestTimeMillis: Long? = null,
    val myRank: Int? = null,
    val playerCount: Int = 0,
    val topUserId: String? = null,
    val topScore: Long? = null,
)

/** Null for a level this app version doesn't know yet, so a newer server can't break the list. */
fun SchneaggguessRegionResponse.toRegionOrNull(): SchneaggguessRegion? {
    val knownLevel = RegionLevel.entries.firstOrNull { it.name == level } ?: return null
    return SchneaggguessRegion(
        id = id,
        parentId = parentId,
        level = knownLevel,
        names = names,
        outline = outline?.map { it.toGeoPolygon() },
        diagonalMeters = diagonalMeters,
    )
}

private fun List<List<List<Double>>>.toGeoPolygon(): GeoPolygon = GeoPolygon(
    border = firstOrNull().orEmpty().map { it.toLatLong() },
    holes = drop(1).map { ring -> ring.map { it.toLatLong() } },
)

private fun List<Double>.toLatLong(): LatLong = LatLong(lat = this[1], long = this[0])

fun SchneaggguessPhotoResponse.toPhoto(): SchneaggguessPhoto = SchneaggguessPhoto(
    imageId = imageId,
    url = url,
    position = LatLong(lat = lat, long = long),
    photographer = photographer,
    mapillaryUrl = mapillaryUrl,
    urlExpiresAt = urlExpiresAt,
    panorama = panorama,
    compassAngle = compassAngle,
    rotation = rotation,
    originalUrl = originalUrl,
)

fun SchneaggguessDailyGuessResponse.toGuess(): SchneaggguessGuess = SchneaggguessGuess(
    round = round,
    position = LatLong(lat = lat, long = long),
    points = points,
    timeMillis = timeMillis,
)

fun QueuedAction.SchneaggguessDailyGuess.toRequest(): SchneaggguessDailyGuessRequest = SchneaggguessDailyGuessRequest(
    day = day,
    round = round,
    lat = lat,
    long = long,
    points = points,
    timeMillis = timeMillis,
)

fun SchneaggguessPlayerGuessResponse.toPlayerGuess(): SchneaggguessPlayerGuess = SchneaggguessPlayerGuess(
    userId = userId,
    position = LatLong(lat = lat, long = long),
    points = points,
    timeMillis = timeMillis,
)

fun SchneaggguessRegionOverviewResponse.toRegionOverview(): SchneaggguessRegionOverview = SchneaggguessRegionOverview(
    regionId = regionId,
    myBestScore = myBestScore,
    myBestTimeMillis = myBestTimeMillis,
    myRank = myRank,
    playerCount = playerCount,
    kingUserId = topUserId,
    kingScore = topScore,
)
