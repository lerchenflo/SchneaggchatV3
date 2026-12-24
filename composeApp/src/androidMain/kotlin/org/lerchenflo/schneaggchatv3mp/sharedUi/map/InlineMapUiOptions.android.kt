package org.lerchenflo.schneaggchatv3mp.sharedUi.map

import org.maplibre.compose.map.AndroidRenderMode
import org.maplibre.compose.map.MapUiOptions

actual val inlineMapUiOptions: MapUiOptions = MapUiOptions { renderMode = AndroidRenderMode.Texture }
