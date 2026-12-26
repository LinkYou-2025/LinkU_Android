package com.linku.login.presentation.viewmodel.state

/**
 * 비밀번호 재설정 화면에서 한 번만 처리할 이벤트
 *
 * - [ShowError] 메일 발송 실패 시 에러 메시지 표시 (토스트 등)
 * - [NavigateToLogin] 소셜 계정 또는 미가입 이메일 안내 alert 확인 시 LoginScreen으로 이동
 */
sealed interface ResetPasswordEvent {
    data class ShowError(val message: String) : ResetPasswordEvent
    data object NavigateToLogin : ResetPasswordEvent
}
