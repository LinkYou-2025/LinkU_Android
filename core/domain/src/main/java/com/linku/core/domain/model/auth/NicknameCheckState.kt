package com.linku.core.domain.model.auth

/** 닉네임 중복 확인의 진행 상태입니다. 회원가입과 프로필 수정에서 함께 씁니다. */
sealed class NicknameCheckState {
    object Idle : NicknameCheckState()
    object Checking : NicknameCheckState()  // Loading 역할
    object Available : NicknameCheckState()
    object Duplicated : NicknameCheckState()
    data class Error(val message: String) : NicknameCheckState()
}