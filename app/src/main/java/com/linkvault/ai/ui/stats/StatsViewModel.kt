package com.linkvault.ai.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.linkvault.ai.data.local.BookmarkDao
import com.linkvault.ai.data.local.ContentTypes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.concurrent.TimeUnit
import javax.inject.Inject

data class StatsUi(
    val total: Int = 0,
    val favorites: Int = 0,
    val aiTools: Int = 0,
    val videos: Int = 0,
    val articles: Int = 0,
    val savedThisWeek: Int = 0,
    val savedThisMonth: Int = 0,
    val mostVisitedTitle: String? = null,
    val mostVisitedCount: Int? = null,
    val topDomains: List<Pair<String, Int>> = emptyList()
)

@HiltViewModel
class StatsViewModel @Inject constructor(
    bookmarkDao: BookmarkDao
) : ViewModel() {

    private val weekAgo = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(7)
    private val monthAgo = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(30)

    private val counts = combine(
        bookmarkDao.totalCount(),
        bookmarkDao.favoriteCount(),
        bookmarkDao.countByCategory("AI Tools"),
        bookmarkDao.countByType(ContentTypes.VIDEO),
        bookmarkDao.countByType(ContentTypes.ARTICLE)
    ) { total, favorites, ai, videos, articles ->
        StatsUi(total = total, favorites = favorites, aiTools = ai, videos = videos, articles = articles)
    }

    private val extras = combine(
        bookmarkDao.countSince(weekAgo),
        bookmarkDao.countSince(monthAgo),
        bookmarkDao.topDomains(),
        bookmarkDao.mostVisited()
    ) { week, month, topDomains, mostVisited ->
        Triple(week to month, topDomains, mostVisited)
    }

    val stats: StateFlow<StatsUi> = combine(counts, extras) { base, (weekMonth, top, most) ->
        base.copy(
            savedThisWeek = weekMonth.first,
            savedThisMonth = weekMonth.second,
            topDomains = top.map { it.domain to it.count },
            mostVisitedTitle = most?.title,
            mostVisitedCount = most?.visitCount
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUi())
}
