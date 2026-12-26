package com.linku.login.presentation.viewmodel.state

import com.linku.login.presentation.model.LoginState
import com.linku.login.presentation.mvi.UiState

/**
 * 로그인 화면에서 쓸 상태
 */
internal data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val loginState: LoginState = LoginState.Idle
) : UiState