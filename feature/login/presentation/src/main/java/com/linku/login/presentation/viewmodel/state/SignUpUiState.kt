package com.linku.login.presentation.viewmodel.state

import com.linku.login.presentation.model.SignUpForm
import com.linku.login.presentation.mvi.UiState

/**
 * SignUpViewModel이 UI 레이어로 내려보낼 최종 종합 UI 상태 가방
 */
internal data class SignUpUiState(
    val signUpForm: SignUpForm = SignUpForm(),
    val passwordStep: PasswordStepState = PasswordStepState(),
    val nicknameStep: NicknameStepState = NicknameStepState(),
) : UiState

