package com.linku.login.presentation.viewmodel.state

import com.linku.core.domain.model.auth.LoginType
import com.linku.core.presentation.text.UiText

/**
 * 이메일 인증 화면의 UI 상태를 통제하는 데이터 가방입니다.
 *
 * @property email 입력된 이메일 주소. (이메일 텍스트 필드 바인딩)
 * @property code 입력된 6자리 인증 코드. (인증번호 텍스트 필드 바인딩)
 * @property isCodeSent 인증번호 발송 완료 여부. (true일 때 인증번호 입력 슬롯 노출)
 * @property timer 인증 만료까지 남은 시간(초). (타이머 텍스트 뷰 표시용)
 * @property isLoading 네트워크 통신 중 여부. (프로그레스 바 노출 및 버튼 중복 클릭 방지)
 * @property emailError 이메일 유효성 및 전송 실패 에러 문구. (이메일 필드 하단 에러 텍스트)
 * @property codeError 인증 코드 검증 실패 및 시간 만료 에러 문구. (인증 필드 하단 에러 텍스트)
 * @property isCodeExpired [codeError]가 "시간 만료"로 인해 발생했는지 여부. (재요청 버튼 문구를 "다시요청"/"재요청"으로 구분하는 데 사용)
 * @property isVerifySuccess 이메일 최종 인증 성공 여부. (true면 이 단계로 돌아왔을 때 다시 인증하지 않고 다음 단계로 넘어감)
 * @property failureToastMessage 인증 실패 안내 및 횟수 초과 경고 메시지. (스낵바/토스트 노출용)
 * @property verificationFailCount 인증 코드 누적 실패 횟수. (5회 제한 조건 검증용)
 * @property socialAlertProviders 인증 코드 발송 요청한 이메일이 이미 소셜 로그인으로 가입된 계정인 경우 해당 제공자 목록(카카오/구글, 둘 다 가입했으면 2개). 비어 있으면 alert를 노출하지 않음. (emailError/codeError와 별개의 케이스)
 */
internal data class EmailAuthState(
    val email: String = "",
    val code: String = "",
    val isCodeSent: Boolean = false,
    val timer: Int = 0,
    val isLoading: Boolean = false,
    val emailError: UiText? = null,
    val codeError: UiText? = null,
    val isCodeExpired: Boolean = false,
    val isVerifySuccess: Boolean = false,
    val failureToastMessage: String? = null,
    val verificationFailCount: Int = 0,
    val socialAlertProviders: List<LoginType> = emptyList()
)

/**
 * 이메일 인증 화면에서 사용자의 액션에 의해 ViewModel에 전달하는 입력 명세서입니다.
 *
 * @property EmailChanged 이메일 입력창의 텍스트가 변경될 때 발생.
 * @property CodeChanged 인증번호 입력창의 텍스트가 변경될 때 발생. (최대 6자리)
 * @property SendCodeClicked [인증번호 발송] 또는 [재발송] 버튼을 눌렀을 때 발생.
 * @property VerifyCodeClicked 인증하기 버튼을 눌렀을 때 발생.
 * @property ClearStatus 약관 동의를 마치고 인증을 새로 시작할 때 발생. 기존 입력과 타이머를 초기화함.
 * @property ToastShown 실패 토스트/스낵바 노출이 완료되어 메시지를 비울 때 발생.
 * @property SocialAccountAlertConfirmed 이미 소셜 로그인으로 가입된 계정이라는 안내 alert의 확인 버튼을 눌렀을 때 발생.
 */
internal sealed interface EmailAuthAction {
    data class EmailChanged(val email: String) : EmailAuthAction
    data class CodeChanged(val code: String) : EmailAuthAction
    object SendCodeClicked : EmailAuthAction
    object VerifyCodeClicked : EmailAuthAction
    object ClearStatus : EmailAuthAction
    object ToastShown : EmailAuthAction
    object SocialAccountAlertConfirmed : EmailAuthAction
}

/** 이메일 인증 요청의 결과로 한 번만 처리할 이벤트입니다. */
internal sealed interface EmailAuthEvent {
    data class NavigateToPassword(val verifiedEmail: String) : EmailAuthEvent
    data class ShowToast(val message: UiText) : EmailAuthEvent
    object NavigateToLogin : EmailAuthEvent
}