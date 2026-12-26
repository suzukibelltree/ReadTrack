package com.belltree.readtrack.ui.search

import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.text.HtmlCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.belltree.readtrack.R
import com.belltree.readtrack.ui.components.expandToggle
import com.belltree.readtrack.ui.navigation.Route
import com.belltree.readtrack.ui.search.title.SearchMessageContent
import kotlinx.coroutines.launch

/**
 * 本の詳細画面
 * SearchScreenで選択した本の詳細を表示する
 * @param navController ナビゲーションコントローラー
 * @param viewmodel 本の詳細を取得するViewModel
 */
@Composable
fun SearchedBookDetailScreen(
    viewmodel: SearchedBookDetailViewModel = hiltViewModel(),
    bookId: String,
    navController: NavController,
) {
    val uiState by viewmodel.uiState.collectAsStateWithLifecycle()
    val state = uiState
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    var showImagePreview by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        viewmodel.loadBookById(bookId)
    }
    if (state is SearchedBookDetailUiState.Loading) {
        Column(
            modifier = Modifier.Companion.fillMaxSize(),
            horizontalAlignment = Alignment.Companion.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator()
        }
    } else if (state is SearchedBookDetailUiState.Error) {
        SearchMessageContent(
            icon = Icons.Outlined.ErrorOutline,
            title = stringResource(state.messageResId),
            message = null,
        ) {
            Button(onClick = { viewmodel.loadBookById(bookId) }) {
                Text(text = stringResource(R.string.common_retry))
            }
        }
    } else if (state is SearchedBookDetailUiState.Success) {
        val bookItem = state.bookItem
        Column(
            modifier = Modifier.Companion
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.Companion.CenterHorizontally
        ) {
            Row {
                if (bookItem.volumeInfo.imageLinks != null) {
                    AsyncImage(
                        model = bookItem.volumeInfo.imageLinks.thumbnail,
                        contentDescription = stringResource(R.string.common_book_thumbnail),
                        modifier = Modifier.Companion
                            .fillMaxWidth(0.4f)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = stringResource(R.string.a11y_enlarge_image),
                            ) { showImagePreview = true }
                            .padding(16.dp)
                    )
                } else {
                    Image(
                        painter = painterResource(R.drawable.unknown),
                        contentDescription = stringResource(R.string.bookDetail_image_not_found_description),
                        modifier = Modifier.Companion
                            .fillMaxWidth(0.4f)
                            .padding(16.dp)
                    )
                }
                Column {
                    Text(
                        text = bookItem.volumeInfo.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Companion.Bold,
                    )
                    Text(
                        text = stringResource(
                            R.string.bookDetail_author,
                            bookItem.volumeInfo.authors?.joinToString(", ")
                                ?: stringResource(R.string.search_unknown)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.bookDetail_publishedDate, bookItem.volumeInfo.publishedDate.toString()),
                    )
                }
            }
            Card(
                modifier = Modifier.Companion
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                val descriptionHtml = bookItem.volumeInfo.description
                val description = HtmlCompat.fromHtml(
                    descriptionHtml ?: "",
                    HtmlCompat.FROM_HTML_MODE_LEGACY
                ).toString()
                if (description == "") {
                    Text(
                        text = stringResource(R.string.bookDetail_null_description),
                        modifier = Modifier.padding(8.dp)
                    )
                } else {
                    if (description.length <= 100) {
                        Text(
                            text = description,
                            modifier = Modifier.padding(8.dp)
                        )
                    } else {
                        var isExpanded by remember { mutableStateOf(false) }
                        Column(
                            modifier = Modifier.Companion
                                .fillMaxWidth()
                                .animateContentSize()
                        ) {
                            Text(
                                text = if (isExpanded) description
                                else description
                                    .substring(0, 100) + "...",
                                modifier = Modifier.padding(8.dp)
                            )
                            Row(
                                modifier = Modifier.Companion.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Text(
                                    text = if (isExpanded) stringResource(R.string.bookDetail_collapse) else stringResource(
                                        R.string.bookDetail_expand
                                    ),
                                    fontWeight = FontWeight.Companion.ExtraBold,
                                    modifier = Modifier.Companion
                                        .expandToggle(
                                            expanded = isExpanded,
                                            onToggle = { isExpanded = !isExpanded },
                                        )
                                        .padding(end = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
            //このRowでは本に関する追加情報を表示する
            Row(
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Spacer(modifier = Modifier.Companion.weight(1f))
                Column(
                    horizontalAlignment = Alignment.Companion.CenterHorizontally
                ) {
                    Text(text = stringResource(R.string.home_pageCount))
                    Icon(
                        imageVector = Icons.Filled.Book,
                        contentDescription = null,
                        modifier = Modifier.Companion.padding(8.dp)
                    )
                    if (bookItem.volumeInfo.pageCount == null) {
                        Text(text = stringResource(R.string.search_unknown))
                    } else {
                        Text(text = bookItem.volumeInfo.pageCount.toString() + stringResource(R.string.bookDetail_page))
                    }
                }
                Spacer(modifier = Modifier.Companion.weight(1f))
                Column(
                    horizontalAlignment = Alignment.Companion.CenterHorizontally
                ) {
                    Text(text = stringResource(R.string.bookDetail_publisher))
                    Icon(
                        imageVector = Icons.Filled.Business,
                        contentDescription = null,
                        modifier = Modifier.Companion.padding(8.dp)
                    )
                    if (bookItem.volumeInfo.publisher == null) {
                        Text(text = stringResource(R.string.search_unknown))
                    } else if (bookItem.volumeInfo.publisher.length > 5) {
                        Text(
                            text = bookItem.volumeInfo.publisher.substring(0, 5) + "..."
                        )
                    } else {
                        Text(text = bookItem.volumeInfo.publisher)
                    }
                }
                Spacer(modifier = Modifier.Companion.weight(1f))
            }
            if (state.isRegistered) {
                Text(
                    text = stringResource(R.string.bookDetail_alreadyAdded),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Companion.Bold,
                    modifier = Modifier.Companion.padding(16.dp)
                )
                Button(
                    onClick = {
                        navController.navigate(Route.MyBook(bookItem.id)) {
                            popUpTo(Route.Library) {
                                inclusive = true
                            }
                        }
                    }
                ) {
                    Text(text = stringResource(R.string.bookDetail_gotoLibrary))
                }
            } else {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            viewmodel.addBook(bookItem)
                            Toast.makeText(context, R.string.bookDetail_added, Toast.LENGTH_SHORT)
                                .show()
                            navController.navigate(Route.Library)
                        }
                    },
                    modifier = Modifier.Companion.padding(16.dp)
                ) {
                    Text(text = stringResource(R.string.bookDetail_addButton))
                }
            }
        }
        if (showImagePreview) {
            ImagePreviewOverlay(
                imageUrl = bookItem.volumeInfo.imageLinks?.thumbnail,
                onDismiss = { showImagePreview = false }
            )
        }
    }

}