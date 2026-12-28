package com.linku.login.presentation.viewmodel.state

/** 이메일 로그인 요청의 결과로 한 번만 처리할 이벤트입니다. */
sealed interface LoginEvent {
    /** 로그인이나 계정 복구가 끝나 홈으로 이동 */
    object LoginSuccess : LoginEvent

    // 탈퇴 유예기간(INACTIVE) 계정으로 로그인 시도 시 복구 여부를 묻는 모달을 띄우라는 1회성 이벤트
    object ShowRecoverModal : LoginEvent
}
