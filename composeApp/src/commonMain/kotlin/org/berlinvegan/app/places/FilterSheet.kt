package org.berlinvegan.app.places

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.filter
import org.berlinvegan.app.resources.filter_offer
import org.berlinvegan.app.resources.reset
import org.berlinvegan.app.resources.show_places
import org.berlinvegan.app.simplified
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The filters that are used less often than the ones in the header. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FilterSheet(
    state: PlacesUiState,
    resultCount: Int,
    onFilterChanged: (PlaceFilter) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val scope = rememberCoroutineScope()
    val filter = state.filter

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(Res.string.filter),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
            // All restaurants are fully vegan, so only shops have a choice here.
            if (state.veganStatuses.size > 1) {
                Column {
                    Text(
                        text = stringResource(Res.string.filter_offer),
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleSmall,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ToggleChips(state.veganStatuses, filter.veganStatuses, { it.label }) {
                            onFilterChanged(filter.copy(veganStatuses = it))
                        }
                    }
                }
            }
            val names = state.features.associateWith { stringResource(it.label).simplified() }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ToggleChips(state.features.sortedBy { names[it] }, filter.features, { it.label }) {
                    onFilterChanged(filter.copy(features = it))
                }
            }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                TextButton(onClick = { onFilterChanged(filter.withoutSheet()) }, enabled = filter.sheetCount > 0) {
                    Text(stringResource(Res.string.reset))
                }
                Button(onClick = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }) {
                    RollingCount(pluralStringResource(Res.plurals.show_places, resultCount, resultCount), resultCount)
                }
            }
        }
    }
}
