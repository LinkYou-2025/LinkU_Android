package com.linku.search.presentation

import androidx.paging.AsyncPagingDataDiffer
import androidx.paging.PagingData
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListUpdateCallback
import com.linku.core.domain.model.search.LinkuSearchInfo
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.EmptyResult
import com.linku.core.domain.testing.MainDispatcherRule
import com.linku.core.domain.testing.unsupported
import com.linku.core.presentation.text.toUiText
import com.linku.search.domain.model.RecentQuery
import com.linku.search.presentation.model.RecentSearchItem
import com.linku.search.presentation.model.SearchAction
import com.linku.search.presentation.model.SearchResultItem
import com.linku.core.domain.repository.LinkuRepository
import com.linku.search.domain.repository.RecentSearchRepository
import com.linku.search.presentation.model.SearchState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var linkuRepository: FakeLinkuRepository
    private lateinit var recentSearchRepository: FakeRecentSearchRepository
    private lateinit var viewModel: SearchViewModel

    @Before
    fun setUp() {
        linkuRepository = FakeLinkuRepository()
        recentSearchRepository = FakeRecentSearchRepository()
        viewModel = SearchViewModel(
            linkuRepository = linkuRepository,
            recentSearchRepository = recentSearchRepository,
        )
    }

    @Test
    fun `latest search query cancels previous paging flow`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val firstStarted = CompletableDeferred<Unit>()
            var firstCancelled = false

            linkuRepository.searchHandler = { searchQuery ->
                when (searchQuery) {
                    "first" -> flow {
                        firstStarted.complete(Unit)
                        try {
                            awaitCancellation()
                        } finally {
                            firstCancelled = true
                        }
                    }

                    "second" -> flowOf(PagingData.empty())
                    else -> flowOf(PagingData.empty())
                }
            }

            backgroundScope.launch {
                viewModel.searchResults.collectLatest {}
            }
            runCurrent()

            viewModel.onAction(SearchAction.OnQueryChange("first"))
            runCurrent()
            assertTrue(firstStarted.isCompleted)

            viewModel.onAction(SearchAction.OnQueryChange("second"))
            advanceUntilIdle()

            assertTrue(firstCancelled)
            assertEquals(listOf("first", "second"), linkuRepository.requestedKeywords)
        }

    @Test
    fun `search shorter than two characters cancels paging and skips repository`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val searchStarted = CompletableDeferred<Unit>()
            var searchCancelled = false
            linkuRepository.searchHandler = {
                flow {
                    searchStarted.complete(Unit)
                    try {
                        awaitCancellation()
                    } finally {
                        searchCancelled = true
                    }
                }
            }

            backgroundScope.launch {
                viewModel.searchResults.collectLatest {}
            }
            runCurrent()

            viewModel.onAction(SearchAction.OnQueryChange("valid"))
            runCurrent()
            assertTrue(searchStarted.isCompleted)

            viewModel.onAction(SearchAction.OnQueryChange(" a "))
            runCurrent()

            assertTrue(searchCancelled)
            assertEquals(listOf("valid"), linkuRepository.requestedKeywords)
        }

    @Test
    fun `search query is trimmed and limited to server maximum length`() =
        runTest(mainDispatcherRule.testDispatcher) {
            backgroundScope.launch {
                viewModel.searchResults.collectLatest {}
            }
            runCurrent()

            viewModel.onAction(SearchAction.OnQueryChange("  1234567890123456789012345  "))
            advanceUntilIdle()

            assertEquals(
                listOf("12345678901234567890"),
                linkuRepository.requestedKeywords,
            )
        }

    @Test
    fun `two character query shares cached results until dismissal`() =
        runTest(mainDispatcherRule.testDispatcher) {
            linkuRepository.searchHandler = {
                flowOf(PagingData.from(listOf(searchLink(userLinkuId = 42L, title = "검색 결과"))))
            }
            viewModel.onAction(SearchAction.OnOpen)
            val firstCollector = backgroundScope.launch {
                viewModel.searchResults.collectLatest {}
            }
            runCurrent()
            viewModel.onAction(SearchAction.OnQueryChange("  검색  "))
            runCurrent()
            firstCollector.cancel()

            // 같은 질의를 다시 전달하고 수집자를 교체해도 저장소 요청은 한 번뿐입니다.
            viewModel.onAction(SearchAction.OnQueryChange("검색"))
            val differ = searchResultDiffer()
            backgroundScope.launch {
                viewModel.searchResults.collectLatest { differ.submitData(it) }
            }
            runCurrent()
            assertEquals(listOf("검색"), linkuRepository.requestedKeywords)
            assertEquals(
                listOf(SearchResultItem(id = 42L, title = "검색 결과", domainImageUrl = null)),
                differ.snapshot().items,
            )

            viewModel.onAction(SearchAction.OnDismiss)
            runCurrent()
            assertTrue(differ.snapshot().items.isEmpty())
            assertEquals(listOf("검색"), linkuRepository.requestedKeywords)
        }

    @Test
    fun `search maps user linku id and drops invalid id or missing title`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val validItem = searchLink(
                userLinkuId = 2L,
                title = "latest",
                domainImageUrl = "https://example.com/domain.png",
            )
            val invalidId = searchLink(userLinkuId = 0L, title = "invalid id")
            val negativeId = searchLink(userLinkuId = -1L, title = "음수 ID")
            val missingTitle = searchLink(userLinkuId = 3L, title = null)
            val emptyTitle = searchLink(userLinkuId = 4L, title = "")
            linkuRepository.searchHandler = {
                val items = listOf(validItem, invalidId, negativeId, missingTitle, emptyTitle)
                flowOf(PagingData.from(items))
            }
            val differ = searchResultDiffer()

            backgroundScope.launch {
                viewModel.searchResults.collectLatest { pagingData ->
                    differ.submitData(pagingData)
                }
            }
            runCurrent()

            viewModel.onAction(SearchAction.OnQueryChange("valid"))
            runCurrent()
            advanceUntilIdle()

            assertEquals(
                listOf(
                    SearchResultItem(
                        id = 2L,
                        title = "latest",
                        domainImageUrl = "https://example.com/domain.png",
                    ),
                    // 제목 필터는 null만 제외합니다.
                    SearchResultItem(id = 4L, title = "", domainImageUrl = null),
                ),
                differ.snapshot().items,
            )
        }

    @Test
    fun `opening search maps domain queries to state`() =
        runTest(mainDispatcherRule.testDispatcher) {
            recentSearchRepository.getResult = AppResult.Success(
                listOf(
                    RecentQuery(searchHistoryId = 10L, keyword = "Compose"),
                    RecentQuery(searchHistoryId = 20L, keyword = "Kotlin"),
                )
            )

            viewModel.onAction(SearchAction.OnOpen)
            advanceUntilIdle()

            assertEquals(
                listOf(
                    RecentSearchItem(searchHistoryId = 10L, keyword = "Compose"),
                    RecentSearchItem(searchHistoryId = 20L, keyword = "Kotlin"),
                ),
                viewModel.state.value.recentQueries,
            )
            assertFalse(viewModel.state.value.isHistoryLoading)
        }

    @Test
    fun `latest recent query load ignores stale result after previous load cancellation`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val firstStarted = CompletableDeferred<Unit>()
            var firstCancelled = false
            var requestCount = 0

            recentSearchRepository.getHandler = {
                requestCount++
                if (requestCount == 1) {
                    firstStarted.complete(Unit)
                    try {
                        awaitCancellation()
                    } catch (_: CancellationException) {
                        firstCancelled = true
                        AppResult.Success(
                            listOf(
                                RecentQuery(searchHistoryId = 10L, keyword = "Compose"),
                            )
                        )
                    }
                } else {
                    AppResult.Success(
                        listOf(
                            RecentQuery(searchHistoryId = 20L, keyword = "Kotlin"),
                        )
                    )
                }
            }

            viewModel.onAction(SearchAction.OnOpen)
            runCurrent()
            assertTrue(firstStarted.isCompleted)

            viewModel.onAction(SearchAction.OnOpen)
            advanceUntilIdle()

            assertTrue(firstCancelled)
            assertEquals(
                listOf(RecentSearchItem(searchHistoryId = 20L, keyword = "Kotlin")),
                viewModel.state.value.recentQueries,
            )
            assertFalse(viewModel.state.value.isHistoryLoading)
        }

    @Test
    fun `deleting a recent query removes matching id from state`() =
        runTest(mainDispatcherRule.testDispatcher) {
            recentSearchRepository.getResult = AppResult.Success(
                listOf(
                    RecentQuery(searchHistoryId = 10L, keyword = "Compose"),
                    RecentQuery(searchHistoryId = 20L, keyword = "Kotlin"),
                )
            )
            viewModel.onAction(SearchAction.OnOpen)
            advanceUntilIdle()

            viewModel.onAction(SearchAction.OnRecentQueryDelete(searchHistoryId = 10L))
            advanceUntilIdle()

            assertEquals(listOf(10L), recentSearchRepository.removedIds)
            assertEquals(
                listOf(RecentSearchItem(searchHistoryId = 20L, keyword = "Kotlin")),
                viewModel.state.value.recentQueries,
            )
            assertFalse(viewModel.state.value.isHistoryLoading)
        }

    @Test
    fun `consecutive remove requests complete independently and keep loading until all finish`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val firstStarted = CompletableDeferred<Unit>()
            val secondStarted = CompletableDeferred<Unit>()
            val firstCompletion = CompletableDeferred<Unit>()
            val secondCompletion = CompletableDeferred<Unit>()

            recentSearchRepository.getResult = AppResult.Success(
                listOf(
                    RecentQuery(searchHistoryId = 10L, keyword = "Compose"),
                    RecentQuery(searchHistoryId = 20L, keyword = "Kotlin"),
                )
            )
            recentSearchRepository.removeHandler = { searchHistoryId ->
                when (searchHistoryId) {
                    10L -> {
                        firstStarted.complete(Unit)
                        firstCompletion.await()
                        AppResult.Success(Unit)
                    }

                    20L -> {
                        secondStarted.complete(Unit)
                        secondCompletion.await()
                        AppResult.Success(Unit)
                    }

                    else -> error("예상하지 못한 검색 기록 ID입니다.")
                }
            }

            viewModel.onAction(SearchAction.OnOpen)
            advanceUntilIdle()

            viewModel.onAction(SearchAction.OnRecentQueryDelete(searchHistoryId = 10L))
            runCurrent()
            viewModel.onAction(SearchAction.OnRecentQueryDelete(searchHistoryId = 20L))
            runCurrent()

            assertTrue(firstStarted.isCompleted)
            assertTrue(secondStarted.isCompleted)
            assertTrue(viewModel.state.value.isHistoryLoading)

            firstCompletion.complete(Unit)
            runCurrent()

            assertEquals(
                listOf(20L),
                viewModel.state.value.recentQueries.map { it.searchHistoryId },
            )
            assertTrue(viewModel.state.value.isHistoryLoading)

            secondCompletion.complete(Unit)
            advanceUntilIdle()

            assertEquals(listOf(10L, 20L), recentSearchRepository.removedIds)
            assertTrue(viewModel.state.value.recentQueries.isEmpty())
            assertFalse(viewModel.state.value.isHistoryLoading)
        }

    @Test
    fun `clearing recent queries clears state`() =
        runTest(mainDispatcherRule.testDispatcher) {
            recentSearchRepository.getResult = AppResult.Success(
                listOf(
                    RecentQuery(searchHistoryId = 10L, keyword = "Compose"),
                    RecentQuery(searchHistoryId = 20L, keyword = "Kotlin"),
                )
            )
            viewModel.onAction(SearchAction.OnOpen)
            advanceUntilIdle()

            viewModel.onAction(SearchAction.OnRecentQueriesClear)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.recentQueries.isEmpty())
            assertFalse(viewModel.state.value.isHistoryLoading)
        }

    @Test
    fun `dismissal keeps pending deletion and the next load clears its error`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val deletion = CompletableDeferred<EmptyResult<DataError.Network>>()
            recentSearchRepository.removeHandler = { deletion.await() }
            recentSearchRepository.getResult = AppResult.Success(
                listOf(RecentQuery(searchHistoryId = 10L, keyword = "검색"))
            )
            viewModel.onAction(SearchAction.OnOpen)
            runCurrent()
            val loaded = SearchState(
                isVisible = true,
                recentQueries = listOf(RecentSearchItem(searchHistoryId = 10L, keyword = "검색"))
            )
            assertEquals(loaded, viewModel.state.value)

            viewModel.onAction(SearchAction.OnRecentQueryDelete(10L))
            runCurrent()
            viewModel.onAction(SearchAction.OnDismiss)
            val dismissed = loaded.copy(isVisible = false)
            assertEquals(dismissed.copy(isHistoryLoading = true), viewModel.state.value)

            deletion.complete(AppResult.Failure(DataError.Network.NO_INTERNET))
            runCurrent()
            assertEquals(dismissed.copy(errorMessage = DataError.Network.NO_INTERNET.toUiText()), viewModel.state.value)

            viewModel.onAction(SearchAction.OnOpen)
            runCurrent()
            assertEquals(loaded, viewModel.state.value)
        }

    private fun searchLink(
        userLinkuId: Long,
        title: String?,
        domainImageUrl: String? = null,
    ) = LinkuSearchInfo(
        userLinkuId = userLinkuId,
        title = title,
        linkuImageUrl = null,
        tags = emptyList(),
        domainImageUrl = domainImageUrl,
        domainName = "example.com",
    )

    private fun searchResultDiffer() =
        AsyncPagingDataDiffer(
            diffCallback = object : DiffUtil.ItemCallback<SearchResultItem>() {
                override fun areItemsTheSame(
                    oldItem: SearchResultItem,
                    newItem: SearchResultItem,
                ): Boolean = oldItem.id == newItem.id

                override fun areContentsTheSame(
                    oldItem: SearchResultItem,
                    newItem: SearchResultItem,
                ): Boolean = oldItem == newItem
            },
            updateCallback = object : ListUpdateCallback {
                override fun onInserted(position: Int, count: Int) = Unit

                override fun onRemoved(position: Int, count: Int) = Unit

                override fun onMoved(fromPosition: Int, toPosition: Int) = Unit

                override fun onChanged(
                    position: Int,
                    count: Int,
                    payload: Any?,
                ) = Unit
            },
            mainDispatcher = mainDispatcherRule.testDispatcher,
            workerDispatcher = mainDispatcherRule.testDispatcher,
        )
}

private class FakeRecentSearchRepository : RecentSearchRepository {

    var getResult: AppResult<List<RecentQuery>, DataError.Network> = AppResult.Success(emptyList())
    var removeResult: EmptyResult<DataError.Network> = AppResult.Success(Unit)
    var clearResult: EmptyResult<DataError.Network> = AppResult.Success(Unit)
    var getHandler: suspend () -> AppResult<List<RecentQuery>, DataError.Network> = { getResult }
    var removeHandler: suspend (Long) -> EmptyResult<DataError.Network> = { removeResult }
    val removedIds = mutableListOf<Long>()

    override suspend fun getRecentQueries(): AppResult<List<RecentQuery>, DataError.Network> = getHandler()

    override suspend fun remove(searchHistoryId: Long): EmptyResult<DataError.Network> {
        removedIds += searchHistoryId
        return removeHandler(searchHistoryId)
    }

    override suspend fun clear(): EmptyResult<DataError.Network> = clearResult
}

private class FakeLinkuRepository : LinkuRepository by unsupported() {

    var searchHandler: (String) -> Flow<PagingData<LinkuSearchInfo>> = {
        flowOf(PagingData.empty())
    }
    val requestedKeywords = mutableListOf<String>()

    override fun searchLinks(searchQuery: String): Flow<PagingData<LinkuSearchInfo>> {
        requestedKeywords += searchQuery
        return searchHandler(searchQuery)
    }
}
