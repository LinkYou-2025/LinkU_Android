package com.linku.login.presentation.viewmodel.state

import com.linku.login.presentation.model.LoginStatus

/**
 * 로그인 화면에서 쓸 상태
 *
 * @property email 입력된 이메일 주소
 * @property password 입력된 비밀번호. 로그로 남기지 않음
 * @property loginStatus 로그인 요청의 진행 상태. 실패하면 오류 문구를 고르는 데 사용
 */
data class LoginState(
    val email: String = "",
    val password: String = "",
    val loginStatus: LoginStatus = LoginStatus.Idle
)
