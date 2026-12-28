package com.linku.core.domain.model.auth

import com.linku.core.domain.result.DataError

/** 닉네임 중복 확인의 진행 상태입니다. 회원가입과 프로필 수정에서 함께 씁니다. */
sealed class NicknameCheckState {
    object Idle : NicknameCheckState()
    object Checking : NicknameCheckState()  // Loading 역할
    object Available : NicknameCheckState()
    object Duplicated : NicknameCheckState()

    /**
     * 중복 여부를 확인하지 못한 상태입니다.
     *
     * @property error 확인하지 못한 이유. 화면이 문구로 바꿈
     */
    data class Error(val error: DataError) : NicknameCheckState()
}