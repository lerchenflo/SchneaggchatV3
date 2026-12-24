package org.lerchenflo.schneaggchatv3mp.sharedUi.map

import org.maplibre.compose.map.MapUiOptions

/**
 * For a map in a panel that is clipped, changes its size or moves: it is drawn like any other content.
 * The standard on Android is faster, but its own window behind the app can stay black or keep an old
 * size there.
 */
expect val inlineMapUiOptions: MapUiOptions
