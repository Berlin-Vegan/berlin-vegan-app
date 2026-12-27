package org.berlinvegan.app.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.berlinvegan.app.DetailScaffold
import org.berlinvegan.app.PagePadding
import org.berlinvegan.app.Section
import org.berlinvegan.app.SegmentedSwitch
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.developer
import org.berlinvegan.app.resources.developer_date
import org.berlinvegan.app.resources.developer_date_text
import org.berlinvegan.app.resources.developer_date_today
import org.berlinvegan.app.resources.developer_date_world_vegan_day
import org.berlinvegan.app.resources.developer_design
import org.berlinvegan.app.resources.developer_design_text
import org.berlinvegan.app.resources.developer_time_of_day
import org.berlinvegan.app.resources.developer_time_of_day_text
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun DeveloperScreen(options: DeveloperOptions, onBack: () -> Unit) {
    val scrollState = rememberScrollState()
    DetailScaffold(stringResource(Res.string.developer), onBack, scrollState) { padding, _ ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(scrollState).padding(PagePadding),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Setting(
                title = Res.string.developer_date,
                text = Res.string.developer_date_text,
                options = listOf(false, true),
                selected = options.isWorldVeganDay,
                label = { if (it) Res.string.developer_date_world_vegan_day else Res.string.developer_date_today },
                onSelect = { options.isWorldVeganDay = it },
            )
            Setting(
                title = Res.string.developer_time_of_day,
                text = Res.string.developer_time_of_day_text,
                options = TimeOfDay.entries,
                selected = options.timeOfDay,
                label = { it.label },
                onSelect = { options.timeOfDay = it },
            )
            Setting(
                title = Res.string.developer_design,
                text = Res.string.developer_design_text,
                options = Design.entries,
                selected = options.design,
                label = { it.label },
                onSelect = { options.design = it },
            )
        }
    }
}

/** A switch with a [text] below it that says what it changes. */
@Composable
private fun <T> Setting(
    title: StringResource,
    text: StringResource,
    options: List<T>,
    selected: T,
    label: (T) -> StringResource,
    onSelect: (T) -> Unit,
) {
    Section(stringResource(title)) {
        SegmentedSwitch(options, selected, label, onSelect, Modifier.fillMaxWidth())
        Text(
            stringResource(text),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
