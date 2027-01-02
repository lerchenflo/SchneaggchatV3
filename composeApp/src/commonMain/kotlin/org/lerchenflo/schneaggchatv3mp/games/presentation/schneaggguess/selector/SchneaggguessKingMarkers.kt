package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.MarkerIcon
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.PlayerMarkerData
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.PlayerMarkerLayer
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.drawPlaceholderPicture
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.rememberPlayerMarkers
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import org.lerchenflo.schneaggchatv3mp.utilities.geo.labelPoint
import org.maplibre.compose.util.MaplibreComposable
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_top_players
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_total_points

/**
 * The marker of every king by region id (plan decisions 63-65): picture, name, best score and a line that says the tap
 * opens the best players; a hidden or missing picture shows a crown.
 * Keywords: king, marker, best, player, region, top, leaderboard, map
 */
@Composable
fun rememberKingMarkers(kings: Map<String, SchneaggguessKing>): Map<String, MarkerIcon> {
    val crown = MaterialTheme.colorScheme.onPrimaryContainer
    val crownBackground = MaterialTheme.colorScheme.primaryContainer
    val density = LocalDensity.current
    val crownPicture = remember(crown, crownBackground, density) {
        drawPlaceholderPicture(density) { drawCrown(crown, crownBackground) }
    }
    val topPlayers = stringResource(Res.string.schneaggguess_top_players)
    val players = kings.mapValues { (_, king) ->
        PlayerMarkerData(
            name = king.identity.name.text(),
            detail = stringResource(Res.string.schneaggguess_total_points, king.bestScore) + "\n" + topPlayers,
            storedPicture = king.identity.profilePictureUrl,
        )
    }
    return rememberPlayerMarkers(players, placeholder = crownPicture)
}

/** A king's marker on the point inside each region of [regions] that has one in [markers]; a tap opens the region. */
@Composable
@MaplibreComposable
fun KingMarkerLayers(
    regions: List<SchneaggguessRegion>,
    markers: Map<String, MarkerIcon>,
    onClick: (regionId: String) -> Unit,
) {
    regions.forEach { region ->
        key(region.id) {
            val position = remember(region.outline) { region.outline?.labelPoint() }
            val marker = markers[region.id]
            if (position != null && marker != null) {
                PlayerMarkerLayer(
                    layerId = "schneaggguess-king-${region.id}",
                    position = position,
                    marker = marker,
                    onClick = { onClick(region.id) },
                )
            }
        }
    }
}

/** A crown on a disc (plan decision 65). */
private fun DrawScope.drawCrown(crown: Color, background: Color) {
    drawCircle(background)
    drawPath(crownPath(size), crown)
    drawRect(crown, topLeft = Offset(size.width * 0.24f, size.height * 0.70f), size = Size(size.width * 0.52f, size.height * 0.07f))
}

// Three points, the middle one highest, above a band
private fun crownPath(size: Size): Path = Path().apply {
    val w = size.width
    val h = size.height
    moveTo(w * 0.24f, h * 0.66f)
    lineTo(w * 0.20f, h * 0.34f)
    lineTo(w * 0.37f, h * 0.48f)
    lineTo(w * 0.50f, h * 0.26f)
    lineTo(w * 0.63f, h * 0.48f)
    lineTo(w * 0.80f, h * 0.34f)
    lineTo(w * 0.76f, h * 0.66f)
    close()
}
