package com.linku.mypage.presentation

import androidx.lifecycle.viewModelScope
import com.linku.core.domain.error.ApiError
import com.linku.core.domain.error.AppError
import com.linku.core.domain.model.UserInfo
import com.linku.core.domain.model.auth.Interest
import com.linku.core.domain.model.auth.Purpose
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.repository.UserRepository
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.mypage.presentation.action.CustomInfoAction
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 맞춤 정보의 목적과 관심사를 차례로 저장하는 ViewModel입니다.
 *
 * 목적 선택과 관심사 선택 화면이 같은 인스턴스를 씁니다. 사용자 정보는 만들어질 때 한 번만 조회하므로
 * 관심사 선택으로 넘어갈 때 빈 화면이 보이지 않습니다.
 *
 * @param userRepository 사용자 정보를 조회하고 저장
 * @param authPreference 로그인한 사용자의 ID를 확인
 */
@HiltViewModel
internal class SharedCustomInfoViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val authPreference: AuthPreference,
) : BaseViewModel<CustomInfoState, CustomInfoAction, CustomInfoEvent>(CustomInfoState()) {

    init {
        loadUserInfo()
    }

    override fun onAction(action: CustomInfoAction) {
        when (action) {
            is CustomInfoAction.OnPurposesSubmit -> save(CustomInfoEvent.PurposesSaved) {
                copy(purposes = action.selected.map(Purpose::displayName))
            }

            is CustomInfoAction.OnInterestsSubmit -> save(CustomInfoEvent.InterestsSaved) {
                copy(interests = action.selected.map(Interest::displayName))
            }
        }
    }

    private fun loadUserInfo() {
        viewModelScope.launch {
            val id = authPreference.getUserId()
            if (id == null || id <= 0L) {
                updateState { copy(error = "로그인이 필요합니다.") }
                return@launch
            }

            userRepository.getUserInfo(id).fold(
                onSuccess = { info -> updateState { copy(userInfo = info, error = null) } },
                onFailure = { e -> updateState { copy(error = e.toDisplayMessage()) } },
            )
        }
    }

    /**
     * 바꾼 항목을 저장하고 결과를 알립니다. 바뀐 것이 없으면 요청 없이 성공으로 다룹니다.
     *
     * @param savedEvent 저장에 성공했을 때 보낼 단계별 이벤트
     * @param edit 저장된 정보에 고른 항목을 반영하는 함수
     */
    private fun save(savedEvent: CustomInfoEvent, edit: UserInfo.() -> UserInfo) {
        val original = state.value.userInfo ?: return
        val edited = original.edit()

        val isChanged = edited.purposes.toSet() != original.purposes.toSet() ||
            edited.interests.toSet() != original.interests.toSet()
        if (!isChanged) {
            sendEvent(savedEvent)
            return
        }

        viewModelScope.launch {
            userRepository.updateUserInfo(
                nickname = edited.nickname,
                jobId = edited.jobId,
                purposes = edited.purposes,
                interests = edited.interests,
            ).fold(
                onSuccess = {
                    // 다음 화면이 다시 조회하지 않고 저장된 값을 바로 보이게 함
                    updateState { copy(userInfo = edited) }
                    sendEvent(savedEvent)
                },
                onFailure = { e -> sendEvent(CustomInfoEvent.SaveFailed(e.toDisplayMessage())) },
            )
        }
    }

    private fun Throwable.toDisplayMessage(): String {
        val appError = this as? AppError ?: ApiError.Unknown(message ?: "알 수 없는 오류가 발생했습니다.")
        return appError.displayMessage
    }
}

/**
 * 맞춤 정보의 목적과 관심사 화면이 함께 쓰는 상태입니다.
 *
 * @property userInfo 서버에 저장된 사용자 정보. 조회하기 전이면 `null`
 * @property error 조회에 실패한 이유. 실패하지 않았으면 `null`
 */
internal data class CustomInfoState(
    val userInfo: UserInfo? = null,
    val error: String? = null,
)

/**
 * 맞춤 정보 화면이 한 번만 처리하는 저장 결과입니다.
 *
 * 두 화면이 함께 받으므로, 다음에 할 일이 다른 저장 완료는 단계를 구분합니다.
 */
internal sealed interface CustomInfoEvent {

    /** 목적을 저장해 관심사로 넘어갈 수 있습니다. */
    data object PurposesSaved : CustomInfoEvent

    /** 관심사까지 저장해 설정을 마쳤습니다. */
    data object InterestsSaved : CustomInfoEvent

    /**
     * 저장하지 못했습니다. 지금 보이는 화면에서 다시 시도할 수 있습니다.
     *
     * @property message 토스트로 표시할 문구
     */
    data class SaveFailed(val message: String) : CustomInfoEvent
}
