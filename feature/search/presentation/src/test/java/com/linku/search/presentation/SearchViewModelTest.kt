package com.linku.search.presentation

import androidx.paging.AsyncPagingDataDiffer
import androidx.paging.PagingData
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListUpdateCallback
import com.linku.core.domain.model.LinkResultInfo
import com.linku.core.domain.model.LinkSimpleInfo
import com.linku.core.domain.model.RecommendationPage
import com.linku.core.domain.model.TempImageFile
import com.linku.core.domain.model.link.LinkCheckResult
import com.linku.core.domain.model.search.LinkuSearchInfo
import com.linku.search.domain.model.RecentQuery
import com.linku.search.presentation.model.RecentSearchItem
import com.linku.search.presentation.model.SearchResultItem
import com.linku.search.presentation.model.SearchBarUiState
import com.linku.core.domain.repository.LinkuRepository
import com.linku.search.domain.repository.RecentSearchRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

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

    @After
    fun tearDown() {
        viewModel.reset()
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

            viewModel.search("first")
            runCurrent()
            assertTrue(firstStarted.isCompleted)

            viewModel.search("second")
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

            viewModel.search("valid")
            runCurrent()
            assertTrue(searchStarted.isCompleted)

            viewModel.search(" a ")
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

            viewModel.search("  1234567890123456789012345  ")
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
            viewModel.openSearch()
            val firstCollector = backgroundScope.launch {
                viewModel.searchResults.collectLatest {}
            }
            runCurrent()
            viewModel.search("  검색  ")
            runCurrent()
            firstCollector.cancel()

            // 같은 질의를 다시 전달하고 수집자를 교체해도 저장소 요청은 한 번뿐입니다.
            viewModel.search("검색")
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

            viewModel.dismissSearch()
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

            viewModel.search("valid")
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
    fun `loadRecentQueries maps domain queries to common ui state`() =
        runTest(mainDispatcherRule.testDispatcher) {
            recentSearchRepository.getResult = Result.success(
                listOf(
                    RecentQuery(searchHistoryId = 10L, keyword = "Compose"),
                    RecentQuery(searchHistoryId = 20L, keyword = "Kotlin"),
                )
            )

            viewModel.loadRecentQueries()
            advanceUntilIdle()

            assertEquals(
                listOf(
                    RecentSearchItem(searchHistoryId = 10L, keyword = "Compose"),
                    RecentSearchItem(searchHistoryId = 20L, keyword = "Kotlin"),
                ),
                viewModel.uiState.value.recentQueries,
            )
            assertFalse(viewModel.uiState.value.isHistoryLoading)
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
                        Result.success(
                            listOf(
                                RecentQuery(searchHistoryId = 10L, keyword = "Compose"),
                            )
                        )
                    }
                } else {
                    Result.success(
                        listOf(
                            RecentQuery(searchHistoryId = 20L, keyword = "Kotlin"),
                        )
                    )
                }
            }

            viewModel.loadRecentQueries()
            runCurrent()
            assertTrue(firstStarted.isCompleted)

            viewModel.loadRecentQueries()
            advanceUntilIdle()

            assertTrue(firstCancelled)
            assertEquals(
                listOf(RecentSearchItem(searchHistoryId = 20L, keyword = "Kotlin")),
                viewModel.uiState.value.recentQueries,
            )
            assertFalse(viewModel.uiState.value.isHistoryLoading)
        }

    @Test
    fun `removeRecentQuery removes matching id from common ui state`() =
        runTest(mainDispatcherRule.testDispatcher) {
            recentSearchRepository.getResult = Result.success(
                listOf(
                    RecentQuery(searchHistoryId = 10L, keyword = "Compose"),
                    RecentQuery(searchHistoryId = 20L, keyword = "Kotlin"),
                )
            )
            viewModel.loadRecentQueries()
            advanceUntilIdle()

            viewModel.removeRecentQuery(searchHistoryId = 10L)
            advanceUntilIdle()

            assertEquals(listOf(10L), recentSearchRepository.removedIds)
            assertEquals(
                listOf(RecentSearchItem(searchHistoryId = 20L, keyword = "Kotlin")),
                viewModel.uiState.value.recentQueries,
            )
            assertFalse(viewModel.uiState.value.isHistoryLoading)
        }

    @Test
    fun `consecutive remove requests complete independently and keep loading until all finish`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val firstStarted = CompletableDeferred<Unit>()
            val secondStarted = CompletableDeferred<Unit>()
            val firstCompletion = CompletableDeferred<Unit>()
            val secondCompletion = CompletableDeferred<Unit>()

            recentSearchRepository.getResult = Result.success(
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
                        Result.success(Unit)
                    }

                    20L -> {
                        secondStarted.complete(Unit)
                        secondCompletion.await()
                        Result.success(Unit)
                    }

                    else -> Result.failure(
                        IllegalArgumentException("예상하지 못한 검색 기록 ID입니다.")
                    )
                }
            }

            viewModel.loadRecentQueries()
            advanceUntilIdle()

            viewModel.removeRecentQuery(searchHistoryId = 10L)
            runCurrent()
            viewModel.removeRecentQuery(searchHistoryId = 20L)
            runCurrent()

            assertTrue(firstStarted.isCompleted)
            assertTrue(secondStarted.isCompleted)
            assertTrue(viewModel.uiState.value.isHistoryLoading)

            firstCompletion.complete(Unit)
            runCurrent()

            assertEquals(
                listOf(20L),
                viewModel.uiState.value.recentQueries.map { it.searchHistoryId },
            )
            assertTrue(viewModel.uiState.value.isHistoryLoading)

            secondCompletion.complete(Unit)
            advanceUntilIdle()

            assertEquals(listOf(10L, 20L), recentSearchRepository.removedIds)
            assertTrue(viewModel.uiState.value.recentQueries.isEmpty())
            assertFalse(viewModel.uiState.value.isHistoryLoading)
        }

    @Test
    fun `clearRecentQueries clears common ui state`() =
        runTest(mainDispatcherRule.testDispatcher) {
            recentSearchRepository.getResult = Result.success(
                listOf(
                    RecentQuery(searchHistoryId = 10L, keyword = "Compose"),
                    RecentQuery(searchHistoryId = 20L, keyword = "Kotlin"),
                )
            )
            viewModel.loadRecentQueries()
            advanceUntilIdle()

            viewModel.clearRecentQueries()
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.recentQueries.isEmpty())
            assertFalse(viewModel.uiState.value.isHistoryLoading)
        }

    @Test
    fun `dismissal keeps pending deletion and the next load clears its error`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val deletion = CompletableDeferred<Result<Unit>>()
            recentSearchRepository.removeHandler = { deletion.await() }
            recentSearchRepository.getResult = Result.success(
                listOf(RecentQuery(searchHistoryId = 10L, keyword = "검색"))
            )
            viewModel.openSearch()
            runCurrent()
            val loaded = SearchBarUiState(
                recentQueries = listOf(RecentSearchItem(searchHistoryId = 10L, keyword = "검색"))
            )
            assertTrue(viewModel.visible.value)
            assertEquals(loaded, viewModel.uiState.value)

            viewModel.removeRecentQuery(10L)
            runCurrent()
            viewModel.dismissSearch()
            assertFalse(viewModel.visible.value)
            assertEquals(loaded.copy(isHistoryLoading = true), viewModel.uiState.value)

            deletion.complete(Result.failure(IllegalStateException("삭제 실패")))
            runCurrent()
            assertEquals(loaded.copy(errorMessage = "삭제 실패"), viewModel.uiState.value)

            viewModel.openSearch()
            runCurrent()
            assertEquals(loaded, viewModel.uiState.value)
        }

    @Test
    fun `reset ignores late deletion failure and preserves loading in the new generation`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val finishOldDeletion = CompletableDeferred<Unit>()
            val newHistory = CompletableDeferred<List<RecentQuery>>()
            var deletionCancelled = false
            recentSearchRepository.getResult = Result.success(
                listOf(RecentQuery(searchHistoryId = 10L, keyword = "이전 기록"))
            )
            recentSearchRepository.removeHandler = {
                try {
                    awaitCancellation()
                } catch (_: CancellationException) {
                    // 취소 뒤에도 저장소가 뒤늦게 실패를 반환하는 상황을 재현합니다.
                    deletionCancelled = true
                    withContext(NonCancellable) { finishOldDeletion.await() }
                    Result.failure(IllegalStateException("이전 사용자 삭제 실패"))
                }
            }
            viewModel.openSearch()
            runCurrent()
            viewModel.removeRecentQuery(10L)
            runCurrent()
            assertTrue(viewModel.uiState.value.isHistoryLoading)

            viewModel.reset()
            assertFalse(viewModel.visible.value)
            assertEquals(SearchBarUiState(), viewModel.uiState.value)

            recentSearchRepository.getHandler = { Result.success(newHistory.await()) }
            viewModel.openSearch()
            runCurrent()
            finishOldDeletion.complete(Unit)
            runCurrent()
            assertTrue(deletionCancelled)
            assertEquals(SearchBarUiState(isHistoryLoading = true), viewModel.uiState.value)

            newHistory.complete(listOf(RecentQuery(searchHistoryId = 20L, keyword = "새 기록")))
            runCurrent()
            assertEquals(
                SearchBarUiState(
                    recentQueries = listOf(RecentSearchItem(searchHistoryId = 20L, keyword = "새 기록"))
                ),
                viewModel.uiState.value,
            )
        }

    @Test
    fun `reset restores initial common ui state`() =
        runTest(mainDispatcherRule.testDispatcher) {
            linkuRepository.searchHandler = {
                flowOf(PagingData.empty())
            }
            recentSearchRepository.getResult = Result.success(
                listOf(RecentQuery(searchHistoryId = 10L, keyword = "Compose"))
            )

            backgroundScope.launch {
                viewModel.searchResults.collectLatest {}
            }
            runCurrent()

            viewModel.search("valid")
            viewModel.loadRecentQueries()
            advanceUntilIdle()
            assertTrue(viewModel.uiState.value.recentQueries.isNotEmpty())

            viewModel.reset()
            runCurrent()

            assertEquals(SearchBarUiState(), viewModel.uiState.value)
            viewModel.search("valid")
            runCurrent()
            advanceUntilIdle()
            assertEquals(listOf("valid", "valid"), linkuRepository.requestedKeywords)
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

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val testDispatcher: TestDispatcher = StandardTestDispatcher(),
) : TestWatcher() {

    override fun starting(description: Description) {
        Dispatchers.setMain(testDispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

private class FakeRecentSearchRepository : RecentSearchRepository {

    var getResult: Result<List<RecentQuery>> = Result.success(emptyList())
    var removeResult: Result<Unit> = Result.success(Unit)
    var clearResult: Result<Unit> = Result.success(Unit)
    var getHandler: suspend () -> Result<List<RecentQuery>> = { getResult }
    var removeHandler: suspend (Long) -> Result<Unit> = { removeResult }
    val removedIds = mutableListOf<Long>()

    override suspend fun getRecentQueries(): Result<List<RecentQuery>> = getHandler()

    override suspend fun remove(searchHistoryId: Long): Result<Unit> {
        removedIds += searchHistoryId
        return removeHandler(searchHistoryId)
    }

    override suspend fun clear(): Result<Unit> = clearResult
}

private class FakeLinkuRepository : LinkuRepository {

    var searchHandler: (String) -> Flow<PagingData<LinkuSearchInfo>> = {
        flowOf(PagingData.empty())
    }
    val requestedKeywords = mutableListOf<String>()

    override fun searchLinks(searchQuery: String): Flow<PagingData<LinkuSearchInfo>> {
        requestedKeywords += searchQuery
        return searchHandler(searchQuery)
    }

    override suspend fun saveNewLink(
        image: TempImageFile?,
        url: String,
        title: String?,
        memo: String?,
        emotionId: Long?,
        situationId: Long?,
    ): LinkSimpleInfo = unused()

    override suspend fun checkLink(url: String): LinkCheckResult = unused()

    override suspend fun recommendLinks(
        situationId: Long,
        emotionId: Long,
        cursor: String?,
        size: Int,
    ): RecommendationPage = unused()

    override suspend fun getRecentLinks(limit: Int): List<LinkSimpleInfo> = unused()

    override suspend fun getLinkDetail(userLinkuId: Long): LinkResultInfo = unused()

    override suspend fun updateLink(
        userLinkuId: Long,
        image: TempImageFile?,
        memo: String?,
        emotionId: Long?,
        situationId: Long?,
        categoryId: Long?,
        title: String?,
    ): LinkResultInfo = unused()

    override suspend fun deleteLink(userLinkuId: Long) {
        unused()
    }

    private fun unused(): Nothing = error("Not used in SearchViewModelTest")
}
