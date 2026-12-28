package com.linku.mypage.presentation.action

import com.linku.core.domain.model.category.CategoryType

/** AI 요약 링크 목록에서 처리하는 입력입니다. */
internal sealed interface AILinkuListAction {

    /**
     * 목록을 거를 카테고리를 골랐을 때 보냅니다.
     *
     * @property category 고른 카테고리. `null`이면 전체 목록
     */
    data class OnCategorySelect(val category: CategoryType?) : AILinkuListAction

    /**
     * 링크 삭제를 확인했을 때 보냅니다. 다른 링크를 삭제하는 중이면 무시합니다.
     *
     * @property userLinkuId 삭제할 사용자 저장 링크 ID
     */
    data class OnLinkDelete(val userLinkuId: Long) : AILinkuListAction
}
