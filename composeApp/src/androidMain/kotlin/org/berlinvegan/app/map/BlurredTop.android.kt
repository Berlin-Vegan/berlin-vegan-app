package org.berlinvegan.app.map

import org.maplibre.compose.map.AndroidRenderMode
import org.maplibre.compose.map.MapUiOptions

internal actual val DrawnByCompose = MapUiOptions { renderMode = AndroidRenderMode.Texture }
