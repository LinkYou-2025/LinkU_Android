package com.linku.curation.presentation.viewModel.event

import com.linku.core.presentation.text.UiText

/** 키워드별 링크 목록 화면에서 한 번만 처리할 이벤트입니다. */
sealed interface CurationKeywordLinksEvent {
    /** 조회 실패를 토스트로 알림 */
    data class ShowToast(val message: UiText) : CurationKeywordLinksEvent
}
