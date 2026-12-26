package com.linku.curation.presentation.viewModel.event

/** 월간 큐레이션 상세 화면에서 한 번만 처리할 이벤트입니다. */
sealed interface CurationDetailEvent {
    /** 외부 링크를 브라우저로 열기. [url]에는 항상 스킴이 붙어 있음 */
    data class OpenBrowser(val url: String) : CurationDetailEvent

    /** 사용자가 저장한 링크의 상세 화면으로 이동 */
    data class NavigateToLinkDetail(val userLinkuId: Long) : CurationDetailEvent
}
