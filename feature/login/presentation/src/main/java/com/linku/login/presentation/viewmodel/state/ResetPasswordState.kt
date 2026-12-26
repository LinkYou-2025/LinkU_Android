package com.linku.login.presentation.viewmodel.state

import com.linku.core.domain.model.auth.LoginType
import com.linku.login.presentation.mvi.UiState

/**
 * 비밀번호 재설정 화면의 UI 상태
 *
 * @property email 사용자가 입력한 이메일 주소
 * @property isEmailValid 이메일 형식 유효성 여부 (버튼 활성화 조건)
 * @property isLoading API 요청 진행 중 여부 (버튼 비활성화 + 딤처리)
 * @property showSuccessDialog 메일 발송 성공 시 다이얼로그 표시 여부
 * @property error 서버 응답 실패 시 표시할 에러 메시지
 * @property socialAlertProviders 입력한 이메일이 이미 소셜 로그인으로 가입된 계정인 경우 해당 제공자 목록(카카오/구글, 둘 다 가입했으면 2개). 비어 있으면 alert를 노출하지 않음. (error와 별개의 케이스)
 * @property showNotRegisteredAlert 입력한 이메일이 아예 가입되지 않은 계정인 경우(404) true. 회원가입 안내 alert 노출용, socialAlertProviders와 별개의 케이스.
 */
internal data class ResetPasswordState(
    val email: String = "",
    val isEmailValid: Boolean = false,
    val isLoading: Boolean = false,
    val showSuccessDialog: Boolean = false,
    val error: String? = null,
    val socialAlertProviders: List<LoginType> = emptyList(),
    val showNotRegisteredAlert: Boolean = false
) : UiState