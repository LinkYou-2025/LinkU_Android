package com.linku.login.presentation.model

sealed class SignUpState {
    object Idle : SignUpState()           // 초기 상태
    object Loading : SignUpState()        // 진행 중
    object Success : SignUpState()        // 성공
    data class Error(val message: String) : SignUpState()  // 실패
}
