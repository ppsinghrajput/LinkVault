package com.linkvault.ai.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.linkvault.ai.data.local.BookmarkEntity
import com.linkvault.ai.data.local.ContentTypes
import com.linkvault.ai.data.repository.BookmarkRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeFilter(
    val label: String,
    val category: String = "",
    val contentType: String = "",
    val domain: String = "",
    val favoritesOnly: Boolean = false
)

val HOME_FILTERS = listOf(
    HomeFilter("All"),
    HomeFilter("Favorites", favoritesOnly = true),
    HomeFilter("AI Tools", category = "AI Tools"),
    HomeFilter("Videos", contentType = ContentTypes.VIDEO),
    HomeFilter("Articles", contentType = ContentTypes.ARTICLE),
    HomeFilter("Websites", contentType = ContentTypes.WEBSITE),
    HomeFilter("PDFs", contentType = ContentTypes.PDF),
    HomeFilter("GitHub", domain = "github.com"),
    HomeFilter("Instagram", domain = "instagram.com"),
    HomeFilter("YouTube", domain = "youtube.com"),
    HomeFilter("News", category = "News"),
    HomeFilter("WordPress", category = "WordPress"),
    HomeFilter("SEO", category = "SEO"),
    HomeFilter("Coding", category = "Coding"),
    HomeFilter("Social Media", category = "Social Media"),
    HomeFilter("Documentation", category = "Documentation")
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: BookmarkRepository
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _filter = MutableStateFlow(HOME_FILTERS.first())
    val filter: StateFlow<HomeFilter> = _filter.asStateFlow()

    val bookmarks: StateFlow<List<BookmarkEntity>> =
        combine(_query.debounce(150), _filter) { q, f -> q.trim() to f }
            .flatMapLatest { (q, f) ->
                repository.observeBookmarks(q, f.category, f.favoritesOnly, f.contentType, f.domain)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onQueryChange(value: String) { _query.value = value }
    fun onFilterSelect(value: HomeFilter) { _filter.value = value }

    fun toggleFavorite(bookmark: BookmarkEntity) {
        viewModelScope.launch { repository.setFavorite(bookmark.id, !bookmark.isFavorite) }
    }
}
