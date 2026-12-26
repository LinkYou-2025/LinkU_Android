package com.linku.login.presentation.viewmodel.state

import com.linku.login.presentation.model.SignUpForm
import com.linku.login.presentation.model.SignUpStatus

/**
 * SignUpViewModel이 UI 레이어로 내려보낼 최종 종합 UI 상태 가방
 *
 * @property signUpForm 회원가입 전 단계에서 입력한 값
 * @property passwordStep 비밀번호 단계의 규칙 충족 상태
 * @property nicknameStep 닉네임 단계의 검사 상태
 * @property signUpStatus 회원가입 요청의 진행 상태. 요청 중에는 완료 버튼을 비활성화하는 데 사용
 */
internal data class SignUpState(
    val signUpForm: SignUpForm = SignUpForm(),
    val passwordStep: PasswordStepState = PasswordStepState(),
    val nicknameStep: NicknameStepState = NicknameStepState(),
    val signUpStatus: SignUpStatus = SignUpStatus.Idle,
)
