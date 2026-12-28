package com.linku.link.presentation.viewmodel

import com.linku.core.presentation.text.UiText

/** 링크 저장 화면이 한 번만 처리하는 이벤트입니다. */
internal sealed interface SaveLinkEvent {

    /**
     * 링크를 저장해 상세로 이동합니다.
     *
     * @property userLinkuId 저장한 사용자 링크 ID
     */
    data class NavigateToLinkDetail(val userLinkuId: Long) : SaveLinkEvent

    /**
     * 저장 결과나 잘못된 입력을 토스트로 안내합니다.
     *
     * @property message 표시할 문구
     */
    data class ShowToast(val message: UiText) : SaveLinkEvent
}
