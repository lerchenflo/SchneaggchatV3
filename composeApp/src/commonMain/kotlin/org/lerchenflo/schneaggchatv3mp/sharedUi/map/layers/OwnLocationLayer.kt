package org.lerchenflo.schneaggchatv3mp.sharedUi.map.layers

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.layers.LocationIndicatorDefaults
import org.maplibre.compose.layers.LocationIndicatorLayer
import org.maplibre.compose.location.HeadingMeasurement
import org.maplibre.compose.location.LocationMeasurement
import org.maplibre.compose.util.MaplibreComposable
import org.maplibre.spatialk.units.extensions.degrees
import org.maplibre.spatialk.units.extensions.inMeters

/** The own position's blue, as on most map apps (not a theme color: it must read on every map style). */
internal val OWN_LOCATION_COLOR = Color(0xFF4285F4)

/** From this speed on (m/s) the GPS course is reliable, so the arrow follows the travel direction. */
private const val MOVING_METERS_PER_SECOND = 3.0

/** Half the cone's width when the compass reports no accuracy. */
private const val DEFAULT_CONE_HALF_ANGLE = 25.0

private const val ACCURACY_FILL_ALPHA = 0.12f
private const val ACCURACY_BORDER_ALPHA = 0.4f
private const val CONE_ALPHA = 0.35f

/**
 * The own position: a dot with the GPS accuracy as a circle in real meters around it. Standing,
 * a cone shows where the phone points (compass [heading]); moving, the arrow follows the travel
 * course instead. Position and direction changes glide smoothly.
 */
@Composable
@MaplibreComposable
internal fun OwnLocationLayer(
    location: LocationMeasurement,
    heading: HeadingMeasurement?,
    onClick: () -> Unit,
) {
    val isMoving = (location.distancePerSecond?.inMeters ?: 0.0) > MOVING_METERS_PER_SECOND &&
        location.course != null
    val bearing = if (isMoving) location.course else heading?.bearing
    // The cone only while standing: on the move the arrow alone says where it goes
    val coneHalfAngle = if (isMoving || heading == null) null else heading.accuracy ?: DEFAULT_CONE_HALF_ANGLE.degrees

    LocationIndicatorLayer(
        id = "own-location",
        location = location.position,
        bearing = bearing,
        accuracyRadius = location.horizontalAccuracy,
        bearingAccuracy = coneHalfAngle,
        bearingAccuracyColor = const(OWN_LOCATION_COLOR.copy(alpha = CONE_ALPHA)),
        accuracyRadiusColor = OWN_LOCATION_COLOR.copy(alpha = ACCURACY_FILL_ALPHA),
        accuracyRadiusBorderColor = OWN_LOCATION_COLOR.copy(alpha = ACCURACY_BORDER_ALPHA),
        topImage = LocationIndicatorDefaults.topImage(color = OWN_LOCATION_COLOR),
        bearingImage = LocationIndicatorDefaults.bearingImage(color = OWN_LOCATION_COLOR),
        onClick = {
            onClick()
            ClickResult.Consume
        },
    )
}
