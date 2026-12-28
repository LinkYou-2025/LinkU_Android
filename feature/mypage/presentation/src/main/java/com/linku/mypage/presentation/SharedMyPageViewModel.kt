package com.linku.mypage.presentation

import androidx.lifecycle.viewModelScope
import com.linku.core.domain.model.user.UserInfo
import com.linku.core.domain.model.auth.UserSession
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.repository.AlarmRepository
import com.linku.core.domain.repository.UserRepository
import com.linku.core.domain.result.onFailure
import com.linku.core.domain.result.onSuccess
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.mypage.domain.usecase.LogoutUseCase
import com.linku.mypage.presentation.action.MyPageAction
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 마이페이지 첫 화면과 계정, 탈퇴 화면이 함께 쓰는 사용자 정보를 관리하는 ViewModel입니다.
 *
 * 첫 화면의 백스택 항목에 묶입니다. 로그아웃과 탈퇴에 성공한 뒤의 이동은 앱이 세션 종료를 보고 처리하므로
 * 여기서는 실패만 알립니다.
 *
 * @param userRepository 사용자 정보를 조회하고 탈퇴를 요청
 * @param alarmRepository 읽지 않은 알림이 있는지 조회
 * @param authPreference 로그인 정보와 저장된 닉네임을 제공
 * @param logoutUseCase 로그아웃을 처리
 */
@HiltViewModel
internal class SharedMyPageViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val alarmRepository: AlarmRepository,
    private val authPreference: AuthPreference,
    private val logoutUseCase: LogoutUseCase,
) : BaseViewModel<MyPageState, MyPageAction, MyPageEvent>(MyPageState()) {

    init {
        viewModelScope.launch {
            authPreference.sessionState.collect { session -> updateState { copy(session = session) } }
        }

        viewModelScope.launch {
            authPreference.getCachedNickname()?.takeIf { it.isNotBlank() }?.let { cached ->
                updateState { copy(cachedNickname = cached) }
            }
        }

        // 로그인 직후 미리 조회한 정보가 있으면 API 응답을 기다리지 않고 바로 보이고,
        // 하위 화면에서 프로필을 바꾼 뒤 저장소가 다시 조회한 정보도 이어서 반영함
        viewModelScope.launch {
            userRepository.cachedUserInfo.filterNotNull().collect { info ->
                updateState { copy(userInfo = info) }
            }
        }
    }

    override fun onAction(action: MyPageAction) {
        when (action) {
            MyPageAction.OnEnter -> {
                loadUserInfo()
                checkUnreadAlarm()
            }

            // 앱이 종료됐다가 하위 화면부터 복원되면 첫 화면이 조회하지 않으므로 여기서 조회
            MyPageAction.OnSubScreenEnter -> if (state.value.userInfo == null) loadUserInfo()

            MyPageAction.OnLogoutConfirm -> logout()
            is MyPageAction.OnWithdrawalConfirm -> withdraw(action.reason)
        }
    }

    /** 읽지 않은 알림이 있는지 조회합니다. 실패하면 이전 표시를 유지합니다. */
    private fun checkUnreadAlarm() {
        viewModelScope.launch {
            alarmRepository.getUnreadAlarmExists()
                .onSuccess { exists -> updateState { copy(isUnreadAlarmExists = exists) } }
        }
    }

    /** 사용자 정보를 조회합니다. 실패하면 이전에 조회한 정보를 유지합니다. */
    private fun loadUserInfo() {
        viewModelScope.launch {
            val id = authPreference.getUserId()
            if (id == null || id <= 0L) {
                updateState { MyPageState(session = session) }
                return@launch
            }

            updateState { copy(isLoading = true) }

            userRepository.getUserInfo(id)
                .onSuccess { info -> updateState { copy(isLoading = false, userInfo = info) } }
                .onFailure { updateState { copy(isLoading = false) } }
        }
    }

    /**
     * 회원 탈퇴를 요청합니다.
     *
     * @param reason 탈퇴 사유
     */
    private fun withdraw(reason: String) {
        viewModelScope.launch {
            userRepository.deleteUser(reason).onFailure { sendEvent(MyPageEvent.WithdrawalFailed) }
        }
    }

    /** 로그아웃을 요청합니다. */
    private fun logout() {
        viewModelScope.launch {
            logoutUseCase().onFailure { sendEvent(MyPageEvent.LogoutFailed) }
        }
    }
}

/**
 * 마이페이지 첫 화면과 하위 화면이 함께 쓰는 상태입니다.
 *
 * @property isLoading 사용자 정보를 조회하는 중인지 여부
 * @property userInfo 조회한 사용자 정보. 아직 받지 못했으면 `null`
 * @property isUnreadAlarmExists 읽지 않은 알림이 있는지 여부
 * @property cachedNickname 서버 응답이 오기 전까지 헤더에 보여 줄 저장된 닉네임. 저장된 값이 없으면 `null`
 * @property session 로그인 방식 등 기기에 저장된 로그인 정보
 */
internal data class MyPageState(
    val isLoading: Boolean = false,
    val userInfo: UserInfo? = null,
    val isUnreadAlarmExists: Boolean = false,
    val cachedNickname: String? = null,
    val session: UserSession = UserSession(),
)

/** 마이페이지 화면이 한 번만 처리하는 요청 실패 안내입니다. 지금 보이는 화면이 받습니다. */
internal sealed interface MyPageEvent {

    /** 로그아웃하지 못했습니다. */
    data object LogoutFailed : MyPageEvent

    /** 회원 탈퇴를 하지 못했습니다. */
    data object WithdrawalFailed : MyPageEvent
}
