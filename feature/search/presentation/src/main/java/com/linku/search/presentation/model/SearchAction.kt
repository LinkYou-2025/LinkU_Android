package com.linku.search.presentation.model

/** 검색 시트와 시트를 여는 화면이 보내는 입력입니다. */
sealed interface SearchAction {

    /** 홈이나 파일 화면에서 검색을 열 때 보냅니다. 이전 결과를 비우고 최근 기록을 다시 조회합니다. */
    data object OnOpen : SearchAction

    /** 시트를 닫을 때 보냅니다. 닫혀 있을 때 다시 보내도 됩니다. */
    data object OnDismiss : SearchAction

    /**
     * 입력이 잠시 멈추거나 키보드에서 완료를 눌렀을 때 보냅니다.
     *
     * @property query 검색어. 양끝 공백은 제거하고 최대 길이까지만 사용
     */
    data class OnQueryChange(val query: String) : SearchAction

    /**
     * 최근 검색어 하나를 지울 때 보냅니다.
     *
     * @property searchHistoryId 지울 검색 기록 ID
     */
    data class OnRecentQueryDelete(val searchHistoryId: Long) : SearchAction

    /** 최근 검색어를 모두 지울 때 보냅니다. */
    data object OnRecentQueriesClear : SearchAction
}
