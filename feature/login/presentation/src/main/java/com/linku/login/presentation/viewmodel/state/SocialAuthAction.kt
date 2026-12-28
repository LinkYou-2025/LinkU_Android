package com.linku.login.presentation.viewmodel.state

import com.linku.core.domain.model.auth.Gender
import com.linku.core.domain.model.auth.Interest
import com.linku.core.domain.model.auth.Job
import com.linku.core.domain.model.auth.LoginType
import com.linku.core.domain.model.auth.Purpose

/** 소셜 로그인과 소셜 가입의 여러 단계에서 ViewModel에 처리를 맡기는 입력입니다. */
sealed interface SocialAuthAction {
    /** 카카오 SDK 인증 성공. 서버 로그인에 쓸 액세스 토큰을 전달 */
    data class KakaoAuthenticated(val token: String) : SocialAuthAction

    /** 구글 인증 성공. 서버 로그인에 쓸 ID 토큰을 전달 */
    data class GoogleAuthenticated(val token: String) : SocialAuthAction

    /** 카카오나 구글의 인증 절차 자체가 실패. 사용자가 취소한 경우는 제외 */
    data object SocialAuthenticationFailed : SocialAuthAction

    /** 복구 모달에서 "계정 복구" 선택 */
    data object RecoverAccountClicked : SocialAuthAction

    /** 복구 모달에서 "탈퇴 유지" 선택 */
    data object KeepWithdrawnClicked : SocialAuthAction

    /** 복구 모달을 아무 선택 없이 닫음 */
    data object RecoverModalDismissed : SocialAuthAction

    /** 이용약관 동의 변경 */
    data class AgreeTermsChanged(val agree: Boolean) : SocialAuthAction

    /** 개인정보 처리방침 동의 변경 */
    data class AgreePrivacyChanged(val agree: Boolean) : SocialAuthAction

    /** 마케팅 수신 동의 변경 */
    data class AgreeMarketingChanged(val agree: Boolean) : SocialAuthAction

    /** 닉네임 입력창의 텍스트 변경 */
    data class NicknameChanged(val nickname: String) : SocialAuthAction

    /** 성별 선택 */
    data class GenderChanged(val gender: Gender) : SocialAuthAction

    /** 직업 선택 */
    data class JobChanged(val job: Job) : SocialAuthAction

    /** 목적 선택 또는 해제 */
    data class PurposeToggled(val purpose: Purpose) : SocialAuthAction

    /** 관심사 선택 또는 해제 */
    data class InterestToggled(val interest: Interest) : SocialAuthAction

    /**
     * 필수 약관에 동의하고 소셜 가입을 시작
     *
     * @property socialToken 로그인 단계에서 받은 임시 토큰
     * @property loginType 인증에 사용한 소셜 공급자
     */
    data class SignUpStarted(
        val socialToken: String,
        val loginType: LoginType,
    ) : SocialAuthAction

    /** 관심사 단계의 "완료" 클릭. 소셜 가입 완료를 요청 */
    data object CompleteProfileClicked : SocialAuthAction
}
