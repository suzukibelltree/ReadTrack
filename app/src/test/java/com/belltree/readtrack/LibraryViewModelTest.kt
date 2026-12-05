package com.belltree.readtrack

import app.cash.turbine.test
import com.belltree.readtrack.domain.model.BookData
import com.belltree.readtrack.domain.usecase.GetAllBooksUseCase
import com.belltree.readtrack.ui.library.LibraryUiState
import com.belltree.readtrack.ui.library.LibraryViewModel
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class LibraryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val getAllBooksUseCase: GetAllBooksUseCase = mockk()

    private fun book(id: String) = BookData(
        id = id,
        title = "Title $id",
        author = "Author",
        publisher = "Publisher",
        publishedDate = "2023-01-01",
        description = "Description",
        thumbnail = null,
        progress = 0,
        pageCount = 100,
        readpage = 0,
        comment = null,
        registeredDate = "2023-01-01",
        updatedDate = "2023-01-01"
    )

    @Test
    fun `emits Success and follows updates of the book list`() = runTest {
        val books = MutableStateFlow(listOf(book("1")))
        every { getAllBooksUseCase() } returns books
        val viewModel = LibraryViewModel(getAllBooksUseCase)

        viewModel.uiState.test {
            assert(awaitItem() is LibraryUiState.Loading)

            val first = awaitItem() as LibraryUiState.Success
            assertEquals(listOf("1"), first.bindingModel.libraryBookBindingModel.map { it.id })

            books.value = listOf(book("1"), book("2"))
            val second = awaitItem() as LibraryUiState.Success
            assertEquals(listOf("1", "2"), second.bindingModel.libraryBookBindingModel.map { it.id })
        }
    }

    @Test
    fun `emits Error when the book flow fails`() = runTest {
        every { getAllBooksUseCase() } returns flow { throw RuntimeException("db error") }
        val viewModel = LibraryViewModel(getAllBooksUseCase)

        viewModel.uiState.test {
            assert(awaitItem() is LibraryUiState.Loading)
            assertEquals(LibraryUiState.Error(R.string.library_error_load), awaitItem())
        }
    }
}
