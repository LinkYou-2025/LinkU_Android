package com.linku.search.presentation.model

import com.linku.core.presentation.text.UiText

/**
 * 검색 시트의 표시 여부와 최근 검색 기록 상태입니다. 입력 원문은 시트가, 페이징 결과는
 * [com.linku.search.presentation.SearchViewModel.searchResults]가 따로 관리합니다.
 *
 * @property isVisible 검색 시트를 열었는지 여부
 * @property recentQueries 조회 및 삭제 결과를 반영한 최근 검색어 목록
 * @property isHistoryLoading 기록의 조회 또는 삭제 요청이 하나라도 진행 중이면 `true`
 * @property errorMessage 기록 요청이 실패했을 때 표시할 문구. 실패하지 않았으면 `null`
 */
data class SearchState(
    val isVisible: Boolean = false,
    val recentQueries: List<RecentSearchItem> = emptyList(),
    val isHistoryLoading: Boolean = false,
    val errorMessage: UiText? = null,
)
