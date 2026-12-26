package com.belltree.readtrack

import com.belltree.readtrack.data.repository.BooksRemoteRepository
import com.belltree.readtrack.domain.model.BookItem
import com.belltree.readtrack.domain.model.BookLists
import com.belltree.readtrack.ui.search.isbn.ISBNSearchViewModel
import com.belltree.readtrack.ui.search.isbn.IsbnSearchResult
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

class ISBNSearchViewModelTest {

    private val repository: BooksRemoteRepository = mockk()
    private val viewModel = ISBNSearchViewModel(repository).apply { setIsbn(ISBN) }

    @Test
    fun `searchBookByISBN returns Found with the first book`() = runTest {
        val book: BookItem = mockk()
        coEvery { repository.searchBooks(query = ISBN) } returns BookLists(listOf(book, mockk()))

        assertEquals(IsbnSearchResult.Found(book), viewModel.searchBookByISBN())
    }

    @Test
    fun `searchBookByISBN returns NotFound when there are no items`() = runTest {
        coEvery { repository.searchBooks(query = ISBN) } returns BookLists(null)

        assertEquals(IsbnSearchResult.NotFound, viewModel.searchBookByISBN())
    }

    @Test
    fun `searchBookByISBN returns Failed and clears isbn so the same book can be scanned again`() = runTest {
        coEvery { repository.searchBooks(query = ISBN) } throws IOException("offline")

        assertEquals(IsbnSearchResult.Failed, viewModel.searchBookByISBN())
        assertEquals("", viewModel.isbn.value)
    }

    private companion object {
        const val ISBN = "9784003101018"
    }
}
