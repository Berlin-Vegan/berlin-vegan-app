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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.berlinvegan.app.MessageCard
import org.berlinvegan.app.raised
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.clear_search
import org.berlinvegan.app.resources.close
import org.berlinvegan.app.resources.favorite
import org.berlinvegan.app.resources.filter
import org.berlinvegan.app.resources.filter_favorites
import org.berlinvegan.app.resources.filter_open_now
import org.berlinvegan.app.resources.no_favorites
import org.berlinvegan.app.resources.no_results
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

/** Search, switch and filters. The map and the list show the same header and the same places. */
@Composable
internal fun SearchHeader(
    viewModel: PlacesViewModel,
    state: PlacesUiState,
    resultCount: Int,
    onSearch: () -> Unit,
) {
    var isFilterSheetOpen by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val searchField = @Composable { fieldModifier: Modifier ->
            SearchField(
                query = viewModel.query,
                onQueryChanged = viewModel::onQueryChanged,
                onSearch = onSearch,
                sheetFilterCount = state.filter.veganStatuses.size + state.filter.features.size,
                onOpenFilters = { isFilterSheetOpen = true },
                modifier = fieldModifier,
            )
        }
        BoxWithConstraints(Modifier.padding(horizontal = 16.dp)) {
            if (maxWidth < WideLayout) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    searchField(Modifier)
                    KindSwitch(state.kind, viewModel::onKindSelected)
                }
            } else {
                // A tablet has enough width for both.
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    searchField(Modifier.weight(1f))
                    KindSwitch(state.kind, viewModel::onKindSelected, Modifier.weight(1f))
                }
            }
        }
        QuickFilters(state.filter, state.categories, viewModel::onFilterChanged)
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
    onSearch: () -> Unit,
    sheetFilterCount: Int,
    onOpenFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    Surface(modifier.fillMaxWidth(), CircleShape, MaterialTheme.colorScheme.raised, shadowElevation = 2.dp) {
        TextField(
            value = query,
            onValueChange = onQueryChanged,
            placeholder = {
                Text(stringResource(Res.string.search_hint), maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            leadingIcon = { Icon(painterResource(Res.drawable.search), contentDescription = null) },
            trailingIcon = {
                Row {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChanged("") }) {
                            Icon(painterResource(Res.drawable.close), stringResource(Res.string.clear_search))
                        }
                    }
                    IconButton(onClick = onOpenFilters) {
                        BadgedBox(badge = { if (sheetFilterCount > 0) Badge { Text("$sheetFilterCount") } }) {
                            Icon(painterResource(Res.drawable.tune), stringResource(Res.string.filter))
                        }
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    focusManager.clearFocus()
                    onSearch()
                },
            ),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
        )
    }
}

@Composable
private fun KindSwitch(selected: PlaceKind, onSelect: (PlaceKind) -> Unit, modifier: Modifier = Modifier) {
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        PlaceKind.entries.forEachIndexed { index, kind ->
            SegmentedButton(
                selected = kind == selected,
                onClick = { onSelect(kind) },
                shape = SegmentedButtonDefaults.itemShape(index, PlaceKind.entries.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    inactiveContainerColor = MaterialTheme.colorScheme.raised,
                ),
            ) {
                Text(stringResource(kind.switchLabel))
            }
        }
    }
}

@Composable
private fun QuickFilters(
    filter: PlaceFilter,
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
