package org.lerchenflo.schneaggchatv3mp.sharedUi.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.maplibre.compose.map.MapState
import org.maplibre.compose.overlay.attributions
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.close
import schneaggchatv3mp.composeapp.generated.resources.map_data_title

private val HTML_TAG = Regex("<[^>]*>")

/** Name and licence page of everyone whose data is in the maps; every map style uses the same tiles. */
private val MAP_DATA_SOURCES = listOf(
    "OpenFreeMap" to "https://openfreemap.org",
    "© OpenMapTiles" to "https://openmaptiles.org",
    "© OpenStreetMap contributors (Open Database License)" to "https://www.openstreetmap.org/copyright",
)

/**
 * Always visible, half transparent strip with the map style's attributions (legally required
 * OSM/OpenMapTiles copyright notice). Plain text, so a tap never leaves the app for a website by
 * accident (user, 2026-12-22); the required links are in [MapDataDialog] in the map settings.
 */
@Composable
fun MapAttributionBar(
    mapState: MapState,
    modifier: Modifier = Modifier,
) {
    val mapStyle = mapState.style
    val attributions by remember(mapStyle) { derivedStateOf { mapStyle.attributions().map(::htmlToPlainText) } }
    if (attributions.isEmpty()) return

    Text(
        text = attributions.joinToString(separator = " "),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
            //Without this, a drag across the strip pans the map underneath it
            .pointerInput(Unit) {}
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/** Where the map data comes from, with links to the licences. */
@Composable
fun MapDataDialog(onDismiss: () -> Unit) {
    val linkStyles = TextLinkStyles(
        style = SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline)
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.map_data_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MAP_DATA_SOURCES.forEach { (name, url) ->
                    Text(buildAnnotatedString { withLink(LinkAnnotation.Url(url, linkStyles)) { append(name) } })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.close)) }
        },
    )
}

private fun htmlToPlainText(html: String): String =
    html.replace(HTML_TAG, "").replace("&copy;", "©").replace("&amp;", "&").trim()

@Preview
@Composable
private fun MapDataDialogPreview() {
    SchneaggchatTheme {
        MapDataDialog(onDismiss = {})
    }
}
