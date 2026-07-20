package com.linkvault.ai.ui.collections

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.linkvault.ai.data.local.BookmarkEntity
import com.linkvault.ai.data.local.CollectionEntity
import com.linkvault.ai.data.local.CollectionWithCount
import com.linkvault.ai.data.repository.BookmarkRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CollectionsViewModel @Inject constructor(
    private val repository: BookmarkRepository
) : ViewModel() {

    val collections: StateFlow<List<CollectionWithCount>> = repository.observeCollections()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun create(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.createCollection(name) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.deleteCollection(id) }
    }
}

@HiltViewModel
class CollectionDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: BookmarkRepository
) : ViewModel() {

    private val collectionId: Long = checkNotNull(savedStateHandle["id"])

    val collection: StateFlow<CollectionEntity?> = repository.observeCollection(collectionId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarksInCollection(collectionId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun toggleFavorite(bookmark: BookmarkEntity) {
        viewModelScope.launch { repository.setFavorite(bookmark.id, !bookmark.isFavorite) }
    }
}
