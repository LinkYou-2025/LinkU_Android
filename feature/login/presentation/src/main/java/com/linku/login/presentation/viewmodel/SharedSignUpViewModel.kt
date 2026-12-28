package com.linku.login.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.linku.core.domain.analytics.AnalyticsEvent
import com.linku.core.domain.analytics.SignUpMethod
import com.linku.core.domain.error.ApiError
import com.linku.core.domain.error.AppError
import com.linku.core.domain.model.auth.Gender
import com.linku.core.domain.model.auth.Interest
import com.linku.core.domain.model.auth.NicknameCheckState
import com.linku.core.domain.model.auth.Purpose
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.login.presentation.model.SignUpForm
import com.linku.login.presentation.model.SignUpStatus
import com.linku.login.domain.usecase.CheckNicknameUseCase
import com.linku.login.domain.usecase.SignUpWithEmailUseCase
import com.linku.core.domain.analytics.AnalyticsLogger
import com.linku.login.presentation.viewmodel.state.SignUpAction
import com.linku.login.presentation.viewmodel.state.SignUpEvent
import com.linku.login.presentation.viewmodel.state.SignUpState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import javax.inject.Inject
import timber.log.Timber

/**
 * 이메일 회원가입의 여러 단계에서 입력을 모으고 가입을 요청하는 ViewModel입니다.
 *
 * 이메일 로그인 화면이 가지며 모든 가입 단계가 함께 쓰므로 단계를 오가도 입력값이 유지됩니다.
 *
 * @param checkNicknameUseCase 닉네임 중복 여부를 확인
 * @param signUpWithEmailUseCase 회원가입을 요청하고 로그인 세션을 저장
 * @param analyticsLogger 회원가입 완료 이벤트를 기록
 */
@HiltViewModel
internal class SharedSignUpViewModel @Inject constructor(
    private val checkNicknameUseCase: CheckNicknameUseCase,
    private val signUpWithEmailUseCase: SignUpWithEmailUseCase,
    private val analyticsLogger: AnalyticsLogger,
) : BaseViewModel<SignUpState, SignUpAction, SignUpEvent>(SignUpState()) {

    // 상수 분리
    companion object {
        private const val NICKNAME_DEBOUNCE_TIME = 500L // 0.5초 동안 입력이 없는 경우.
        private const val MAX_NICKNAME_LENGTH = 6 // 닉네임은 6글자 이하
    }

    // 닉네임 중복 체크 파이프라인(과잉 호출되지 않도록)
    private val nicknameQuery = MutableStateFlow("")

    // 화면이 읽지 않는 중복 요청 방지 플래그
    private val isSignUpInProgress = MutableStateFlow(false)

    init {
        @OptIn(FlowPreview::class)
        viewModelScope.launch {
            nicknameQuery
                .debounce(NICKNAME_DEBOUNCE_TIME) //0.5초 동안 입력 없으면
                .distinctUntilChanged()
                .filter { isValidNickname(it) }
                .collect { query ->
                    checkNickname(query) //서버에 물어봄
                }
        }
    }

    override fun onAction(action: SignUpAction) {
        when (action) {
            is SignUpAction.EmailVerified -> updateForm { it.copy(email = action.email) }
            is SignUpAction.AgreeTermsChanged -> updateForm { it.copy(agreeTerms = action.agree) }
            is SignUpAction.AgreePrivacyChanged -> updateForm { it.copy(agreePrivacy = action.agree) }
            is SignUpAction.AgreeMarketingChanged -> updateForm { it.copy(agreeMarketing = action.agree) }
            is SignUpAction.PasswordChanged -> onPasswordChanged(action.password)
            is SignUpAction.ConfirmPasswordChanged -> onConfirmPasswordChanged(action.confirmPassword)
            is SignUpAction.NicknameChanged -> onNicknameChanged(action.nickname)
            is SignUpAction.GenderChanged -> updateForm { it.copy(gender = action.gender) }
            is SignUpAction.JobSelected -> updateForm { it.copy(jobId = action.jobId) }
            is SignUpAction.PurposeToggled -> togglePurpose(action.purpose)
            is SignUpAction.InterestToggled -> toggleInterest(action.interest)
            SignUpAction.SignUpClicked -> signUp()
        }
    }

    // 공통 데이터
    private fun updateForm(update: (SignUpForm) -> SignUpForm) {
        updateState {
            copy(signUpForm = update(signUpForm))
        }
    }

    // 비밀번호 확인 + 폼 전달
    private fun onPasswordChanged(password: String) {
        updateState {
            val updatedForm = signUpForm.copy(password = password)

            val isLengthValid = password.length in 8..20
            val isComplex = password.any { it.isDigit() } &&
                    password.any { it.isLetter() } &&
                    password.any { !it.isLetterOrDigit() }
            val isPassValid = isLengthValid && isComplex
            val match = password == passwordStep.confirmPassword

            copy(
                signUpForm = updatedForm,
                passwordStep = passwordStep.copy(
                    isLengthValid = isLengthValid,
                    isComplex = isComplex,
                    doPasswordsMatch = match,
                    isPasswordValid = isPassValid,
                    canProceed = isPassValid && match
                )
            )
        }
    }

    private fun onConfirmPasswordChanged(confirmPassword: String) {
        updateState {
            val match = signUpForm.password == confirmPassword

            copy(
                passwordStep = passwordStep.copy(
                    confirmPassword = confirmPassword,
                    doPasswordsMatch = match,
                    canProceed = passwordStep.isPasswordValid && match
                )
            )
        }
    }


    // 닉네임 유효성 검사
    private fun isValidNickname(input: String): Boolean {
        return input.isNotBlank() &&
                input.length in 1..MAX_NICKNAME_LENGTH &&
                input.matches(Regex("^[가-힣a-zA-Z]+$"))
    }


    // 닉네임 관련 로직
    private fun onNicknameChanged(nickname: String) {
        if (nickname == state.value.signUpForm.nickname) return

        val isValid = isValidNickname(nickname)

        updateState {
            copy(
                signUpForm = signUpForm.copy(nickname = nickname),
                nicknameStep = nicknameStep.copy(
                    isNicknameValid = isValid,
                    nicknameCheckState = NicknameCheckState.Idle
                )
            )
        }

        if (isValid) {
            nicknameQuery.value = nickname
        }
    }

    // 닉네임 중복 체크
    private fun checkNickname(nickname: String) {
        viewModelScope.launch {
            updateState {
                copy(nicknameStep = nicknameStep.copy(nicknameCheckState = NicknameCheckState.Checking))
            }
            checkNicknameUseCase(nickname).foldApp(
                onSuccess = {
                    updateState {
                        copy(nicknameStep = nicknameStep.copy(nicknameCheckState = NicknameCheckState.Available))
                    }
                },
                onFailure = { error ->
                    val nextCheckState = when (error) {
                        is ApiError.User.DuplicateNickname -> NicknameCheckState.Duplicated
                        else -> NicknameCheckState.Error(error.displayMessage)
                    }
                    updateState {
                        copy(nicknameStep = nicknameStep.copy(nicknameCheckState = nextCheckState))
                    }
                    Timber.tag("SharedSignUpViewModel").e(error, "닉네임 중복 체크 실패")
                }
            )
        }
    }

    // 목적 설정 단계
    private fun togglePurpose(purpose: Purpose) {
        updateState {
            val currentList = signUpForm.purposeList
            val updatedList = if (currentList.contains(purpose)) {
                currentList - purpose
            } else {
                currentList + purpose
            }
            copy(signUpForm = signUpForm.copy(purposeList = updatedList))
        }
    }

    //관심사 설정
    private fun toggleInterest(interest: Interest) {
        updateState {
            val currentList = signUpForm.interestList
            val updatedList = if (currentList.contains(interest)) {
                currentList - interest
            } else {
                currentList + interest
            }
            copy(signUpForm = signUpForm.copy(interestList = updatedList))
        }
    }

    // 회원가입 폼 유효성 검사
    private fun validateSignUpForm(): String? {
        val form = state.value.signUpForm
        val nicknameCheck = state.value.nicknameStep.nicknameCheckState

        return when {
            form.email.isBlank() -> "이메일을 입력해주세요."
            form.password.isBlank() -> "비밀번호를 입력해주세요."
            form.nickname.isBlank() -> "닉네임을 입력해주세요."
            nicknameCheck != NicknameCheckState.Available -> "닉네임 중복 확인이 필요합니다."
            form.gender == Gender.NONE -> "성별을 선택해주세요."
            form.jobId == 0 -> "직업을 선택해주세요."
            form.purposeList.isEmpty() -> "목적을 선택해주세요."
            form.interestList.isEmpty() -> "관심사를 선택해주세요."
            !form.agreeTerms || !form.agreePrivacy -> "필수 약관에 동의해주세요."
            else -> null
        }
    }

    // 최종 회원가입 로직
    private fun signUp() {
        // 앞선 요청이 끝나기 전에 다시 누른 경우 무시
        if (!isSignUpInProgress.compareAndSet(expect = false, update = true)) return

        validateSignUpForm()?.let { errorMessage ->
            updateState { copy(signUpStatus = SignUpStatus.Error(errorMessage)) }
            isSignUpInProgress.value = false
            return
        }

        viewModelScope.launch {
            try {
                updateState { copy(signUpStatus = SignUpStatus.Loading) }
                val form = state.value.signUpForm

                val termsMap = mapOf(
                    "TERMS_OF_USE" to form.agreeTerms,
                    "PRIVACY_POLICY" to form.agreePrivacy,
                    "MARKETING" to form.agreeMarketing
                )

                signUpWithEmailUseCase(
                    nickname = form.nickname,
                    email = form.email,
                    password = form.password,
                    gender = form.gender,
                    jobId = form.jobId,
                    purposeList = form.purposeList,
                    interestList = form.interestList,
                    termsMap = termsMap
                ).foldApp(
                    onSuccess = { result ->
                        Timber.tag("SharedSignUpViewModel").d("[회원가입 성공] userId=${result.userId}")
                        // 회원가입 응답 토큰으로 자동 로그인 세션 저장까지 리포지토리에서 이미 끝난 상태.
                        analyticsLogger.log(AnalyticsEvent.SignUp(SignUpMethod.EMAIL))
                        updateState { copy(signUpStatus = SignUpStatus.Success) }
                        sendEvent(SignUpEvent.NavigateToHome)
                    },
                    onFailure = { error ->
                        updateState { copy(signUpStatus = SignUpStatus.Error(error.displayMessage)) }
                        sendEvent(SignUpEvent.ShowToast(error.displayMessage))
                        Timber.tag("SharedSignUpViewModel").e("회원가입 실패: ${error.displayMessage}")
                    }
                )
            } finally {
                isSignUpInProgress.value = false
            }
        }
    }
}

// 타입 캐스팅이 싫어서 만들었는데 마음에 안들면 원래대로 하겠습니당
inline fun <T> Result<T>.foldApp(
    onSuccess: (T) -> Unit,
    onFailure: (error: AppError) -> Unit
) {
    fold(
        onSuccess = { onSuccess(it) },
        onFailure = { exception ->
            val appError = when (exception) {
                is AppError -> exception
                else -> ApiError.Unknown(exception.message ?: "알 수 없는 오류가 발생했습니다.")
            }
            onFailure(appError)
        }
    )
}