package org.berlinvegan.app.articles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import org.berlinvegan.app.DetailScaffold
import org.berlinvegan.app.LoadFailedCard
import org.berlinvegan.app.LoadingCircle
import org.berlinvegan.app.MainPhoto
import org.berlinvegan.app.MissingContent
import org.berlinvegan.app.Photo
import org.berlinvegan.app.PhotoCaption
import org.berlinvegan.app.PhotoImage
import org.berlinvegan.app.PhotoRow
import org.berlinvegan.app.ScreenPadding
import org.berlinvegan.app.SidePadding
import org.berlinvegan.app.TooltipIconButton
import org.berlinvegan.app.dateText
import org.berlinvegan.app.linkStyles
import org.berlinvegan.app.rememberPhotoViewer
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.action_share
import org.berlinvegan.app.resources.article_load_failed
import org.berlinvegan.app.resources.article_video
import org.berlinvegan.app.resources.photo_description
import org.berlinvegan.app.resources.share
import org.jetbrains.compose.resources.stringResource

internal sealed interface Content {
    data object Loading : Content
    data object Failed : Content
    data class Loaded(val article: ArticleContent) : Content
}

/** Shows one article. */
@Composable
fun ArticleScreen(
    viewModel: ArticlesViewModel,
    articleId: Int,
    today: LocalDate,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val article = state.articles.find { it.id == articleId }
    val listState = rememberLazyListState()
    // The title is in the page itself, because many are too long for the bar.
    DetailScaffold(
        title = "",
        onBack = onBack,
        scrollState = listState,
        actions = {
            if (article != null) {
                rememberShareArticle()?.let { share ->
                    TooltipIconButton(Res.drawable.share, Res.string.action_share, onClick = { share(article) })
                }
            }
        },
    ) { padding, _ ->
        if (article != null) {
            LoadedArticle(viewModel, article, today, listState, padding)
        } else {
            MissingContent(
                loadState = state.loadState,
                message = Res.string.article_load_failed,
                onRetry = viewModel::load,
                onBack = onBack,
                modifier = Modifier.padding(padding),
            )
        }
    }
}

@Composable
private fun LoadedArticle(
    viewModel: ArticlesViewModel,
    article: Article,
    today: LocalDate,
    listState: LazyListState,
    contentPadding: PaddingValues,
) {
    var attempt by remember { mutableIntStateOf(0) }
    val content by contentState(article, attempt, article.mainPhoto) { viewModel.contentOf(article) }
    val loaded = (content as? Content.Loaded)?.article
    val mainPhoto = if (loaded == null) article.mainPhoto else loaded.mainPhoto
    val showPhoto = rememberPhotoViewer(loaded?.photos ?: listOfNotNull(mainPhoto))
    // The scroll position can only be restored when the text is there.
    val listStateWhileLoading = remember { LazyListState() }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = if (loaded != null) listState else listStateWhileLoading,
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding(),
            bottom = contentPadding.calculateBottomPadding() + ScreenPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(
                Modifier.padding(horizontal = SidePadding),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                mainPhoto?.let {
                    MainPhoto(it, article.id, count = 1, showPhoto, Modifier.padding(bottom = 8.dp))
                }
                Text(article.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
                ArticleInfo(listOfNotNull(dateText(article.date, today), article.author).joinToString(" · "))
            }
        }
        when (val current = content) {
            Content.Loading -> item { LoadingCircle(Modifier.padding(32.dp)) }
            Content.Failed -> item {
                LoadFailedCard(
                    message = Res.string.article_load_failed,
                    onRetry = { attempt++ },
                    modifier = Modifier.padding(horizontal = SidePadding),
                )
            }
            is Content.Loaded -> items(current.article.blocks) { Block(it, showPhoto) }
        }
    }
}

/** The text that [load] returns as HTML. Another [key] or [attempt] loads it again. */
@Composable
internal fun contentState(key: Any, attempt: Int, mainPhoto: Photo?, load: suspend () -> String?): State<Content> {
    return produceState<Content>(Content.Loading, key, attempt) {
        value = Content.Loading
        val html = load()
        value = if (html == null) Content.Failed
        else Content.Loaded(withContext(Dispatchers.Default) { articleContent(html, mainPhoto) })
    }
}

/** The same shape for all, so the title is always at the same position. */
private val Article.mainPhoto: Photo?
    get() = image?.let { Photo(it.url, width = 16, height = 9, largeUrl = it.largeUrl) }

@Composable
private fun SinglePhoto(photo: Photo, modifier: Modifier, onClick: (Photo, Rect) -> Unit) {
    Column(modifier) {
        PhotoImage(
            photo = photo,
            contentDescription = stringResource(Res.string.photo_description, 1, 1),
            modifier = Modifier.fillMaxWidth().aspectRatio(photo.aspectRatio),
            onClick = { area -> onClick(photo, area) },
        )
        PhotoCaption(photo)
    }
}

@Composable
private fun annotated(text: FormattedText): AnnotatedString {
    val linkStyles = linkStyles()
    return remember(text, linkStyles) { text.toAnnotatedString(linkStyles) }
}

@Composable
internal fun Block(block: ArticleBlock, showPhoto: (Photo, Rect) -> Unit) {
    val modifier = Modifier.padding(horizontal = SidePadding)
    val typography = MaterialTheme.typography
    when (block) {
        is ArticleBlock.Heading ->
            Text(annotated(block.text), modifier.semantics { heading() }, style = typography.titleLarge)
        is ArticleBlock.Paragraph -> Text(annotated(block.text), modifier, style = typography.bodyLarge)
        is ArticleBlock.Quote ->
            Text(
                text = annotated(block.text),
                modifier = modifier.padding(start = 16.dp),
                fontStyle = FontStyle.Italic,
                style = typography.bodyLarge,
            )
        is ArticleBlock.ListItem -> Row(modifier) {
            Text(block.marker, Modifier.widthIn(min = 24.dp), style = typography.bodyLarge)
            Text(annotated(block.text), style = typography.bodyLarge)
        }
        is ArticleBlock.Images -> {
            val photo = block.photos.singleOrNull()
            if (photo == null) {
                PhotoRow(block.photos, PaddingValues(horizontal = SidePadding), showPhoto)
            } else {
                SinglePhoto(photo, modifier, showPhoto)
            }
        }
        is ArticleBlock.Video -> {
            val uriHandler = LocalUriHandler.current
            OutlinedButton(onClick = { uriHandler.openUri(block.url) }, modifier) {
                val label = stringResource(Res.string.article_video)
                Text(if (block.title.isBlank()) label else "$label: ${block.title}")
            }
        }
    }
}
