package com.linku.login.presentation.viewmodel

import android.util.Patterns
import androidx.lifecycle.viewModelScope
import com.linku.core.domain.model.auth.PasswordResetError
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.onFailure
import com.linku.core.domain.result.onSuccess
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.core.presentation.text.UiText
import com.linku.core.presentation.text.toUiText
import com.linku.login.domain.usecase.SendPasswordResetEmailUseCase
import com.linku.login.presentation.R
import com.linku.login.presentation.viewmodel.state.ResetPasswordAction
import com.linku.login.presentation.viewmodel.state.ResetPasswordEvent
import com.linku.login.presentation.viewmodel.state.ResetPasswordState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 비밀번호 재설정 화면의 ViewModel
 *
 * - 이메일 입력 및 유효성 검사
 * - 메일 발송 API 호출
 * - 안내 alert 확인 시 [ResetPasswordEvent.NavigateToLogin] 발행
 *
 * @param sendPasswordResetEmailUseCase 비밀번호 재설정 메일 발송을 요청
 */
@HiltViewModel
internal class ResetPasswordViewModel @Inject constructor(
    private val sendPasswordResetEmailUseCase: SendPasswordResetEmailUseCase
) : BaseViewModel<ResetPasswordState, ResetPasswordAction, ResetPasswordEvent>(ResetPasswordState()) {

    override fun onAction(action: ResetPasswordAction) {
        when (action) {
            is ResetPasswordAction.EmailChanged -> onEmailChanged(action.email)
            ResetPasswordAction.SendEmailClicked -> onSendEmailClicked()
            ResetPasswordAction.SocialAccountAlertConfirmed -> onSocialAccountAlertConfirmed()
            ResetPasswordAction.NotRegisteredAlertConfirmed -> onNotRegisteredAlertConfirmed()
        }
    }

    /**
     * 이메일 입력값 변경 시 호출
     * 이메일 형식 유효성을 함께 갱신하고 기존 에러를 초기화함
     */
    private fun onEmailChanged(email: String) {
        updateState {
            copy(
                email = email,
                isEmailValid = Patterns.EMAIL_ADDRESS.matcher(email).matches(),
                error = null
            )
        }
    }

    /**
     * 메일 보내기 버튼 클릭 시 호출
     * 성공 시 성공 다이얼로그 표시, 실패 시 에러 메시지 표시
     */
    private fun onSendEmailClicked() {
        if (state.value.isLoading) return

        viewModelScope.launch {
            updateState { copy(isLoading = true, error = null) }

            sendPasswordResetEmailUseCase(state.value.email)
                .onSuccess {
                    updateState { copy(isLoading = false, showSuccessDialog = true) }
                }
                .onFailure { error ->
                    when (error) {
                        // 이미 소셜 로그인으로 가입된 이메일은 발송 실패 문구 대신 별도의
                        // alert로 소셜 로그인을 안내함.
                        is PasswordResetError.SocialAccount ->
                            updateState { copy(isLoading = false, socialAlertProviders = error.providers) }

                        // 아예 가입되지 않은 이메일도 발송 실패 문구 대신 회원가입 안내 alert로 분기함.
                        PasswordResetError.NotRegistered ->
                            updateState { copy(isLoading = false, showNotRegisteredAlert = true) }

                        is PasswordResetError.Data ->
                            updateState { copy(isLoading = false, error = error.error.toResetMailText()) }
                    }
                }
        }
    }

    /** 원인을 구분할 수 없는 실패는 이메일을 다시 확인하도록 안내합니다. */
    private fun DataError.toResetMailText(): UiText = when (this) {
        DataError.Network.REJECTED, DataError.Network.UNKNOWN ->
            UiText.StringResource(R.string.login_reset_mail_send_failed)

        else -> toUiText()
    }

    /**
     * 소셜 계정 안내 alert의 확인 버튼 클릭 시 호출
     * 소셜 로그인이 가능한 LoginScreen으로 이동
     */
    private fun onSocialAccountAlertConfirmed() {
        updateState { copy(socialAlertProviders = emptyList()) }
        sendEvent(ResetPasswordEvent.NavigateToLogin)
    }

    /**
     * 회원가입 안내 alert(가입되지 않은 이메일)의 확인 버튼 클릭 시 호출
     * 소셜/이메일 로그인을 모두 선택할 수 있는 LoginScreen으로 이동
     */
    private fun onNotRegisteredAlertConfirmed() {
        updateState { copy(showNotRegisteredAlert = false) }
        sendEvent(ResetPasswordEvent.NavigateToLogin)
    }
}