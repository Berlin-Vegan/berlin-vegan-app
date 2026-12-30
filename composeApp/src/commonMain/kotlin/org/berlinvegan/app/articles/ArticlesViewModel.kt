package org.berlinvegan.app.articles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.LocalDateTime
import org.berlinvegan.app.DailyLoader
import org.berlinvegan.app.LoadState
import org.berlinvegan.app.berlinTime
import org.berlinvegan.app.ignoringErrors

data class ArticlesUiState(
    /** All articles and reviews, the newest first. */
    val articles: List<Article> = emptyList(),
    val loadState: LoadState = LoadState.Loading,
    /** False until the stored data from the last download was read, if there is any. */
    val isRestored: Boolean = false,
) {
    /** What the blog and the start screen show. A review opens from its restaurant or from the search. */
    val blogArticles: List<Article> = articles.withoutReviews()
}

class ArticlesViewModel(
    private val repository: ArticlesRepository,
    now: () -> LocalDateTime = ::berlinTime,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ArticlesUiState())
    val uiState: StateFlow<ArticlesUiState> = _uiState.asStateFlow()

    private val loader =
        DailyLoader(viewModelScope, now, repository::storedArticles, repository::loadArticles) { articles, state ->
            _uiState.value = ArticlesUiState(articles, state, isRestored = true)
        }

    /** Downloads the list at most once a day, or if the user asks for it with [force]. */
    fun load(force: Boolean = false) = loader.load(force)

    /** The text as HTML, or null if it is not available. */
    suspend fun contentOf(article: Article): String? =
        ignoringErrors("Opening article ${article.id}") { repository.loadContent(article) }

    /** The text of a page of the website as HTML, or null if it is not available. */
    suspend fun contentOfPage(id: Int): String? = ignoringErrors("Opening page $id") { repository.loadPage(id) }
}
