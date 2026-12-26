package com.belltree.readtrack.ui.search

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.belltree.readtrack.R
import com.belltree.readtrack.data.mapper.ConvertBookItemToBookData
import com.belltree.readtrack.data.repository.BooksRemoteRepository
import com.belltree.readtrack.domain.model.BookItem
import com.belltree.readtrack.domain.repository.BooksRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SearchedBookDetailUiState {
    data object Loading : SearchedBookDetailUiState
    data class Success(
        val bookItem: BookItem,
        val isRegistered: Boolean
    ) : SearchedBookDetailUiState

    data class Error(@StringRes val messageResId: Int) : SearchedBookDetailUiState
}

@HiltViewModel
class SearchedBookDetailViewModel @Inject constructor(
    private val repository: BooksRepository,
    private val booksRemoteRepository: BooksRemoteRepository
) : ViewModel() {

    private val _uiState =
        MutableStateFlow<SearchedBookDetailUiState>(SearchedBookDetailUiState.Loading)
    val uiState: StateFlow<SearchedBookDetailUiState> = _uiState

    fun loadBookById(bookId: String) {
        // 画面に戻ったときは、取得済みの本を使って登録状態だけを更新する
        val loadedBook = (_uiState.value as? SearchedBookDetailUiState.Success)?.bookItem
        if (loadedBook == null) {
            _uiState.value = SearchedBookDetailUiState.Loading
        }
        viewModelScope.launch {
            _uiState.value = try {
                SearchedBookDetailUiState.Success(
                    bookItem = loadedBook ?: booksRemoteRepository.getBookById(bookId),
                    isRegistered = bookId in repository.getAllBookIds()
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SearchedBookDetailUiState.Error(R.string.bookDetail_error_load)
            }
        }
    }


    fun addBook(bookItem: BookItem) {
        viewModelScope.launch {
            val book = ConvertBookItemToBookData(bookItem)
            repository.insert(book)
        }
    }
}