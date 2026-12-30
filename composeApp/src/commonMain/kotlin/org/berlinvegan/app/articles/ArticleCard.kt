package org.berlinvegan.app.articles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import org.berlinvegan.app.CardPhotoShape
import org.berlinvegan.app.PlaceholderBox
import org.berlinvegan.app.PlaceholderCard
import org.berlinvegan.app.PlaceholderLine
import org.berlinvegan.app.RaisedCard
import org.berlinvegan.app.SmallImageShape
import org.berlinvegan.app.SmallImageSize
import org.berlinvegan.app.WebImage
import org.berlinvegan.app.dateText
import org.berlinvegan.app.movingPhoto

private val LargeImageHeight = 180.dp

/** With the image above the text if it [isLarge], otherwise next to it. */
@Composable
internal fun ArticleCard(article: Article, today: LocalDate, isLarge: Boolean, onOpen: (Int) -> Unit) {
    RaisedCard(onClick = { onOpen(article.id) }) {
        if (isLarge) {
            ArticleImage(article, Modifier.fillMaxWidth().height(LargeImageHeight), CardPhotoShape)
            ArticleSummary(article, today, Modifier.padding(16.dp))
        } else {
            Row(
                Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ArticleImage(article, Modifier.size(SmallImageSize).clip(SmallImageShape), SmallImageShape)
                ArticleSummary(article, today, Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun ArticlePlaceholder(isLarge: Boolean) = PlaceholderCard {
    if (isLarge) {
        PlaceholderBox(Modifier.fillMaxWidth().height(LargeImageHeight))
        SummaryPlaceholder(Modifier.padding(16.dp))
    } else {
        Row(
            Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlaceholderBox(Modifier.size(SmallImageSize).clip(SmallImageShape))
            SummaryPlaceholder(Modifier.weight(1f))
        }
    }
}

@Composable
private fun SummaryPlaceholder(modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        PlaceholderLine(MaterialTheme.typography.bodyMedium, width = 0.3f)
        PlaceholderLine(MaterialTheme.typography.titleMedium, width = 0.8f)
    }
}

@Composable
private fun ArticleImage(article: Article, modifier: Modifier, cardShape: RoundedCornerShape) {
    article.image?.let {
        WebImage(it.url, contentDescription = null, modifier.movingPhoto(article.id, cardShape))
    }
}

@Composable
private fun ArticleSummary(article: Article, today: LocalDate, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ArticleInfo(dateText(article.date, today))
        Text(
            text = article.title,
            style = MaterialTheme.typography.titleMedium,
            // With very large text, three lines are too short for many titles.
            maxLines = if (LocalDensity.current.fontScale > 1.5f) Int.MAX_VALUE else 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun ArticleInfo(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.primary,
    )
}
