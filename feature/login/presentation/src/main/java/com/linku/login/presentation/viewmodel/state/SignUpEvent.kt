package com.linku.login.presentation.viewmodel.state

import com.linku.core.presentation.text.UiText

/** 회원가입 요청의 결과로 한 번만 처리할 이벤트입니다. 요청을 보내는 관심사 화면에서만 수집합니다. */
internal sealed interface SignUpEvent {
    // 회원가입 API 성공(토큰 저장까지 완료) 시 홈으로 바로 이동
    object NavigateToHome : SignUpEvent

    // 회원가입 API 실패 시 에러 메시지 토스트로 노출
    data class ShowToast(val message: UiText) : SignUpEvent
}
