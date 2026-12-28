package com.linku.mypage.presentation

import androidx.lifecycle.viewModelScope
import com.linku.core.domain.model.user.UserInfo
import com.linku.core.domain.model.auth.NicknameCheckState
import com.linku.core.domain.model.auth.NicknameError
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.repository.AuthRepository
import com.linku.core.domain.repository.UserRepository
import com.linku.core.domain.result.onFailure
import com.linku.core.domain.result.onSuccess
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.core.presentation.text.UiText
import com.linku.core.presentation.text.toUiText
import com.linku.mypage.presentation.action.EditProfileAction
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 프로필 수정 화면에서 닉네임과 직업을 바꾸는 ViewModel입니다.
 *
 * @param userRepository 사용자 정보를 조회하고 저장
 * @param authRepository 닉네임 중복을 확인
 * @param authPreference 로그인한 사용자의 ID를 확인
 */
@HiltViewModel
internal class EditProfileViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
    private val authPreference: AuthPreference,
) : BaseViewModel<EditProfileState, EditProfileAction, EditProfileEvent>(EditProfileState()) {

    // 닉네임 중복 체크 파이프라인(과잉 호출되지 않도록) - SignUpViewModel과 동일한 패턴
    private val nicknameQuery = MutableStateFlow("")

    init {
        loadUserInfo()

        @OptIn(FlowPreview::class)
        viewModelScope.launch {
            nicknameQuery
                .debounce(NICKNAME_DEBOUNCE_TIME)
                .distinctUntilChanged()
                .filter { it.isNotBlank() }
                .collectLatest { query -> checkNickname(query) }
        }
    }

    override fun onAction(action: EditProfileAction) {
        when (action) {
            is EditProfileAction.OnNicknameChange -> onNicknameChanged(action.nickname)
            is EditProfileAction.OnSubmit -> submit(action.nickname, action.jobId)
        }
    }

    /** 수정하기 전의 사용자 정보를 조회합니다. */
    private fun loadUserInfo() {
        viewModelScope.launch {
            val id = authPreference.getUserId()
            if (id == null || id <= 0L) {
                updateState { EditProfileState(error = UiText.StringResource(R.string.mypage_login_required)) }
                return@launch
            }

            updateState { copy(isLoading = true, error = null) }

            userRepository.getUserInfo(id)
                .onSuccess { info ->
                    updateState { copy(isLoading = false, userInfo = info, error = null) }
                }
                .onFailure { error ->
                    updateState { copy(isLoading = false, error = error.toUiText()) }
                }
        }
    }

    /**
     * 이전 확인 결과를 지우고 새 닉네임의 중복 확인을 예약합니다.
     *
     * @param nickname 입력한 닉네임. 원래 닉네임과 같거나 비어 있으면 확인하지 않음
     */
    private fun onNicknameChanged(nickname: String) {
        updateState { copy(nicknameCheckState = NicknameCheckState.Idle) }

        if (nickname.isNotBlank() && nickname != state.value.userInfo?.nickname) {
            nicknameQuery.value = nickname
        }
    }

    private suspend fun checkNickname(nickname: String) {
        updateState { copy(nicknameCheckState = NicknameCheckState.Checking) }

        authRepository.checkNickname(nickname)
            .onSuccess {
                updateState { copy(nicknameCheckState = NicknameCheckState.Available) }
            }
            .onFailure { error ->
                val nextState = when (error) {
                    NicknameError.Duplicated -> NicknameCheckState.Duplicated
                    is NicknameError.Data -> NicknameCheckState.Error(error.error)
                }
                updateState { copy(nicknameCheckState = nextState) }
            }
    }

    /**
     * 수정한 내용을 저장합니다. PATCH이므로 원본과 하나라도 다를 때만 서버에 요청합니다.
     *
     * @param nickname 저장할 닉네임
     * @param jobId 고른 직업 ID
     */
    private fun submit(nickname: String, jobId: Long) {
        val original = state.value.userInfo ?: return

        if (nickname == original.nickname && jobId == original.jobId) {
            sendEvent(EditProfileEvent.Saved)
            return
        }

        viewModelScope.launch {
            userRepository.updateUserInfo(
                nickname = nickname,
                jobId = jobId,
                purposes = original.purposes,
                interests = original.interests
            )
                .onSuccess { sendEvent(EditProfileEvent.Saved) }
                // 확인한 뒤 다른 사용자가 먼저 쓴 닉네임이면 중복을 알림
                .onFailure { error -> sendEvent(EditProfileEvent.SaveFailed(error.toUiText())) }
        }
    }

    private companion object {
        const val NICKNAME_DEBOUNCE_TIME = 500L
    }
}

/**
 * 프로필 수정 화면의 상태입니다. 입력 중인 닉네임과 직업은 화면이 보관합니다.
 *
 * @property isLoading 사용자 정보를 조회하는 중인지 여부
 * @property userInfo 수정하기 전의 사용자 정보. 아직 받지 못했으면 `null`
 * @property error 조회에 실패한 이유를 알리는 문구. 실패하지 않았으면 `null`
 * @property nicknameCheckState 입력한 닉네임의 중복 확인 결과
 */
internal data class EditProfileState(
    val isLoading: Boolean = false,
    val userInfo: UserInfo? = null,
    val error: UiText? = null,
    val nicknameCheckState: NicknameCheckState = NicknameCheckState.Idle,
)

/** 프로필 수정 화면이 한 번만 처리하는 저장 결과입니다. */
internal sealed interface EditProfileEvent {

    /** 수정한 내용을 저장했습니다. */
    data object Saved : EditProfileEvent

    /**
     * 수정한 내용을 저장하지 못했습니다.
     *
     * @property message 토스트로 표시할 문구
     */
    data class SaveFailed(val message: UiText) : EditProfileEvent
}
