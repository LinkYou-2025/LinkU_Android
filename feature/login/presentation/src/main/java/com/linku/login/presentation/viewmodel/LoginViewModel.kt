package com.linku.login.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.linku.login.presentation.error.toLoginErrorType
import com.linku.core.domain.model.LoginResult
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.login.presentation.model.LoginErrorType
import com.linku.login.presentation.model.LoginStatus
import com.linku.login.domain.usecase.ClearAuthSessionUseCase
import com.linku.login.domain.usecase.EmailLoginOutcome
import com.linku.login.domain.usecase.LoginWithEmailUseCase
import com.linku.login.domain.usecase.RecoverAccountOutcome
import com.linku.login.domain.usecase.RecoverAccountUseCase
import com.linku.login.presentation.viewmodel.state.LoginAction
import com.linku.login.presentation.viewmodel.state.LoginEvent
import com.linku.login.presentation.viewmodel.state.LoginState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import timber.log.Timber

/**
 * 이메일 로그인과 탈퇴 유예기간 계정의 복구를 처리하는 ViewModel입니다.
 *
 * @param loginWithEmailUseCase 이메일과 비밀번호로 로그인을 요청
 * @param recoverAccountUseCase 탈퇴 유예기간 계정을 복구
 * @param clearAuthSessionUseCase 임시로 저장한 인증 정보를 정리
 */
@HiltViewModel
open class LoginViewModel @Inject constructor(
    private val loginWithEmailUseCase: LoginWithEmailUseCase,
    private val recoverAccountUseCase: RecoverAccountUseCase,
    private val clearAuthSessionUseCase: ClearAuthSessionUseCase,
) : BaseViewModel<LoginState, LoginAction, LoginEvent>(LoginState()) {

    // INACTIVE 로그인 응답을 복구 모달이 뜬 동안 임시로 들고 있는 값. "부활" 성공 시에만
    // 정식 세션 저장에 사용하고, 그 전까지는 정식 로그인 상태(LOGGED_IN)를 저장하지 않음.
    private var pendingRecoverLoginResult: LoginResult? = null

    override fun onAction(action: LoginAction) {
        when (action) {
            is LoginAction.EmailChanged -> onEmailChanged(action.email)
            is LoginAction.PasswordChanged -> onPasswordChanged(action.password)
            LoginAction.ClearInput -> clearInput()
            LoginAction.LoginClicked -> login()
            LoginAction.RecoverAccountClicked -> recoverAccount()
            LoginAction.KeepWithdrawnClicked -> keepWithdrawn()
            LoginAction.RecoverModalDismissed -> dismissRecoverModal()
        }
    }

    private fun onEmailChanged(email: String) {
        updateState { copy(email = email) }
        clearError()
    }

    private fun onPasswordChanged(password: String) {
        updateState { copy(password = password) }
        clearError()
    }

    private fun clearError() {
        if (state.value.loginStatus is LoginStatus.Error) {
            updateState { copy(loginStatus = LoginStatus.Idle) }
        }
    }

    /**
     * EmailLoginScreen을 벗어날 때(뒤로가기, 회원가입/비밀번호 재설정 이동 등) 호출됨.
     * loginViewModel은 auth_graph 전체에 스코프돼 있어 화면을 나가도 값이 그대로 남아있으므로,
     * 다시 이메일 로그인 화면에 들어왔을 때 이전에 입력했던 이메일/비밀번호가 보이지 않도록 초기화한다.
     */
    private fun clearInput() {
        updateState { copy(email = "", password = "", loginStatus = LoginStatus.Idle) }
    }

    /** 입력된 이메일과 비밀번호로 로그인을 요청합니다. 비어 있으면 요청하지 않고 오류를 표시합니다. */
    private fun login() {
        val email = state.value.email.trim()
        val password = state.value.password.trim()

        if (email.isBlank() || password.isBlank()) {
            updateState { copy(loginStatus = LoginStatus.Error(LoginErrorType.INVALID_CREDENTIALS)) }
            return
        }

        viewModelScope.launch {
            try {
                updateState { copy(loginStatus = LoginStatus.Loading) }
                Timber.tag(TAG).d("로그인 시도")

                when (val outcome = loginWithEmailUseCase(email, password)) {
                    is EmailLoginOutcome.RecoveryRequired -> {
                        // 탈퇴 유예기간 계정 -> 홈으로 보내지 않고 복구 여부를 묻는 모달을 띄움.
                        // 정식 로그인 상태(LOGGED_IN)를 저장하면 다음 실행 시 자동 로그인이 서버 상태를
                        // 재확인하지 않고 로컬 플래그만 보고 바로 홈으로 보내버리는 문제가 있어, 유스케이스가
                        // 복구 API 호출용 토큰만 임시 저장함.
                        Timber.tag(TAG).d("탈퇴 유예기간 계정 감지 - 복구 모달 노출")
                        pendingRecoverLoginResult = outcome.loginResult
                        // 인증 자체는 이미 끝났으므로 입력해둔 이메일/비밀번호는 화면에 남겨두지 않음
                        // (로그아웃 후 다시 이 화면에 들어와도 이전 입력값이 남아있지 않도록).
                        updateState {
                            copy(
                                loginStatus = LoginStatus.Idle,
                                email = "",
                                password = ""
                            )
                        }
                        sendEvent(LoginEvent.ShowRecoverModal)
                    }

                    is EmailLoginOutcome.Authenticated -> {
                        val loginResult = outcome.loginResult
                        Timber.tag(TAG).d("인증 토큰 및 유저 ID 저장 완료 (ID: ${loginResult.userId})")

                        // 성공 상태 -> MainApp에서 isLoggedIn Flow 변화를 감지해 홈으로 이동하게 함.
                        // 인증에 사용한 이메일/비밀번호도 화면에서 지움 (재진입 시 이전 입력값 노출 방지).
                        updateState {
                            copy(
                                loginStatus = LoginStatus.Success(loginResult),
                                email = "",
                                password = ""
                            )
                        }
                        sendEvent(LoginEvent.LoginSuccess)
                    }
                }

            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Timber.tag(TAG).e(exception, "로그인 실패")
                updateState { copy(loginStatus = LoginStatus.Error(exception.toLoginErrorType())) }
            }
        }
    }

    /**
     * 복구 모달에서 "계정 복구"를 선택했을 때 호출됨. 로그인 응답으로 이미 저장된
     * 복구 전용 accessToken을 이용해 `users/recover`를 호출하고, 성공하면 정상 로그인과
     * 동일하게 홈으로 이동시킴.
     */
    private fun recoverAccount() {
        viewModelScope.launch {
            val outcome = recoverAccountUseCase(
                consumePendingUserId = {
                    // 복구 응답을 기다리는 동안 모달이 닫혔는지 응답 이후에 확인하고, 보류 상태를 해제함.
                    val pendingResult = pendingRecoverLoginResult
                    pendingRecoverLoginResult = null
                    pendingResult?.userId
                }
            )

            when (outcome) {
                RecoverAccountOutcome.Recovered -> {
                    Timber.tag(TAG).d("계정 복구 성공")
                    sendEvent(LoginEvent.LoginSuccess)
                }

                RecoverAccountOutcome.Ignored -> Unit

                is RecoverAccountOutcome.Failed -> {
                    Timber.tag(TAG).e(outcome.error, "계정 복구 실패 (유예기간 만료 등)")
                    updateState { copy(loginStatus = LoginStatus.Error(LoginErrorType.INACTIVE_USER_ERROR)) }
                }
            }
        }
    }

    /**
     * 복구 모달에서 "탈퇴 유지"를 선택했을 때 호출됨. 임시 저장해둔 복구 전용 토큰을
     * 지우고 로그인 화면에 그대로 남김.
     */
    private fun keepWithdrawn() {
        viewModelScope.launch {
            pendingRecoverLoginResult = null
            clearAuthSessionUseCase()
        }
    }

    /** 복구 모달을 아무 선택 없이 닫았을 때(외부 영역 클릭 등) 호출됨. 임시 저장된 복구 전용
     * 토큰이 계속 남아있으면 이후 다른 API 호출에 잘못 붙을 수 있어 함께 정리함. */
    private fun dismissRecoverModal() {
        viewModelScope.launch {
            pendingRecoverLoginResult = null
            clearAuthSessionUseCase()
        }
    }

    companion object {
        private const val TAG = "LoginViewModel"
    }

}
