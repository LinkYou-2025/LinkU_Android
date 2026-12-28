package com.linku.login.presentation.viewmodel

import android.util.Patterns
import androidx.lifecycle.viewModelScope
import com.linku.core.domain.model.auth.EmailCodeError
import com.linku.core.domain.model.auth.EmailVerifyError
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.onFailure
import com.linku.core.domain.result.onSuccess
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.core.presentation.text.UiText
import com.linku.core.presentation.text.toUiText
import com.linku.login.domain.usecase.SendEmailCodeUseCase
import com.linku.login.domain.usecase.VerifyEmailCodeUseCase
import com.linku.login.presentation.R
import com.linku.login.presentation.viewmodel.state.EmailAuthAction
import com.linku.login.presentation.viewmodel.state.EmailAuthEvent
import com.linku.login.presentation.viewmodel.state.EmailAuthState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject
import androidx.annotation.StringRes

/**
 * 회원가입에 쓸 이메일의 인증 코드를 보내고 확인하는 ViewModel입니다.
 *
 * 이메일 로그인 화면이 가지며, 인증 단계를 벗어났다가 돌아와도 입력이 유지됩니다.
 *
 * @param sendEmailCodeUseCase 인증 코드 발송을 요청
 * @param verifyEmailCodeUseCase 입력한 인증 코드의 확인을 요청
 */
@HiltViewModel
internal class SharedEmailAuthViewModel @Inject constructor(
    private val sendEmailCodeUseCase: SendEmailCodeUseCase,
    private val verifyEmailCodeUseCase: VerifyEmailCodeUseCase,
) : BaseViewModel<EmailAuthState, EmailAuthAction, EmailAuthEvent>(EmailAuthState()) {

    private var timerJob: Job? = null

    override fun onAction(action: EmailAuthAction) {
        when (action) {
            is EmailAuthAction.EmailChanged -> handleEmailChanged(action.email)
            is EmailAuthAction.CodeChanged -> handleCodeChanged(action.code)
            is EmailAuthAction.SendCodeClicked -> sendEmailCode()
            is EmailAuthAction.VerifyCodeClicked -> verifyEmailCode()
            is EmailAuthAction.ClearStatus -> resetAll()
            is EmailAuthAction.ToastShown -> handleToastShown()
            is EmailAuthAction.SocialAccountAlertConfirmed -> handleSocialAccountAlertConfirmed()
        }
    }

    private fun handleSocialAccountAlertConfirmed() {
        updateState { copy(socialAlertProviders = emptyList()) }
        sendEvent(EmailAuthEvent.NavigateToLogin)
    }

    private fun handleToastShown() {
        updateState { copy(failureToastMessage = null) }
    }

    private fun handleEmailChanged(newEmail: String) {
        updateState { copy(email = newEmail, emailError = null) }
    }

    private fun handleCodeChanged(newCode: String) {
        if (newCode.length <= 6) {
            updateState { copy(code = newCode, codeError = null, isCodeExpired = false) }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var currentTimer = 180
            updateState {
                copy(
                    timer = currentTimer,
                    isCodeSent = true,
                    verificationFailCount = 0,
                    codeError = null,
                    isCodeExpired = false,
                    isVerifySuccess = false
                )
            }

            while (currentTimer > 0) {
                delay(1000)
                currentTimer--
                updateState { copy(timer = currentTimer) }
            }
            updateState {
                copy(
                    codeError = UiText.StringResource(R.string.login_email_code_expired),
                    isCodeExpired = true
                )
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        updateState { copy(timer = 0) }
    }

    /** 이메일 인증 코드 전송 및 재발송 */
    private fun sendEmailCode() {
        val email = state.value.email.trim()
        // 이미 코드가 발송된 상태(=코드 입력 화면)에서 다시 호출되면 재요청/다시요청 버튼에 의한 재발송임.
        val isResend = state.value.isCodeSent

        // 버튼에서 막고 있기는 한데 그래도 혹시 모르는 방어 코드
        if (email.isBlank()) {
            updateState { copy(emailError = UiText.StringResource(R.string.login_email_required)) }
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            updateState { copy(emailError = UiText.StringResource(R.string.login_email_invalid_format)) }
            return
        }

        viewModelScope.launch {
            updateState {
                copy(
                    isLoading = true,
                    emailError = null,
                    code = "",
                    codeError = null,
                    isCodeExpired = false,
                    verificationFailCount = 0
                )
            }

            sendEmailCodeUseCase(email)
                .onSuccess {
                    updateState { copy(isLoading = false) }
                    startTimer()
                }
                .onFailure { error ->
                    val uiMessage = when (error) {
                        // 소셜 로그인으로 이미 가입된 이메일은 인증 코드 발송 실패 문구 대신
                        // 별도의 alert로 소셜 로그인을 안내해야 하므로 여기서 끝냄.
                        is EmailCodeError.SocialAccount -> {
                            updateState { copy(isLoading = false, socialAlertProviders = error.providers) }
                            return@onFailure
                        }

                        EmailCodeError.AlreadyRegistered ->
                            UiText.StringResource(R.string.login_email_already_registered)

                        is EmailCodeError.Data ->
                            error.error.toConnectionText(R.string.login_email_code_send_failed)
                    }

                    // 재발송(isResend=true)은 코드 입력 화면이라 emailError 텍스트가 화면에 렌더링되지 않으므로
                    // (EmailVerificationScreen에서 emailError는 이메일 입력 단계에서만 표시됨) 토스트로 알림.
                    if (isResend) {
                        updateState { copy(isLoading = false) }
                        sendEvent(EmailAuthEvent.ShowToast(uiMessage))
                    } else {
                        updateState { copy(isLoading = false, emailError = uiMessage) }
                    }
                }
        }
    }


    /** 이메일 인증 코드 검증 */
    private fun verifyEmailCode() {
        val email = state.value.email.trim()
        val code = state.value.code.trim()

        // 인증을 마친 뒤 뒤로 돌아온 경우. 쓴 코드로는 다시 인증할 수 없으므로 바로 다음 단계로 이동
        if (state.value.isVerifySuccess) {
            sendEvent(EmailAuthEvent.NavigateToPassword(email))
            return
        }

        // 인증 코드 누락 방어
        if (code.isBlank()) {
            updateState { copy(codeError = UiText.StringResource(R.string.login_email_code_required), isCodeExpired = false) }
            return
        }

        // 타이머 만료시 서버 요청 차단
        if (state.value.timer <= 0) {
            updateState {
                copy(
                    codeError = UiText.StringResource(R.string.login_email_code_expired),
                    isCodeExpired = true
                )
            }
            return
        }

        viewModelScope.launch {
            updateState { copy(isLoading = true, codeError = null, isCodeExpired = false) }

            verifyEmailCodeUseCase(email, code)
                .onSuccess {
                    stopTimer()
                    updateState { copy(isLoading = false, isVerifySuccess = true) }
                    sendEvent(EmailAuthEvent.NavigateToPassword(email))
                }
                .onFailure { error ->
                    if (error is EmailVerifyError.Expired) {
                        // 로컬 타이머보다 서버가 먼저 만료를 감지한 경우. 로컬 타이머 만료(startTimer())와
                        // 동일한 문구/상태로 처리함 - 틀린 코드로 인한 실패가 아니므로 실패 횟수는 안 늘리고
                        // 토스트도 안 띄움(로컬 타이머 만료 때도 토스트 없이 인라인+재요청 버튼 상태 전환만 함).
                        updateState {
                            copy(
                                isLoading = false,
                                codeError = UiText.StringResource(R.string.login_email_code_expired),
                                isCodeExpired = true
                            )
                        }
                        return@onFailure
                    }

                    // 코드가 틀렸으면 토스트에 누적 횟수를 함께 안내하고, 그 외에는 요청이 실패한 원인을 알림
                    val emailFailCount = state.value.verificationFailCount + 1
                    val dataError = (error as? EmailVerifyError.Data)?.error
                    updateState {
                        copy(
                            isLoading = false,
                            codeError = dataError?.toUiText()
                                ?: UiText.StringResource(R.string.login_email_code_mismatch),
                            isCodeExpired = false,
                            verificationFailCount = emailFailCount
                        )
                    }
                    val toastMessage = dataError?.toConnectionText(R.string.login_email_code_verify_failed)
                        ?: UiText.StringResource(
                            R.string.login_email_code_mismatch_count,
                            listOf(emailFailCount)
                        )
                    sendEvent(EmailAuthEvent.ShowToast(toastMessage))
                }
        }
    }

    /**
     * 연결 문제는 그 원인을 알리고, 나머지는 요청별 문구로 안내합니다.
     *
     * @param fallbackRes 연결과 관계없는 실패에 쓸 문자열 리소스
     */
    private fun DataError.toConnectionText(@StringRes fallbackRes: Int): UiText = when (this) {
        DataError.Network.NO_INTERNET, DataError.Network.TIMEOUT -> toUiText()
        else -> UiText.StringResource(fallbackRes)
    }

    private fun resetAll() {
        stopTimer()
        updateState { EmailAuthState() }
    }

    override fun onCleared() {
        super.onCleared()
        stopTimer()
    }
}