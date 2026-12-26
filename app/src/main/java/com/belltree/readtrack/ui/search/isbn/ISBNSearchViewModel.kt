package com.belltree.readtrack.ui.search.isbn

import androidx.lifecycle.ViewModel
import com.belltree.readtrack.data.repository.BooksRemoteRepository
import com.belltree.readtrack.domain.model.BookItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

sealed interface IsbnSearchResult {
    data class Found(val book: BookItem) : IsbnSearchResult
    data object NotFound : IsbnSearchResult
    data object Failed : IsbnSearchResult
}

@HiltViewModel
class ISBNSearchViewModel @Inject constructor(
    private val repository: BooksRemoteRepository
) : ViewModel() {
    private val _isbn = MutableStateFlow("")
    val isbn: StateFlow<String> get() = _isbn

    fun setIsbn(isbn: String) {
        _isbn.value = isbn
    }

    suspend fun searchBookByISBN(): IsbnSearchResult {
        val searchedIsbn = _isbn.value
        return try {
            repository.searchBooks(query = searchedIsbn).items?.firstOrNull()
                ?.let { IsbnSearchResult.Found(it) }
                ?: IsbnSearchResult.NotFound
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // 直前と同じISBNは読み飛ばされるため、消しておき同じ本を読み直せるようにする
            _isbn.compareAndSet(searchedIsbn, "")
            IsbnSearchResult.Failed
        }
    }
}