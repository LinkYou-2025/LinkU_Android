package com.linku.login.presentation.model

import com.linku.core.domain.model.LoginResult

/** 이메일 로그인 요청의 진행 상태입니다. */
sealed class LoginStatus {
    object Idle : LoginStatus()           // 초기 상태
    object Loading : LoginStatus()        // 로그인 진행 중
    data class Success(val result: LoginResult) : LoginStatus()  // 성공
    data class Error(val errorType: LoginErrorType) : LoginStatus()  // 실패
}

enum class LoginErrorType(val message: String) {
    INVALID_CREDENTIALS("이메일 주소 또는 비밀번호를 다시 확인하세요."),
    SERVER_ERROR("서버 오류가 발생했습니다. 잠시 후 다시 시도해주세요."),
    INACTIVE_USER_ERROR("계정이 비활성화되었습니다. 고객센터에 문의해주세요."),
    NETWORK_ERROR("네트워크 연결을 확인해주세요."),
    UNKNOWN_ERROR("알 수 없는 오류가 발생했습니다. 잠시 후 다시 시도해주세요.")
}
