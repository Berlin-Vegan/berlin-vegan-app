package org.berlinvegan.app.events

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import org.berlinvegan.app.Photo
import org.berlinvegan.app.RaisedCard
import org.berlinvegan.app.SmallImageShape
import org.berlinvegan.app.SmallLabel
import org.berlinvegan.app.WEBSITE
import org.berlinvegan.app.WebImage
import org.berlinvegan.app.movingPhoto
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.stammtisch_label
import org.berlinvegan.app.resources.stammtisch_text
import org.jetbrains.compose.resources.stringResource

internal const val STAMMTISCH_PAGE = "$WEBSITE/aktivitaeten/berlin-vegan-stammtisch/"

/** From the page about the Stammtisch on the website. The card and the page of the event use the same size. */
internal val StammtischPhoto = Photo(
    url = "$WEBSITE/wp-content/uploads/2014/03/Berlin-Vegan-Stammtisch-2017-768x1024.jpg",
    width = 768,
    height = 1024,
)

/** The regular meeting of Berlin-Vegan itself stands out from all other events. */
@Composable
internal fun StammtischCard(event: Event, today: LocalDate, onOpen: () -> Unit) {
    RaisedCard(onClick = onOpen) {
        Box(Modifier.fillMaxWidth().height(6.dp).background(MaterialTheme.colorScheme.primary))
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                WebImage(
                    url = StammtischPhoto.url,
                    contentDescription = null,
                    modifier = Modifier.size(96.dp).clip(SmallImageShape).movingPhoto(event.id, SmallImageShape),
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    StammtischLabel()
                    EventSummary(event, event.timeText(today))
                }
            }
            Text(stringResource(Res.string.stammtisch_text), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
internal fun StammtischLabel() =
    SmallLabel(stringResource(Res.string.stammtisch_label), color = MaterialTheme.colorScheme.primary)
