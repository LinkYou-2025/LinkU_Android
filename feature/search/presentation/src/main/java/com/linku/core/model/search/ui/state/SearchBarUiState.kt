package com.linku.core.model.search.ui.state

import com.linku.core.model.search.ui.RecentSearchItem

/**
 * 검색 시트의 최근 검색 기록 상태입니다. 입력 원문과 페이징 결과는 별도로 관리합니다.
 *
 * @property recentQueries 조회 및 삭제 결과를 반영한 최근 검색어 목록입니다.
 * @property isHistoryLoading 현재 세대의 조회 또는 삭제 요청이 하나라도 진행 중이면 true입니다.
 * @property errorMessage 기록 요청이 실패했을 때 표시할 오류 메시지입니다.
 */
data class SearchBarUiState(
    val recentQueries: List<RecentSearchItem> = emptyList(),
    val isHistoryLoading: Boolean = false,
    val errorMessage: String? = null,
)
