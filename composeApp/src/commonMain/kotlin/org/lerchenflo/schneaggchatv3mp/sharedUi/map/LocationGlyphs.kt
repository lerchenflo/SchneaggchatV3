package org.lerchenflo.schneaggchatv3mp.sharedUi.map

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Cabin
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.DinnerDining
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Icecream
import androidx.compose.material.icons.filled.KebabDining
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalPizza
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.LunchDining
import androidx.compose.material.icons.filled.PedalBike
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Pool
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.RamenDining
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.SportsBar
import androidx.compose.material.icons.filled.SportsMotorsports
import androidx.compose.material.icons.filled.SportsTennis
import androidx.compose.material.icons.filled.SportsVolleyball
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.graphics.vector.ImageVector
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LocationType

/** The plain symbol a place type shows on a map style with [MapMarkerLook.Glyph] markers. */
fun LocationType.glyph(): ImageVector = when (this) {
    LocationType.RADAR -> Icons.Default.Radar
    LocationType.CAMPING -> Icons.Default.Cabin
    LocationType.SIGHTSEEING -> Icons.Default.PhotoCamera
    LocationType.SWIMMING -> Icons.Default.Pool
    LocationType.CLIMBINGSPOT -> Icons.Default.Terrain
    LocationType.PARTY -> Icons.Default.Celebration
    LocationType.WIFI -> Icons.Default.Wifi
    LocationType.POLICE -> Icons.Default.LocalPolice
    LocationType.MOUNTAIN_STREET -> Icons.Default.Route
    LocationType.WHEELIESPOT -> Icons.Default.TwoWheeler
    LocationType.OFFROAD_MOTORCYCLE -> Icons.Default.SportsMotorsports
    LocationType.VIEWPOINT -> Icons.Default.Visibility
    LocationType.FOOD_KEBAB -> Icons.Default.KebabDining
    LocationType.FOOD_PIZZA -> Icons.Default.LocalPizza
    LocationType.FOOD_BURGER -> Icons.Default.LunchDining
    LocationType.FOOD_BEER -> Icons.Default.SportsBar
    LocationType.FOOD_ICE -> Icons.Default.Icecream
    LocationType.FOOD_ASIAN -> Icons.Default.RamenDining
    LocationType.FOOD_GREEK -> Icons.Default.DinnerDining
    LocationType.FOOD_AUSTRIAN -> Icons.Default.Restaurant
    LocationType.FOOD_CAFE_BAKERY -> Icons.Default.LocalCafe
    LocationType.FOOD_OTHER -> Icons.Default.Fastfood
    LocationType.VOLLEYBALL -> Icons.Default.SportsVolleyball
    LocationType.BICYCLE -> Icons.Default.PedalBike
    LocationType.OUTDOOR_FITNESS -> Icons.Default.FitnessCenter
    LocationType.TABLE_TENNIS -> Icons.Default.SportsTennis
    LocationType.TENNIS -> Icons.Default.SportsTennis
    LocationType.HORSE_RIDING -> Icons.Default.Pets
    LocationType.BIKE_SERVICE_STATION -> Icons.Default.Build
}
