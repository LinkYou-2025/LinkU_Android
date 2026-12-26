package com.linku.mypage.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.linku.core.domain.model.UserInfo
import com.linku.core.domain.model.auth.UserSession
import com.linku.core.domain.repository.AlarmRepository
import com.linku.core.domain.repository.UserRepository
import com.linku.mypage.domain.usecase.LogoutUseCase
import com.linku.core.domain.preference.AuthPreference
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import timber.log.Timber

@HiltViewModel
class MyPageViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val alarmRepository: AlarmRepository,
    private val authPreference: AuthPreference,
    private val logoutUseCase: LogoutUseCase,
): ViewModel() {

    val sessionState: StateFlow<UserSession> = authPreference.sessionState
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserSession()
        )

    // 마이페이지 ui 상태
    data class MyPageUiState(
        val isLoading: Boolean = false,
        val userInfo: UserInfo? = null,
        val isUnreadAlarmExists: Boolean = false,
        val error: String? = null,
        // 서버 응답 오기 전까지 헤더에 즉시 보여줄 로컬 캐시 닉네임.
        val cachedNickname: String? = null
    )

    private val _uiState = MutableStateFlow(MyPageUiState())
    val uiState: StateFlow<MyPageUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authPreference.getCachedNickname()?.takeIf { it.isNotBlank() }?.let { cached ->
                _uiState.value = _uiState.value.copy(cachedNickname = cached)
            }
        }

        // 로그인 직후 MainViewModel이 미리 채워둔 헤더 캐시가 있으면 API 응답을 기다리지 않고
        // 바로 반영. loadUserInfo()가 뒤이어 호출되며 최신 값으로 갱신됨.
        userRepository.cachedUserInfo.value?.let { cached ->
            _uiState.value = _uiState.value.copy(userInfo = cached)
        }
    }

    fun checkUnreadAlarm() {
        viewModelScope.launch {
            alarmRepository.getUnreadAlarmExists()
                .onSuccess { exists ->
                    _uiState.value = _uiState.value.copy(isUnreadAlarmExists = exists)
                }
        }
    }

    // 마이페이지 진입 시, api 로든
    fun loadUserInfo() {
        viewModelScope.launch {
            val id = authPreference.getUserId()
            if (id == null || id <= 0L) {
                _uiState.value = MyPageUiState(error = "로그인이 필요합니다.")
                return@launch
            }

            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            userRepository.getUserInfo(id).fold(
                onSuccess = { info ->
                    _uiState.value = _uiState.value.copy(isLoading = false, userInfo = info, error = null)
                },
                onFailure = { e ->
                    _uiState.value =
                        _uiState.value.copy(isLoading = false, error = e.message ?: "마이페이지 조회 실패")
                }
            )
        }
    }

    // 회원 탈퇴
    fun leaveUser(
        reason: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            Timber.tag("MyPageViewModel").d("🚀 회원 탈퇴 중...")
            userRepository.deleteUser(reason).fold(
                onSuccess = {
                    Timber.tag("MyPageViewModel").d("✅ 회원 탈퇴 성공")
                    onSuccess()
                },
                onFailure = { e ->
                    Timber.tag("MyPageViewModel").e("❌ 회원 탈퇴 실패")
                    onError("회원 탈퇴에 실패했습니다: ${e.message}")
                }
            )
        }
    }

    fun logout(onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            logoutUseCase()
                .fold(
                    onSuccess = {
                        _uiState.value = MyPageUiState()
                        onSuccess()
                    },
                    onFailure = { onError("로그아웃에 실패했습니다.") }
                )
        }
    }

}
