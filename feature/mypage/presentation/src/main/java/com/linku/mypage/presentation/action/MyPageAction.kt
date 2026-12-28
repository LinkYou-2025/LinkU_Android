package com.linku.mypage.presentation.action

/** 마이페이지 첫 화면과 하위 화면이 `SharedMyPageViewModel`에 처리를 맡기는 입력입니다. */
internal sealed interface MyPageAction {

    /** 첫 화면에 들어오거나 하위 화면에서 돌아와 사용자 정보와 읽지 않은 알림을 갱신할 때 보냅니다. */
    data object OnEnter : MyPageAction

    /** 하위 화면에 들어왔을 때 보냅니다. 사용자 정보를 이미 알고 있으면 다시 조회하지 않습니다. */
    data object OnSubScreenEnter : MyPageAction

    /** 로그아웃을 확인했을 때 보냅니다. */
    data object OnLogoutConfirm : MyPageAction

    /**
     * 회원 탈퇴를 확인했을 때 보냅니다.
     *
     * @property reason 고르거나 입력한 탈퇴 사유
     */
    data class OnWithdrawalConfirm(val reason: String) : MyPageAction
}
