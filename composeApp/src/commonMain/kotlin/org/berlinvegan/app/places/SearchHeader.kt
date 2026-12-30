package org.berlinvegan.app.places

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import org.berlinvegan.app.ConnectedButtons
import org.berlinvegan.app.MessageCard
import org.berlinvegan.app.SearchTextField
import org.berlinvegan.app.WithTooltip
import org.berlinvegan.app.raised
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.favorite
import org.berlinvegan.app.resources.filter
import org.berlinvegan.app.resources.filter_favorites
import org.berlinvegan.app.resources.filter_open_now
import org.berlinvegan.app.resources.no_favorites
import org.berlinvegan.app.resources.no_results
import org.berlinvegan.app.resources.place_new
import org.berlinvegan.app.resources.reset
import org.berlinvegan.app.resources.search
import org.berlinvegan.app.resources.search_hint
import org.berlinvegan.app.resources.switch_restaurants
import org.berlinvegan.app.resources.switch_shops
import org.berlinvegan.app.resources.tune
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val WideLayout = 600.dp

/**
 * Switch, search and filters. The switch comes first, because the search only finds places of the selected kind. The
 * map and the list show the same header and the same places.
 */
@Composable
internal fun SearchHeader(
    viewModel: PlacesViewModel,
    state: PlacesUiState,
    resultCount: Int,
    today: LocalDate,
) {
    var isFilterSheetOpen by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val searchField = @Composable { fieldModifier: Modifier ->
            SearchField(
                query = viewModel.query,
                onQueryChanged = viewModel::onQueryChanged,
                sheetFilterCount = state.filter.sheetCount,
                onOpenFilters = { isFilterSheetOpen = true },
                modifier = fieldModifier,
            )
        }
        BoxWithConstraints(Modifier.padding(horizontal = 16.dp)) {
            if (maxWidth < WideLayout) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    KindSwitch(state.kind, viewModel::onKindSelected)
                    searchField(Modifier)
                }
            } else {
                // A tablet has enough width for both.
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    KindSwitch(state.kind, viewModel::onKindSelected)
                    searchField(Modifier.weight(1f))
                }
            }
        }
        QuickFilters(state.filter, state.hasNewPlaces(today), state.categories, viewModel::onFilterChanged)
        if (resultCount == 0 && state.places.isNotEmpty()) {
            val hasNoFavorites = state.filter.favoritesOnly && state.favorites.isEmpty()
            MessageCard(
                message = stringResource(if (hasNoFavorites) Res.string.no_favorites else Res.string.no_results),
                action = stringResource(Res.string.reset),
                onAction = viewModel::resetSearch,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }

    if (isFilterSheetOpen) {
        FilterSheet(
            state = state,
            resultCount = resultCount,
            onFilterChanged = viewModel::onFilterChanged,
            onDismiss = { isFilterSheetOpen = false },
        )
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChanged: (String) -> Unit,
    sheetFilterCount: Int,
    onOpenFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier.fillMaxWidth(), CircleShape, MaterialTheme.colorScheme.raised, shadowElevation = 2.dp) {
        SearchTextField(
            query = query,
            onQueryChanged = onQueryChanged,
            hint = stringResource(Res.string.search_hint),
            leadingIcon = { Icon(painterResource(Res.drawable.search), contentDescription = null) },
        ) {
            WithTooltip(stringResource(Res.string.filter)) {
                IconButton(onClick = onOpenFilters) {
                    BadgedBox(badge = { if (sheetFilterCount > 0) Badge { Text("$sheetFilterCount") } }) {
                        Icon(painterResource(Res.drawable.tune), stringResource(Res.string.filter))
                    }
                }
            }
        }
    }
}

@Composable
private fun KindSwitch(selected: PlaceKind, onSelect: (PlaceKind) -> Unit) =
    ConnectedButtons(PlaceKind.entries, selected, { it.switchLabel }, onSelect)

@Composable
private fun QuickFilters(
    filter: PlaceFilter,
    hasNewPlaces: Boolean,
    categories: List<PlaceCategory>,
    onFilterChanged: (PlaceFilter) -> Unit,
) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Chip(
            label = stringResource(Res.string.filter_favorites),
            selected = filter.favoritesOnly,
            onClick = { onFilterChanged(filter.copy(favoritesOnly = !filter.favoritesOnly)) },
            icon = {
                Icon(painterResource(Res.drawable.favorite), null, Modifier.size(FilterChipDefaults.IconSize))
            },
        )
        Chip(
            label = stringResource(Res.string.filter_open_now),
            selected = filter.openNow,
            onClick = { onFilterChanged(filter.copy(openNow = !filter.openNow)) },
        )
        // Stays visible while it is on, so the user can turn it off.
        if (hasNewPlaces || filter.newOnly) {
            Chip(
                label = stringResource(Res.string.place_new),
                selected = filter.newOnly,
                onClick = { onFilterChanged(filter.copy(newOnly = !filter.newOnly)) },
            )
        }
        ToggleChips(categories, filter.categories, { it.label }) { onFilterChanged(filter.copy(categories = it)) }
    }
}

@Composable
internal fun Chip(label: String, selected: Boolean, onClick: () -> Unit, icon: @Composable (() -> Unit)? = null) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = icon,
        colors = FilterChipDefaults.filterChipColors(containerColor = MaterialTheme.colorScheme.raised),
    )
}

/** One chip for each of the [options]. Any number of them can be selected. */
@Composable
internal fun <T> ToggleChips(
    options: List<T>,
    selected: Set<T>,
    label: (T) -> StringResource,
    onChanged: (Set<T>) -> Unit,
) {
    options.forEach { option ->
        Chip(stringResource(label(option)), option in selected, onClick = { onChanged(selected.toggle(option)) })
    }
}

private val PlaceKind.switchLabel
    get() = when (this) {
        PlaceKind.Restaurant -> Res.string.switch_restaurants
        PlaceKind.Shop -> Res.string.switch_shops
    }
