package org.berlinvegan.app.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import org.berlinvegan.app.DetailScaffold
import org.berlinvegan.app.LoadFailedCard
import org.berlinvegan.app.LoadingCircle
import org.berlinvegan.app.PagePadding
import org.berlinvegan.app.ScreenPadding
import org.berlinvegan.app.WEBSITE
import org.berlinvegan.app.articles.ArticleBlock
import org.berlinvegan.app.articles.ArticlesViewModel
import org.berlinvegan.app.articles.Block
import org.berlinvegan.app.articles.Content
import org.berlinvegan.app.articles.contentState
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.description
import org.berlinvegan.app.resources.link_imprint
import org.berlinvegan.app.resources.link_privacy
import org.berlinvegan.app.resources.page_load_failed
import org.berlinvegan.app.resources.policy
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The pages of the website that the app shows itself, with their [id] in WordPress. */
internal enum class WebsitePage(val id: Int, val icon: DrawableResource, val label: StringResource, val url: String) {
    Privacy(10799, Res.drawable.policy, Res.string.link_privacy, "$WEBSITE/kontakt/datenschutz/"),
    Imprint(11485, Res.drawable.description, Res.string.link_imprint, "$WEBSITE/impressum/"),
}

/** Shows the current text of the [page]. Without a connection it names the address of the website. */
@Composable
internal fun WebsitePageScreen(page: WebsitePage, viewModel: ArticlesViewModel, onBack: () -> Unit) {
    val title = stringResource(page.label)
    val listState = rememberLazyListState()
    DetailScaffold(title, onBack, listState) { padding, _ ->
        var attempt by remember { mutableIntStateOf(0) }
        val content by contentState(page, attempt, mainPhoto = null) { viewModel.contentOfPage(page.id) }
        when (val current = content) {
            Content.Loading -> LoadingCircle(Modifier.padding(padding))
            Content.Failed -> Column(Modifier.padding(padding).padding(PagePadding)) {
                LoadFailedCard(Res.string.page_load_failed, onRetry = { attempt++ })
                val links = LocalUriHandler.current
                TextButton(onClick = { links.openUri(page.url) }) { Text(page.url.removePrefix("https://")) }
            }
            is Content.Loaded -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = padding + PaddingValues(bottom = ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // The bar already shows the title.
                val blocks = current.article.blocks
                    .dropWhile { it is ArticleBlock.Heading && it.text.plainText == title }
                items(blocks) { Block(it, showPhoto = { _, _ -> }) }
            }
        }
    }
}
