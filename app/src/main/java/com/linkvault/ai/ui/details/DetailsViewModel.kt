package com.linkvault.ai.ui.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.linkvault.ai.data.local.BookmarkEntity
import com.linkvault.ai.data.local.CollectionWithCount
import com.linkvault.ai.data.repository.BookmarkRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: BookmarkRepository
) : ViewModel() {

    private val bookmarkId: Long = checkNotNull(savedStateHandle["id"])

    val bookmark: StateFlow<BookmarkEntity?> = repository.observeBookmark(bookmarkId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val collections: StateFlow<List<CollectionWithCount>> = repository.observeCollections()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val memberCollectionIds: StateFlow<List<Long>> = repository.collectionIdsFor(bookmarkId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun toggleFavorite() {
        val current = bookmark.value ?: return
        viewModelScope.launch { repository.setFavorite(current.id, !current.isFavorite) }
    }

    fun saveNotes(notes: String) {
        viewModelScope.launch { repository.saveNotes(bookmarkId, notes) }
    }

    fun recordVisit() {
        viewModelScope.launch { repository.recordVisit(bookmarkId) }
    }

    fun toggleCollection(collectionId: Long, add: Boolean) {
        viewModelScope.launch { repository.toggleInCollection(bookmarkId, collectionId, add) }
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.delete(bookmarkId)
            onDeleted()
        }
    }
}
