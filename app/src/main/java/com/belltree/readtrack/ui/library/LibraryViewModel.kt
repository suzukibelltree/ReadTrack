package com.belltree.readtrack.ui.library

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.belltree.readtrack.R
import com.belltree.readtrack.domain.usecase.GetAllBooksUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface LibraryUiState {
    data object Loading : LibraryUiState
    data class Success(val bindingModel: LibraryBindingModel) : LibraryUiState
    data class Error(@StringRes val messageResId: Int) : LibraryUiState
}


/**
 * 登録された本のリストの情報を保持するViewModel
 * ライブラリ画面とそこから遷移するMyBookScreenで使用する
 * @param getAllBooksUseCase すべての書籍情報を取得するユースケース
 */
@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val getAllBooksUseCase: GetAllBooksUseCase
) : ViewModel() {
    val uiState: StateFlow<LibraryUiState> = getAllBooksUseCase()
        .map<_, LibraryUiState> { savedBooks ->
            LibraryUiState.Success(
                LibraryBindingModelConverter.convertToLibraryBindingModel(
                    savedBooks.map {
                        LibraryBindingModelConverter.convertToLibraryBookBindingModel(it)
                    }
                )
            )
        }
        .catch { emit(LibraryUiState.Error(R.string.library_error_load)) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            LibraryUiState.Loading
        )
}
