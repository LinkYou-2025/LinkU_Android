package com.linku.login.presentation.model

import com.linku.core.domain.model.auth.LoginResult
import com.linku.core.presentation.text.UiText

/** 이메일 로그인 요청의 진행 상태입니다. */
sealed class LoginStatus {
    object Idle : LoginStatus()           // 초기 상태
    object Loading : LoginStatus()        // 로그인 진행 중
    data class Success(val result: LoginResult) : LoginStatus()  // 성공
    data class Error(val message: UiText) : LoginStatus()  // 실패
}
