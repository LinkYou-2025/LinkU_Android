package com.linku.mypage.presentation.action

/** 프로필 수정 화면에서 처리하는 입력입니다. */
internal sealed interface EditProfileAction {

    /**
     * 닉네임 입력이 바뀔 때마다 보냅니다. 입력이 잠시 멈추면 중복을 확인합니다.
     *
     * @property nickname 앞뒤 공백을 제거한 닉네임
     */
    data class OnNicknameChange(val nickname: String) : EditProfileAction

    /**
     * 수정한 내용을 저장할 때 보냅니다.
     *
     * @property nickname 저장할 닉네임
     * @property jobId 고른 직업 ID
     */
    data class OnSubmit(val nickname: String, val jobId: Long) : EditProfileAction
}
