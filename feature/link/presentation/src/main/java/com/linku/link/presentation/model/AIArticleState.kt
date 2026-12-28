package com.linku.link.presentation.model

import com.linku.core.domain.model.aiarticle.AiArticle
import com.linku.core.presentation.text.UiText

/**
 * 링크 상세의 AI 요약 영역이 표시하는 상태입니다.
 *
 * @property isLoading 요약을 요청하는 중인지 여부
 * @property aiArticle 이 화면에서 새로 받은 요약. 요청하지 않았으면 `null`
 * @property displayTags 표시할 태그. 새로 받은 요약이 없으면 링크에 저장된 키워드로 만듦
 * @property displaySummary 표시할 요약. 새로 받은 요약이 없으면 링크에 저장된 요약이며, 없으면 빈 문자열
 * @property errorMessage 요청에 실패해 안내할 문구. 안내할 오류가 없으면 `null`
 */
internal data class AIArticleState(
    val isLoading: Boolean = false,
    val aiArticle: AiArticle? = null,
    val displayTags: List<String> = emptyList(),
    val displaySummary: String = "",
    val errorMessage: UiText? = null,
)
