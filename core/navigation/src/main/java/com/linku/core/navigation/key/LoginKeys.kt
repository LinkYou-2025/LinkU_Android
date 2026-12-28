package com.linku.core.navigation.key

import androidx.navigation3.runtime.NavKey
import com.linku.core.domain.model.auth.LoginType
import kotlinx.serialization.Serializable

/** 로그인 수단을 고르는 로그인 첫 화면. 로그인 흐름의 맨 아래에 항상 남아 있음 */
@Serializable
data object LoginKey : NavKey

/** 이메일 로그인 화면. 이메일 회원가입의 약관 동의 시트도 여기서 엶 */
@Serializable
data object EmailLoginKey : NavKey

/** 비밀번호 재설정 화면 */
@Serializable
data object ResetPasswordKey : NavKey

// ===== 이메일 회원가입 =====

/** 이메일 회원가입의 서비스 이용약관 상세 화면 */
@Serializable
data object SignUpServiceTermsKey : NavKey

/** 이메일 회원가입의 개인정보 처리방침 상세 화면 */
@Serializable
data object SignUpPrivacyTermsKey : NavKey

/** 이메일 회원가입의 마케팅 수신 동의 상세 화면 */
@Serializable
data object SignUpMarketingTermsKey : NavKey

/** 이메일 인증 단계 */
@Serializable
data object EmailVerificationKey : NavKey

/** 비밀번호 단계 */
@Serializable
data object SignUpPasswordKey : NavKey

/** 닉네임 단계 */
@Serializable
data object SignUpNicknameKey : NavKey

/** 성별 단계 */
@Serializable
data object SignUpGenderKey : NavKey

/** 직업 단계 */
@Serializable
data object SignUpJobKey : NavKey

/** 목적 단계 */
@Serializable
data object SignUpPurposeKey : NavKey

/** 관심사 단계. 여기서 가입을 요청함 */
@Serializable
data object SignUpInterestKey : NavKey

// ===== 소셜 회원가입 =====

/**
 * 소셜 회원가입의 약관 동의 화면. 이어지는 소셜 가입 단계는 항상 이 화면 위에 쌓임
 *
 * @property socialToken 가입을 마칠 때 보낼 소셜 토큰. 로그에 남기지 않음
 * @property loginType 처음 고른 로그인 수단
 */
@Serializable
data class SocialTermsKey(
    val socialToken: String,
    val loginType: LoginType,
) : NavKey {
    // 화면 구분자와 오류 메시지에 쓰이므로 토큰을 뺌
    override fun toString(): String = "SocialTermsKey(loginType=$loginType)"
}

/** 소셜 회원가입의 서비스 이용약관 상세 화면 */
@Serializable
data object SocialServiceTermsKey : NavKey

/** 소셜 회원가입의 개인정보 처리방침 상세 화면 */
@Serializable
data object SocialPrivacyTermsKey : NavKey

/** 소셜 회원가입의 마케팅 수신 동의 상세 화면 */
@Serializable
data object SocialMarketingTermsKey : NavKey

/** 소셜 회원가입의 닉네임 단계 */
@Serializable
data object SocialNicknameKey : NavKey

/** 소셜 회원가입의 성별 단계 */
@Serializable
data object SocialGenderKey : NavKey

/** 소셜 회원가입의 직업 단계 */
@Serializable
data object SocialJobKey : NavKey

/** 소셜 회원가입의 목적 단계 */
@Serializable
data object SocialPurposeKey : NavKey

/** 소셜 회원가입의 관심사 단계. 여기서 가입을 요청함 */
@Serializable
data object SocialInterestKey : NavKey
