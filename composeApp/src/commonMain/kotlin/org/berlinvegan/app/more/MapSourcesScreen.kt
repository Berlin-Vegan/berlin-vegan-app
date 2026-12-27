package org.berlinvegan.app.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import org.berlinvegan.app.DetailScaffold
import org.berlinvegan.app.LinkGroup
import org.berlinvegan.app.PagePadding
import org.berlinvegan.app.heading
import org.berlinvegan.app.item
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.brush
import org.berlinvegan.app.resources.cloud_download
import org.berlinvegan.app.resources.landscape
import org.berlinvegan.app.resources.layers
import org.berlinvegan.app.resources.map
import org.berlinvegan.app.resources.map_source_maplibre
import org.berlinvegan.app.resources.map_source_maplibre_text
import org.berlinvegan.app.resources.map_source_natural_earth
import org.berlinvegan.app.resources.map_source_natural_earth_text
import org.berlinvegan.app.resources.map_source_noto_sans
import org.berlinvegan.app.resources.map_source_noto_sans_text
import org.berlinvegan.app.resources.map_source_openfreemap
import org.berlinvegan.app.resources.map_source_openfreemap_text
import org.berlinvegan.app.resources.map_source_openmaptiles
import org.berlinvegan.app.resources.map_source_openmaptiles_text
import org.berlinvegan.app.resources.map_source_openstreetmap
import org.berlinvegan.app.resources.map_source_openstreetmap_text
import org.berlinvegan.app.resources.map_source_osm_bright
import org.berlinvegan.app.resources.map_source_osm_bright_text
import org.berlinvegan.app.resources.map_source_positron
import org.berlinvegan.app.resources.map_source_positron_text
import org.berlinvegan.app.resources.map_source_wikidata
import org.berlinvegan.app.resources.map_source_wikidata_text
import org.berlinvegan.app.resources.map_sources
import org.berlinvegan.app.resources.map_sources_app
import org.berlinvegan.app.resources.map_sources_loaded
import org.berlinvegan.app.resources.map_sources_loaded_text
import org.berlinvegan.app.resources.map_sources_provider
import org.berlinvegan.app.resources.map_sources_text
import org.berlinvegan.app.resources.match_case
import org.berlinvegan.app.resources.palette
import org.berlinvegan.app.resources.signpost
import org.berlinvegan.app.resources.translate
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Where the app gets a part of the map from. */
private enum class MapSourceSection(val title: StringResource, val text: StringResource? = null) {
    Provider(Res.string.map_sources_provider),
    Loaded(Res.string.map_sources_loaded, Res.string.map_sources_loaded_text),
    App(Res.string.map_sources_app),
}

/** The projects behind the map, in the order of the page. */
private enum class MapSource(
    val section: MapSourceSection,
    val icon: DrawableResource,
    val label: StringResource,
    val url: String,
    val text: StringResource,
) {
    OpenFreeMap(
        MapSourceSection.Provider,
        Res.drawable.cloud_download,
        Res.string.map_source_openfreemap,
        "https://openfreemap.org",
        Res.string.map_source_openfreemap_text,
    ),
    OpenStreetMap(
        MapSourceSection.Loaded,
        Res.drawable.map,
        Res.string.map_source_openstreetmap,
        "https://www.openstreetmap.org/copyright",
        Res.string.map_source_openstreetmap_text,
    ),
    NaturalEarth(
        MapSourceSection.Loaded,
        Res.drawable.landscape,
        Res.string.map_source_natural_earth,
        "https://www.naturalearthdata.com",
        Res.string.map_source_natural_earth_text,
    ),
    Wikidata(
        MapSourceSection.Loaded,
        Res.drawable.translate,
        Res.string.map_source_wikidata,
        "https://www.wikidata.org",
        Res.string.map_source_wikidata_text,
    ),
    OpenMapTiles(
        MapSourceSection.Loaded,
        Res.drawable.layers,
        Res.string.map_source_openmaptiles,
        "https://www.openmaptiles.org/",
        Res.string.map_source_openmaptiles_text,
    ),
    OsmBright(
        MapSourceSection.Loaded,
        Res.drawable.signpost,
        Res.string.map_source_osm_bright,
        "https://github.com/openmaptiles/osm-bright-gl-style",
        Res.string.map_source_osm_bright_text,
    ),
    NotoSans(
        MapSourceSection.Loaded,
        Res.drawable.match_case,
        Res.string.map_source_noto_sans,
        "https://fonts.google.com/noto/specimen/Noto+Sans",
        Res.string.map_source_noto_sans_text,
    ),
    Positron(
        MapSourceSection.App,
        Res.drawable.palette,
        Res.string.map_source_positron,
        "https://github.com/openmaptiles/positron-gl-style",
        Res.string.map_source_positron_text,
    ),
    MapLibre(
        MapSourceSection.App,
        Res.drawable.brush,
        Res.string.map_source_maplibre,
        "https://maplibre.org",
        Res.string.map_source_maplibre_text,
    ),
}

/**
 * Names everything that the map consists of, and what the app loads from where. The map itself only names those who
 * demand it.
 */
@Composable
internal fun MapSourcesScreen(onBack: () -> Unit) {
    val listState = rememberLazyListState()
    DetailScaffold(stringResource(Res.string.map_sources), onBack, listState) { padding, _ ->
        val links = LocalUriHandler.current
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = padding + PagePadding,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { Text(stringResource(Res.string.map_sources_text)) }
            MapSource.entries.groupBy { it.section }.forEach { (section, sources) ->
                heading(section.title)
                section.text?.let { item { Text(stringResource(it)) } }
                item { LinkGroup(sources.map { links.item(it.icon, it.label, it.url, it.text) }) }
            }
        }
    }
}
