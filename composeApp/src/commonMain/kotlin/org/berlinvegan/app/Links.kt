package org.berlinvegan.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.UriHandler
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.add_location_alt
import org.berlinvegan.app.resources.contact_page
import org.berlinvegan.app.resources.donate
import org.berlinvegan.app.resources.edit_calendar
import org.berlinvegan.app.resources.feedback
import org.berlinvegan.app.resources.group_add
import org.berlinvegan.app.resources.link_city_map
import org.berlinvegan.app.resources.link_contact
import org.berlinvegan.app.resources.link_feedback
import org.berlinvegan.app.resources.link_google_maps
import org.berlinvegan.app.resources.link_join_team
import org.berlinvegan.app.resources.link_report_event
import org.berlinvegan.app.resources.link_report_place
import org.berlinvegan.app.resources.mail
import org.berlinvegan.app.resources.map
import org.berlinvegan.app.resources.opens_email_app
import org.berlinvegan.app.resources.pin_drop
import org.berlinvegan.app.resources.volunteer_activism
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

internal const val WEBSITE = "https://www.berlin-vegan.de"

/** Pages of the website and email addresses that it names for this purpose. */
internal enum class Link(
    val icon: DrawableResource,
    val label: StringResource,
    val url: String,
) {
    CityMap(Res.drawable.map, Res.string.link_city_map, "$WEBSITE/essen-und-trinken/berlin-vegan-stadtplan/"),
    GoogleMaps(Res.drawable.pin_drop, Res.string.link_google_maps, "$WEBSITE/berlin-vegan-liste-fuer-google-maps/"),
    ReportPlace(
        Res.drawable.add_location_alt,
        Res.string.link_report_place,
        "https://data.berlin-vegan.de/gastro-submit/",
    ),
    ReportEvent(Res.drawable.edit_calendar, Res.string.link_report_event, "mailto:termine@berlin-vegan.de"),
    JoinTeam(Res.drawable.group_add, Res.string.link_join_team, "$WEBSITE/team/mitmachen/"),
    Donate(Res.drawable.volunteer_activism, Res.string.donate, "$WEBSITE/team/spenden-an-berlin-vegan/"),
    Contact(Res.drawable.contact_page, Res.string.link_contact, "$WEBSITE/team/kontakt/"),
    Feedback(Res.drawable.feedback, Res.string.link_feedback, "mailto:bvapp@berlin-vegan.de"),
}

internal fun UriHandler.open(link: Link) = openUri(link.url)

private val SafeSchemes = setOf("https", "http", "mailto", "tel", "geo")

/** Many people can write into the calendars. So a link must not reach into other apps, or open a file. */
internal fun isSafeLink(uri: String): Boolean = uri.substringBefore(':', "").lowercase() in SafeSchemes

/**
 * One row of a [LinkGroup], with an optional [text] below the label. An envelope at the end tells the user in advance
 * that the row opens the email app.
 */
internal class LinkItem(
    val icon: DrawableResource,
    val label: StringResource,
    val text: StringResource? = null,
    val opensEmailApp: Boolean = false,
    val onClick: () -> Unit,
)

internal fun UriHandler.item(link: Link) = item(link.icon, link.label, link.url)

/** A row that opens the [url]. */
internal fun UriHandler.item(icon: DrawableResource, label: StringResource, url: String, text: StringResource? = null) =
    LinkItem(icon, label, text, opensEmailApp = url.startsWith("mailto:")) { openUri(url) }

@Composable
internal fun LinkGroup(vararg items: LinkItem) = LinkGroup(items.asList())

/** Rows that look like one block, see [SegmentedRow]. */
@Composable
internal fun LinkGroup(items: List<LinkItem>) {
    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
        items.forEachIndexed { index, item ->
            SegmentedRow(
                index = index,
                count = items.size,
                onClick = item.onClick,
                supportingContent = item.text?.let { { Text(stringResource(it)) } },
                leadingContent = {
                    Icon(painterResource(item.icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                trailingContent = if (item.opensEmailApp) {
                    { Icon(painterResource(Res.drawable.mail), stringResource(Res.string.opens_email_app)) }
                } else {
                    null
                },
            ) { Text(stringResource(item.label)) }
        }
    }
}
