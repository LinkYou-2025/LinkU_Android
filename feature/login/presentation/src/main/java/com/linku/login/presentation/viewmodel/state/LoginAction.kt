package com.linku.login.presentation.viewmodel.state

/** 이메일 로그인 화면에서 ViewModel에 처리를 맡기는 사용자 입력입니다. */
sealed interface LoginAction {
    /** 이메일 입력창의 텍스트 변경 */
    data class EmailChanged(val email: String) : LoginAction

    /** 비밀번호 입력창의 텍스트 변경 */
    data class PasswordChanged(val password: String) : LoginAction

    /** 화면을 벗어날 때 입력값 초기화 */
    data object ClearInput : LoginAction

    /** 로그인 버튼 클릭 */
    data object LoginClicked : LoginAction

    /** 복구 모달에서 "계정 복구" 선택 */
    data object RecoverAccountClicked : LoginAction

    /** 복구 모달에서 "탈퇴 유지" 선택 */
    data object KeepWithdrawnClicked : LoginAction

    /** 복구 모달을 아무 선택 없이 닫음 */
    data object RecoverModalDismissed : LoginAction
}
