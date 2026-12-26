package com.linku.login.presentation.viewmodel.state

import com.linku.core.domain.model.auth.Gender
import com.linku.core.domain.model.auth.Interest
import com.linku.core.domain.model.auth.Purpose

/** 이메일 회원가입의 여러 단계에서 ViewModel에 처리를 맡기는 사용자 입력입니다. */
internal sealed interface SignUpAction {
    /** 이메일 인증을 마침. 가입에 사용할 이메일을 전달 */
    data class EmailVerified(val email: String) : SignUpAction

    /** 이용약관 동의 변경 */
    data class AgreeTermsChanged(val agree: Boolean) : SignUpAction

    /** 개인정보 처리방침 동의 변경 */
    data class AgreePrivacyChanged(val agree: Boolean) : SignUpAction

    /** 마케팅 수신 동의 변경 */
    data class AgreeMarketingChanged(val agree: Boolean) : SignUpAction

    /** 비밀번호 입력창의 텍스트 변경 */
    data class PasswordChanged(val password: String) : SignUpAction

    /** 비밀번호 확인 입력창의 텍스트 변경 */
    data class ConfirmPasswordChanged(val confirmPassword: String) : SignUpAction

    /** 닉네임 입력창의 텍스트 변경 */
    data class NicknameChanged(val nickname: String) : SignUpAction

    /** 성별 선택 */
    data class GenderChanged(val gender: Gender) : SignUpAction

    /** 직업 선택. 서버에서 쓰는 직업 ID를 전달 */
    data class JobSelected(val jobId: Int) : SignUpAction

    /** 목적 선택 또는 해제 */
    data class PurposeToggled(val purpose: Purpose) : SignUpAction

    /** 관심사 선택 또는 해제 */
    data class InterestToggled(val interest: Interest) : SignUpAction

    /** 관심사 단계의 "다음" 클릭. 회원가입을 요청 */
    data object SignUpClicked : SignUpAction
}
