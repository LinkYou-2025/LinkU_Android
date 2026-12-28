package com.linku.link.presentation.model

/** 링크 상세의 AI 요약 영역에서 처리하는 입력입니다. */
internal sealed interface AIArticleAction {

    /**
     * 링크에 저장된 키워드와 요약을 받거나 바뀌었을 때 보냅니다.
     *
     * @property keyword 쉼표로 구분한 키워드. 없으면 `null`
     * @property summary 저장된 요약. 없으면 `null`
     */
    data class OnLinkContentChange(val keyword: String?, val summary: String?) : AIArticleAction

    /**
     * AI 요약을 요청할 때 보냅니다. 이미 요청하는 중이면 무시합니다.
     *
     * @property userLinkuId 요약할 사용자 링크 ID
     */
    data class OnSummaryRequest(val userLinkuId: Long) : AIArticleAction

    /** 화면이 오류를 안내해 더 보관하지 않아도 될 때 보냅니다. */
    data object OnErrorShown : AIArticleAction
}
