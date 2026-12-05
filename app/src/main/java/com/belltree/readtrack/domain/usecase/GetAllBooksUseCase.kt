package com.belltree.readtrack.domain.usecase

import com.belltree.readtrack.domain.model.BookData
import com.belltree.readtrack.domain.repository.BooksRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetAllBooksUseCase @Inject constructor(
    private val booksRepository: BooksRepository
) {
    operator fun invoke(): Flow<List<BookData>> {
        return booksRepository.getAllBooksFlow()
    }
}
