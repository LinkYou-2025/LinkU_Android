package com.linku.search.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.filter
import androidx.paging.map
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.onFailure
import com.linku.core.domain.result.onSuccess
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.core.presentation.text.toUiText
import com.linku.search.presentation.model.RecentSearchItem
import com.linku.search.presentation.model.SearchAction
import com.linku.search.presentation.model.SearchResultItem
import com.linku.search.presentation.model.SearchState
import com.linku.core.domain.repository.LinkuRepository
import com.linku.search.domain.repository.RecentSearchRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** 검색 API 호출을 시작하는 최소 검색어 길이입니다. */
private const val MIN_SEARCH_LENGTH = 2

/** 검색어 입력 및 API 요청에 허용하는 최대 길이입니다. */
private const val MAX_SEARCH_LENGTH = 20

/**
 * 검색 시트의 가시성, 검색 결과와 최근 검색 기록을 관리합니다.
 *
 * 검색을 연 탭(홈 또는 파일)의 백스택 항목에 묶이므로, 세션이 끝나 항목이 사라지면 검색 기록도 함께
 * 사라집니다. 기록 조회는 최신 요청만 반영하고, 삭제는 각각 독립적으로 완료합니다. 시트를 닫아도
 * 진행 중인 기록 작업은 유지합니다.
 *
 * @param linkuRepository 검색어로 저장한 링크를 조회
 * @param recentSearchRepository 최근 검색 기록을 조회하고 삭제
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val linkuRepository: LinkuRepository,
    private val recentSearchRepository: RecentSearchRepository,
) : BaseViewModel<SearchState, SearchAction, Nothing>(SearchState()) {

    /** 검색 API에 전달할 검색어입니다. 시트를 열거나 닫으면 비웁니다. */
    private val searchQuery = MutableStateFlow("")

    /**
     * 최신 질의에 해당하는 결과를 ViewModel 범위에서 공유합니다. 두 글자 미만이면 빈 결과로
     * 전환하고, 상세 이동에 필요한 양수 ID와 null이 아닌 제목이 있는 항목만 전달합니다.
     */
    val searchResults: Flow<PagingData<SearchResultItem>> =
        searchQuery
            .map(String::trim)
            .distinctUntilChanged()
            .flatMapLatest { query ->
                if (query.length < MIN_SEARCH_LENGTH) {
                    flowOf(PagingData.empty<SearchResultItem>())
                } else {
                    linkuRepository.searchLinks(searchQuery = query)
                        .map { pagingData ->
                            pagingData
                                .filter { link -> link.userLinkuId > 0L && link.title != null }
                                .map { link ->
                                    SearchResultItem(
                                        id = link.userLinkuId,
                                        title = requireNotNull(link.title),
                                        domainImageUrl = link.domainImageUrl,
                                    )
                                }
                        }
                }
            }
            .cachedIn(viewModelScope)

    /** 이전 조회 결과가 최신 조회 결과를 덮어쓰지 않도록 조회 작업만 관리하는 Job입니다. */
    private var historyLoadJob: Job? = null

    /** 취소된 이전 조회 결과가 UI에 반영되지 않도록 식별하는 조회 요청 ID입니다. */
    private var historyLoadRequestId: Long = 0L

    /** 동시에 진행 중인 검색 기록 작업 수입니다. */
    private var activeHistoryActionCount: Int = 0

    override fun onAction(action: SearchAction) {
        when (action) {
            SearchAction.OnOpen -> {
                updateState { copy(isVisible = true) }
                searchQuery.value = ""
                loadRecentQueries()
            }

            // 최근 기록과 진행 중인 기록 요청은 유지
            SearchAction.OnDismiss -> {
                updateState { copy(isVisible = false) }
                searchQuery.value = ""
            }

            is SearchAction.OnQueryChange ->
                searchQuery.value = action.query.trim().take(MAX_SEARCH_LENGTH)

            is SearchAction.OnRecentQueryDelete -> removeRecentQuery(action.searchHistoryId)
            SearchAction.OnRecentQueriesClear -> clearRecentQueries()
        }
    }

    /** 이전 조회를 취소하고 마지막으로 요청한 기록 목록만 반영합니다. */
    private fun loadRecentQueries() {
        cancelHistoryLoad()
        val requestId = historyLoadRequestId
        historyLoadJob = runHistoryAction(
            action = recentSearchRepository::getRecentQueries,
            onSuccess = { state, recentQueries ->
                state.copy(
                    recentQueries = recentQueries.map { query ->
                        RecentSearchItem(
                            searchHistoryId = query.searchHistoryId,
                            keyword = query.keyword,
                        )
                    },
                )
            },
            canApplyResult = { historyLoadRequestId == requestId },
        )
    }

    /** 삭제가 성공하면 현재 목록에서 [searchHistoryId]에 해당하는 기록만 제거합니다. */
    private fun removeRecentQuery(searchHistoryId: Long) {
        cancelHistoryLoad()
        runHistoryAction(
            action = { recentSearchRepository.remove(searchHistoryId) },
            onSuccess = { state, _ ->
                state.copy(
                    recentQueries = state.recentQueries.filterNot { query ->
                        query.searchHistoryId == searchHistoryId
                    },
                )
            },
        )
    }

    /** 전체 삭제 요청이 성공하면 최근 검색 기록 목록을 비웁니다. */
    private fun clearRecentQueries() {
        cancelHistoryLoad()
        runHistoryAction(
            action = recentSearchRepository::clear,
            onSuccess = { state, _ -> state.copy(recentQueries = emptyList()) },
        )
    }

    /**
     * 진행 중인 최근 검색 기록 조회를 취소합니다.
     *
     * 삭제 작업은 이 Job을 공유하지 않으므로 연속 삭제 요청이 서로 취소되지 않습니다.
     */
    private fun cancelHistoryLoad() {
        historyLoadRequestId++
        historyLoadJob?.cancel()
        historyLoadJob = null
    }

    /**
     * 검색 기록 작업의 공통 로딩, 오류 및 성공 상태 반영을 수행합니다.
     *
     * @param T 검색 기록 작업이 성공했을 때 반환하는 값의 타입입니다.
     * @param action 검색 기록 저장소에 요청할 비동기 작업입니다.
     * @param onSuccess 성공 결과를 현재 UI 상태에 반영하는 함수입니다.
     * @param canApplyResult 현재 작업 결과를 UI 상태에 반영할 수 있는지 확인하는 함수입니다.
     * @return 실행 중인 검색 기록 작업의 [Job]입니다.
     */
    private fun <T> runHistoryAction(
        action: suspend () -> AppResult<T, DataError>,
        onSuccess: (SearchState, T) -> SearchState,
        canApplyResult: () -> Boolean = { true },
    ): Job {
        return viewModelScope.launch {
            activeHistoryActionCount++
            updateState { copy(isHistoryLoading = true, errorMessage = null) }

            try {
                action()
                    .onSuccess { result ->
                        if (canApplyResult()) {
                            updateState { onSuccess(this, result) }
                        }
                    }
                    .onFailure { error ->
                        if (canApplyResult()) {
                            updateState { copy(errorMessage = error.toUiText()) }
                        }
                    }
            } finally {
                activeHistoryActionCount--
                updateState { copy(isHistoryLoading = activeHistoryActionCount > 0) }
            }
        }
    }
}
