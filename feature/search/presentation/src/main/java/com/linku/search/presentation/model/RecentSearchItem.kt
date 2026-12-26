package com.linku.search.presentation.model

/**
 * 최근 검색어 칩에 표시할 기록입니다.
 *
 * @property searchHistoryId 같은 검색어라도 개별 기록을 구분하고 삭제할 때 사용하는 ID입니다.
 * @property keyword 칩에 표시하는 원문입니다. 입력 길이 제한은 검색창에 반영할 때 적용합니다.
 */
data class RecentSearchItem(
    val searchHistoryId: Long,
    val keyword: String,
)
