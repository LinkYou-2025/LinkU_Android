package com.linku.login.presentation.model

import com.linku.core.presentation.text.UiText

/** 이메일 회원가입 요청의 진행 상태입니다. */
sealed class SignUpStatus {
    object Idle : SignUpStatus()           // 초기 상태
    object Loading : SignUpStatus()        // 진행 중
    object Success : SignUpStatus()        // 성공
    data class Error(val message: UiText) : SignUpStatus()  // 실패
}
