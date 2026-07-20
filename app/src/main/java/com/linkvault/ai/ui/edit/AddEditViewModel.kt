package com.linkvault.ai.ui.edit

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.linkvault.ai.data.repository.BookmarkRepository
import com.linkvault.ai.data.repository.SaveResult
import com.linkvault.ai.domain.Categories
import com.linkvault.ai.work.MetadataWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AddEditForm(
    val url: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = Categories.PERSONAL,
    val tags: String = "",
    val notes: String = ""
)

@HiltViewModel
class AddEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: BookmarkRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val existingId: Long = savedStateHandle["id"] ?: -1L
    val isEditing: Boolean get() = existingId > 0

    private val _form = MutableStateFlow(AddEditForm())
    val form: StateFlow<AddEditForm> = _form.asStateFlow()

    init {
        if (isEditing) {
            viewModelScope.launch {
                val bookmark = repository.observeBookmark(existingId).first() ?: return@launch
                _form.value = AddEditForm(
                    url = bookmark.url,
                    title = bookmark.title,
                    description = bookmark.description.orEmpty(),
                    category = bookmark.category,
                    tags = bookmark.tags.joinToString(", "),
                    notes = bookmark.notes
                )
            }
        }
    }

    fun update(transform: AddEditForm.() -> AddEditForm) {
        _form.value = _form.value.transform()
    }

    fun save(onSaved: (SaveResult) -> Unit) {
        val f = _form.value
        viewModelScope.launch {
            val result = repository.saveManual(
                existingId = if (isEditing) existingId else null,
                rawUrl = f.url,
                title = f.title.trim(),
                description = f.description.trim(),
                category = f.category.trim(),
                tags = f.tags.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                notes = f.notes.trim()
            )
            // Fetch metadata in the background for brand-new links
            if (!isEditing && !result.wasDuplicate && result.id > 0) {
                MetadataWorker.enqueue(context, result.id)
            }
            onSaved(result)
        }
    }
}
