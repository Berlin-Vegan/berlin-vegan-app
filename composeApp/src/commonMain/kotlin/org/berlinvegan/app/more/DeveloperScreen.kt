package org.berlinvegan.app.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import org.berlinvegan.app.ConnectedButtons
import org.berlinvegan.app.DetailScaffold
import org.berlinvegan.app.PagePadding
import org.berlinvegan.app.home.HomeTitle
import org.berlinvegan.app.raised
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.animation
import org.berlinvegan.app.resources.developer
import org.berlinvegan.app.resources.developer_date
import org.berlinvegan.app.resources.developer_date_today
import org.berlinvegan.app.resources.developer_date_world_vegan_day
import org.berlinvegan.app.resources.developer_design
import org.berlinvegan.app.resources.developer_language
import org.berlinvegan.app.resources.developer_text
import org.berlinvegan.app.resources.developer_time_of_day
import org.berlinvegan.app.resources.developer_title
import org.berlinvegan.app.resources.eco
import org.berlinvegan.app.resources.event
import org.berlinvegan.app.resources.home
import org.berlinvegan.app.resources.palette
import org.berlinvegan.app.resources.smartphone
import org.berlinvegan.app.resources.today
import org.berlinvegan.app.resources.translate
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private const val SETTING_COUNT = 5

/** More buttons do not fit next to the title. */
private const val MAX_CHOICES_IN_LINE = 3
private val ChoiceWidth = 48.dp

@Composable
internal fun DeveloperScreen(options: DeveloperOptions, onBack: () -> Unit) {
    val scrollState = rememberScrollState()
    DetailScaffold(stringResource(Res.string.developer), onBack, scrollState) { padding, _ ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(scrollState).padding(PagePadding),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                Setting(
                    index = 0,
                    icon = Res.drawable.translate,
                    title = Res.string.developer_language,
                    choices = Language.entries.map {
                        if (it.code == null) iconChoice(it, it.label, Res.drawable.smartphone)
                        else textChoice(it, it.label, it.code.uppercase())
                    },
                    selected = options.language,
                    onSelect = { options.language = it },
                )
                Setting(
                    index = 1,
                    icon = Res.drawable.event,
                    title = Res.string.developer_date,
                    choices = listOf(
                        iconChoice(false, Res.string.developer_date_today, Res.drawable.today),
                        iconChoice(true, Res.string.developer_date_world_vegan_day, Res.drawable.eco),
                    ),
                    selected = options.isWorldVeganDay,
                    onSelect = { options.isWorldVeganDay = it },
                )
                Setting(
                    index = 2,
                    icon = Res.drawable.animation,
                    title = Res.string.developer_time_of_day,
                    choices = TimeOfDay.entries.map { iconChoice(it, it.label, it.icon) },
                    selected = options.timeOfDay,
                    onSelect = { options.timeOfDay = it },
                )
                Setting(
                    index = 3,
                    icon = Res.drawable.palette,
                    title = Res.string.developer_design,
                    choices = Design.entries.map { iconChoice(it, it.label, it.icon) },
                    selected = options.design,
                    onSelect = { options.design = it },
                )
                Setting(
                    index = 4,
                    icon = Res.drawable.home,
                    title = Res.string.developer_title,
                    choices = HomeTitleStyle.entries.map { textChoice(it, it.label, "${it.ordinal + 1}") },
                    selected = options.homeTitle,
                    onSelect = { options.homeTitle = it },
                    preview = { HomeTitlePreview(options.homeTitle) },
                )
            }
            Text(
                text = stringResource(Res.string.developer_text),
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/** The button shows only the [symbol], which gets the text of the [label] for screen readers. */
private class Choice<T>(val value: T, val label: StringResource, val symbol: @Composable (label: String) -> Unit)

private fun <T> iconChoice(value: T, label: StringResource, icon: DrawableResource) =
    Choice(value, label) { Icon(painterResource(icon), contentDescription = it, Modifier.size(20.dp)) }

private fun <T> textChoice(value: T, label: StringResource, text: String) =
    Choice(value, label) { Text(text, Modifier.clearAndSetSemantics { contentDescription = it }) }

/** One row with small buttons. The name of the selected choice is below the [title], so the buttons need no text. */
@Composable
private fun <T> Setting(
    index: Int,
    icon: DrawableResource,
    title: StringResource,
    choices: List<Choice<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    preview: @Composable () -> Unit = {},
) {
    val current = choices.first { it.value == selected }
    val isInLine = choices.size <= MAX_CHOICES_IN_LINE
    val buttons = @Composable {
        ConnectedButtons(
            options = choices,
            selected = current,
            onSelect = { onSelect(it.value) },
            modifier = Modifier.width(ChoiceWidth * choices.size),
            isCompact = true,
        ) { it.symbol(stringResource(it.label)) }
    }
    ListItem(
        modifier = Modifier.clip(ListItemDefaults.segmentedShapes(index, SETTING_COUNT).shape),
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(current.label))
                if (!isInLine) buttons()
                preview()
            }
        },
        leadingContent = {
            Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        trailingContent = buttons.takeIf { isInLine },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.raised),
    ) { Text(stringResource(title)) }
}

/** Looks like the title bar of the start screen. */
@Composable
private fun HomeTitlePreview(style: HomeTitleStyle) {
    Box(
        // The label above already says it for screen readers.
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
        contentAlignment = if (style.isCentered) Alignment.Center else Alignment.CenterStart,
    ) {
        val textStyle = MaterialTheme.typography.titleLarge.copy(color = MaterialTheme.colorScheme.onSurface)
        ProvideTextStyle(textStyle) { HomeTitle(style) }
    }
}
