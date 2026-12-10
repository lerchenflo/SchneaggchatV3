package org.lerchenflo.schneaggchatv3mp.sharedUi.map

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.DpSize
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.jetbrains.compose.resources.imageResource
import org.lerchenflo.schneaggchatv3mp.chat.domain.User
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.layers.OWN_LOCATION_COLOR
import org.lerchenflo.schneaggchatv3mp.utilities.geo.approximateDistanceMeters
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.image
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.layers.FeaturesClickHandler
import org.maplibre.compose.layers.SymbolLayer
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.util.MaplibreComposable
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.Point
import org.maplibre.spatialk.geojson.Position
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.icon_beer
import schneaggchatv3mp.composeapp.generated.resources.icon_nutzer
import kotlin.math.roundToInt

// Friends close together on screen merged into one "hock" marker (group hangout). Shared, so the
// Schneaggmap and the small previews merge users the same way.

//Radius, in dp, within which nearby friends get merged into one marker - converted to meters via
//the camera's current scale so it stays a constant on-screen size regardless of zoom level.
private const val USER_CLUSTER_RADIUS_DP = 40.0

/** Users drawn as one marker at [centroid]; a single user is drawn as their own marker. */
data class UserCluster(val users: List<User>, val centroid: Position) {
    //Stable identity (independent of member order) so layers/icons key correctly across
    //recompositions and only churn when membership actually changes.
    val key: String get() = users.map { it.id }.sorted().joinToString("-")
}

/**
 * [users] with a location, merged into clusters when [merge] is on (setting "merge map users"),
 * else one cluster per user. [metersPerDp] is the camera's current scale; zero (map not drawn yet)
 * only merges users at the very same spot.
 */
@Composable
fun rememberUserClusters(users: List<User>, merge: Boolean, metersPerDp: Double): List<UserCluster> {
    //Quantized so a continuous pinch/pan gesture doesn't re-cluster (and churn the GL layers) every frame
    val radiusMeters = (USER_CLUSTER_RADIUS_DP * metersPerDp / 5.0).roundToInt() * 5.0
    return remember(users, radiusMeters, merge) {
        if (merge) {
            clusterUsersByProximity(users, radiusMeters)
        } else {
            users.mapNotNull { user ->
                val location = user.location ?: return@mapNotNull null
                UserCluster(users = listOf(user), centroid = Position(longitude = location.long, latitude = location.lat))
            }
        }
    }
}

//Greedily grows each cluster from a seed user, re-checking the running centroid against the
//remaining users so chains of nearby users merge together rather than only the seed's neighbors.
private fun clusterUsersByProximity(users: List<User>, radiusMeters: Double): List<UserCluster> {
    val remaining = users.filter { it.location != null }.toMutableList()
    val clusters = mutableListOf<UserCluster>()

    while (remaining.isNotEmpty()) {
        val members = mutableListOf(remaining.removeAt(0))
        var grew = true
        while (grew) {
            grew = false
            val centroidLat = members.map { it.location!!.lat }.average()
            val centroidLong = members.map { it.location!!.long }.average()
            val iterator = remaining.iterator()
            while (iterator.hasNext()) {
                val candidate = iterator.next()
                val location = candidate.location!!
                if (approximateDistanceMeters(centroidLat, centroidLong, location.lat, location.long) <= radiusMeters) {
                    members.add(candidate)
                    iterator.remove()
                    grew = true
                }
            }
        }
        val centroidLat = members.map { it.location!!.lat }.average()
        val centroidLong = members.map { it.location!!.long }.average()
        clusters.add(UserCluster(users = members, centroid = Position(longitude = centroidLong, latitude = centroidLat)))
    }

    return clusters
}

/**
 * The hock icon of every cluster with 2+ users, by [UserCluster.key]: the members' raw profile
 * pictures from [avatars] around a beer. [ownId]'s user is shown as the blue own-location dot,
 * so "you" stays recognizable inside a hock.
 */
@Composable
fun rememberUserClusterIcons(
    clusters: List<UserCluster>,
    avatars: Map<String, ImageBitmap>,
    ownId: String? = null,
): Map<String, MarkerIcon> {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    //A translucent version of the marker pill background as the "table"
    val backgroundColor = rememberUserMarkerStyle().pillColor.copy(alpha = 0.85f)
    val countBackgroundColor = MaterialTheme.colorScheme.primary
    val countTextColor = MaterialTheme.colorScheme.onPrimary
    val beerIcon = imageResource(Res.drawable.icon_beer)
    //For members whose profile picture hasn't loaded, so the ring still shows every member
    val defaultAvatar = imageResource(Res.drawable.icon_nutzer)
    val ownDotAvatar = remember(defaultAvatar) { ownLocationDotAvatar(defaultAvatar) }

    return remember(
        clusters, avatars, ownId, backgroundColor, beerIcon, defaultAvatar, ownDotAvatar,
        textMeasurer, countBackgroundColor, countTextColor,
    ) {
        clusters.filter { it.users.size >= 2 }.associate { cluster ->
            //Always one avatar per member so the ring accurately reflects how many people are in it
            val pictures = cluster.users.map { user ->
                if (user.id == ownId) ownDotAvatar else avatars[user.id] ?: defaultAvatar
            }
            val bitmap = mergeClusterAvatarsIcon(
                profilePictures = pictures,
                beerIcon = beerIcon,
                backgroundColor = backgroundColor,
                density = density,
                textMeasurer = textMeasurer,
                countBackgroundColor = countBackgroundColor,
                countTextColor = countTextColor,
            )
            val size = with(density) { DpSize(bitmap.width.toDp(), bitmap.height.toDp()) }
            cluster.key to MarkerIcon(bitmap = bitmap, size = size)
        }
    }
}

//A blue dot with a white ring (matching the standalone "own location" marker), the size of [template]
private fun ownLocationDotAvatar(template: ImageBitmap): ImageBitmap {
    val size = template.width.coerceAtLeast(template.height)
    val bitmap = ImageBitmap(size, size)
    val canvas = Canvas(bitmap)
    val center = Offset(size / 2f, size / 2f)
    val radius = size / 2f * 0.85f

    canvas.drawCircle(center = center, radius = radius, paint = Paint().apply { color = OWN_LOCATION_COLOR })
    canvas.drawCircle(
        center = center,
        radius = radius,
        paint = Paint().apply {
            color = Color.White
            style = PaintingStyle.Stroke
            strokeWidth = size * 0.08f
        }
    )
    return bitmap
}

/**
 * Draws [clusters]: a single user as their [UserMarkerLayer] with the icon from [userIcons], 2+
 * users as one hock marker (layer and feature id `cluster-<key>`) with the icon from [clusterIcons].
 * [hiddenUserId]'s single marker is left out (the own user, drawn by the own location layer).
 */
@Composable
@MaplibreComposable
fun UserClusterLayers(
    clusters: List<UserCluster>,
    userIcons: Map<String, MarkerIcon>,
    clusterIcons: Map<String, MarkerIcon>,
    hiddenUserId: String? = null,
    onUserClick: FeaturesClickHandler? = null,
    onClusterClick: ((UserCluster) -> Unit)? = null,
) {
    clusters.forEach { cluster ->
        if (cluster.users.size == 1) {
            val user = cluster.users.first()
            if (user.id != hiddenUserId) {
                UserMarkerLayer(
                    userId = user.id,
                    position = cluster.centroid,
                    marker = userIcons[user.id],
                    onClick = onUserClick,
                )
            }
        } else {
            key(cluster.key) {
                UserClusterMarkerLayer(cluster, clusterIcons[cluster.key], onClusterClick)
            }
        }
    }
}

@Composable
@MaplibreComposable
private fun UserClusterMarkerLayer(
    cluster: UserCluster,
    icon: MarkerIcon?,
    onClick: ((UserCluster) -> Unit)?,
) {
    safeAdd(layerId = "cluster-${cluster.key}") {
        val source = rememberGeoJsonSource(
            data = GeoJsonData.Features(
                FeatureCollection(
                    features = listOf(Feature(
                        geometry = Point(coordinates = cluster.centroid),
                        properties = buildJsonObject {},
                        id = JsonPrimitive(cluster.key)
                    ))
                )
            )
        )

        if (icon != null) {
            SymbolLayer(
                id = "cluster-${cluster.key}",
                source = source,
                onClick = if (onClick == null) null else { _ ->
                    onClick(cluster)
                    ClickResult.Consume
                },
                iconImage = image(BitmapPainter(icon.bitmap), size = icon.size),
                iconAllowOverlap = const(true)
            )
        }
    }
}
