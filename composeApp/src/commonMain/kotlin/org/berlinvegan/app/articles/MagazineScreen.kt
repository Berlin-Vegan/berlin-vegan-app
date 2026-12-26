package org.berlinvegan.app.articles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.berlinvegan.app.BottomBar
import org.berlinvegan.app.Hint
import org.berlinvegan.app.LoadFailedCard
import org.berlinvegan.app.LoadState
import org.berlinvegan.app.ScreenPadding
import org.berlinvegan.app.Section
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.articles_load_failed
import org.berlinvegan.app.resources.stored_data
import org.berlinvegan.app.resources.tab_magazine
import org.jetbrains.compose.resources.stringResource

/** All articles and reviews, the newest first. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MagazineScreen(
    viewModel: ArticlesViewModel,
    today: LocalDate,
    onOpenArticle: (Int) -> Unit,
    onOpenSection: (Section) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.load() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showTop: () -> Unit = { scope.launch { listState.animateScrollToItem(0) } }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(Res.string.tab_magazine)) }) },
        bottomBar = { BottomBar(Section.Magazine, onOpenSection, onSelectAgain = showTop) },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            // Not part of the list, where it would appear above the visible part.
            if (state.loadState == LoadState.Failed && state.articles.isNotEmpty()) {
                Hint(stringResource(Res.string.stored_data), Modifier.padding(horizontal = ScreenPadding))
            }
            PullToRefreshBox(
                isRefreshing = state.loadState == LoadState.Loading,
                onRefresh = { viewModel.load(force = true) },
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = listState,
                    contentPadding = PaddingValues(ScreenPadding),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (state.loadState == LoadState.Failed && state.articles.isEmpty()) {
                        item(key = "problem") {
                            LoadFailedCard(Res.string.articles_load_failed, viewModel::load)
                        }
                    }
                    itemsIndexed(state.articles, key = { _, article -> article.id }) { index, article ->
                        ArticleCard(article, today, isLarge = index == 0, onOpenArticle)
                    }
                }
            }
        }
    }
}
