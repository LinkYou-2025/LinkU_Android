package com.linku.login.presentation.viewmodel.state

/** 비밀번호 재설정 화면에서 ViewModel에 처리를 맡기는 사용자 입력입니다. */
sealed interface ResetPasswordAction {
    /** 이메일 입력창의 텍스트 변경 */
    data class EmailChanged(val email: String) : ResetPasswordAction

    /** 메일 보내기 버튼 클릭 */
    data object SendEmailClicked : ResetPasswordAction

    /** 소셜 계정 안내 alert 확인 */
    data object SocialAccountAlertConfirmed : ResetPasswordAction

    /** 가입되지 않은 이메일 안내 alert 확인 */
    data object NotRegisteredAlertConfirmed : ResetPasswordAction
}
