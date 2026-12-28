package com.linku

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.linku.core.domain.model.alarm.AlarmType
import com.linku.core.domain.repository.AlarmRepository
import com.linku.core.domain.repository.SessionRepository
import com.linku.core.domain.repository.UserRepository
import com.linku.core.domain.result.onFailure
import com.linku.core.domain.result.onSuccess
import com.linku.core.domain.usecase.FirstPushAlarmAllowedUseCase
import com.linku.core.domain.usecase.ReRegisterFcmTokenUseCase
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.preference.NotificationPreference
import com.linku.core.domain.session.SessionEndReason
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.core.presentation.text.UiText
import com.linku.file.presentation.navigation.FileInitialLocation
import com.linku.network.NetworkMonitor
import com.linku.share.SharedUrlParseResult
import com.linku.share.parseSharedUrl
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject
import timber.log.Timber

/** 서버에 전달하는 핸드폰 기기 종류 값입니다. */
private const val DEVICE_TYPE_PHONE = "PHONE"

/**
 * 앱 전역의 인증 상태, 닉네임, 밖에서 들어온 요청을 관리하는 ViewModel입니다. [MainApp]에서 사용합니다.
 *
 * 앱에서 Activity 범위로 만드는 유일한 ViewModel입니다. 화면이 준비되기 전에 받은 초대, 알림, 공유 URL을
 * 보관했다가 한 번씩 꺼내 줍니다. 꺼낸 값을 바로 써야 하는 이동 연결은 액션 대신 `consume`으로 시작하는
 * 함수를 부릅니다.
 *
 * @param savedStateHandle 프로세스가 종료돼도 남겨야 하는 로그인 상태와 초대 토큰을 저장
 * @param notificationPreference 알림 권한 요청 여부와 알림 설정을 확인
 * @param authPreference 로그인 상태와 기기 정보를 확인
 * @param userRepository 닉네임과 마이페이지에 미리 보일 정보를 조회
 * @param sessionRepository 세션이 끝난 이유를 확인
 * @param firstPushAlarmAllowedUseCase 푸시 알림을 처음 허용할 때의 처리
 * @param reRegisterFcmTokenUseCase 로그인할 때 FCM 토큰을 다시 등록
 * @param alarmRepository 알림 설정 동기화와 읽음 처리
 * @param networkMonitor 네트워크 연결 상태를 확인
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val notificationPreference: NotificationPreference,
    private val authPreference: AuthPreference,
    private val userRepository: UserRepository,
    private val sessionRepository: SessionRepository,
    private val firstPushAlarmAllowedUseCase: FirstPushAlarmAllowedUseCase,
    private val reRegisterFcmTokenUseCase: ReRegisterFcmTokenUseCase,
    private val alarmRepository: AlarmRepository,
    networkMonitor: NetworkMonitor,
) : BaseViewModel<MainState, MainAction, MainEvent>(MainState()) {

    /**
     * 네트워크에 연결되어 있는지 여부. 첫 확인이 끝나기 전에는 연결된 것으로 봅니다.
     *
     * 화면이 보고 있을 때만 기기의 네트워크를 감지하도록 [state]와 따로 둡니다.
     */
    val isConnected: StateFlow<Boolean> = networkMonitor.isConnected.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true,
    )

    // 푸시 알림 클릭 시 앱이 죽어있던 경우, auth 완료 전까지 목적지를 임시 보관
    private var pendingNotification: PendingNotification? = null

    /** 초대를 수락한 뒤 파일 화면이 처음 열 위치 */
    private var fileInitialLocation: FileInitialLocation? = null

    init {
        viewModelScope.launch {
            userRepository.nickname.collect { nickname -> updateState { copy(nickname = nickname) } }
        }
        observeSessionEnd()
    }

    override fun onAction(action: MainAction) {
        when (action) {
            MainAction.OnAppStart -> initDeviceInfo()
            MainAction.OnAuthenticated -> authenticate()
            MainAction.OnSessionRestore -> restoreSession()
            MainAction.OnNicknameScreenEnter -> fetchNickname()
            MainAction.OnHomeEnter -> checkAndShowPushAlarmDialog()
            MainAction.OnPushAlarmAllow -> allowPushAlarm()
            MainAction.OnPushAlarmDeny -> denyPushAlarm()
            is MainAction.OnNotificationOpen ->
                openNotification(PendingNotification(action.type, action.targetId, action.alarmId))

            is MainAction.OnSharedTextReceive -> handleSharedText(action.text)
            MainAction.OnSharedUrlOpen -> updateState { copy(pendingSharedUrl = null) }
            MainAction.OnShareEntryHandle -> updateState { copy(isShareIntentEntry = false) }
            is MainAction.OnInvitationPostpone ->
                savedStateHandle[PENDING_INVITATION_KEY] = action.token

            is MainAction.OnInvitationAccept -> fileInitialLocation = action.location
        }
    }

    /**
     * 로그인 상태가 끝나는 순간을 한 번만 알립니다.
     *
     * 직전 값을 [SavedStateHandle]에 두어, 화면이 없는 동안 세션이 끝나고 프로세스가 다시 만들어져도
     * 이전 화면에 머물지 않게 합니다.
     */
    private fun observeSessionEnd() {
        viewModelScope.launch {
            authPreference.isLoggedIn.distinctUntilChanged().collect { isLoggedIn ->
                val wasLoggedIn = savedStateHandle[WAS_LOGGED_IN_KEY] ?: false
                savedStateHandle[WAS_LOGGED_IN_KEY] = isLoggedIn
                if (wasLoggedIn && !isLoggedIn) finishSession()
            }
        }
    }

    /** 끝난 세션의 보류 정보를 지우고 화면에 알립니다. */
    private fun finishSession() {
        // 앱이 다시 시작되어 이유가 남아 있지 않으면 사용자가 요청한 종료가 아니므로 만료로 다룸
        val reason = sessionRepository.consumeEndReason() ?: SessionEndReason.EXPIRED

        updateState { copy(isAuthenticated = false) }
        fileInitialLocation = null
        // 만료된 세션으로 연 초대는 다시 로그인한 뒤 이어서 처리해야 하므로 남김
        if (reason != SessionEndReason.EXPIRED) savedStateHandle.remove<String>(PENDING_INVITATION_KEY)

        sendEvent(MainEvent.SessionEnded(reason))
    }

    /**
     * 인증을 마친 것으로 표시하고 로그인 직후에 필요한 정보를 미리 조회합니다.
     *
     * 인증 여부는 저장하지 않습니다. 프로세스가 다시 만들어지면 실제로 로그인을 확인할 때까지 보류한 알림을
     * 꺼내지 않아야 하기 때문입니다.
     */
    private fun authenticate() {
        if (state.value.isAuthenticated) return

        updateState { copy(isAuthenticated = true) }
        reRegisterFcmToken()
        syncAlarmSetting()
        fetchNickname()
        prefetchMyPageHeader()
    }

    /**
     * 복원된 화면을 이어서 쓸 수 있도록 로그인을 확인하고, 그동안 누른 알림을 엽니다.
     *
     * 앱이 종료된 동안 세션이 끝났으면 아무것도 하지 않습니다. 로그인 화면으로는 [observeSessionEnd]가 보냅니다.
     */
    private fun restoreSession() {
        viewModelScope.launch {
            if (!authPreference.isLoggedIn.first()) return@launch

            authenticate()
            consumePendingNotification()?.let {
                sendEvent(MainEvent.NavigateByNotification(it.type, it.targetId))
            }
        }
    }

    // 마이페이지 진입 시 헤더(닉네임/이메일/링크·폴더·AI링크 개수)를 API 응답을 기다리지 않고
    // 바로 그릴 수 있도록, 로그인 직후 미리 조회해 UserRepository의 캐시를 채워둠.
    // 실패해도 마이페이지 진입 시 loadUserInfo()가 다시 조회하므로 별도 에러 처리는 하지 않음.
    private fun prefetchMyPageHeader() {
        viewModelScope.launch {
            val id = authPreference.getUserId() ?: return@launch
            userRepository.getUserInfo(id)
        }
    }

    private fun syncAlarmSetting() {
        viewModelScope.launch {
            // 로그인 직후 기기의 설정만 맞추는 작업이라 실패를 알리지 않음. 알림 설정 화면이 다시 조회함
            alarmRepository.getAlarmSetting()
        }
    }

    private fun reRegisterFcmToken() {
        viewModelScope.launch {
            // FCM 토큰을 서버에 등록한 적이 없거나
            // 로그아웃을 통해 delete 처리가 되었다면 스킵
            // 위의 경우에는 푸시알림 팝업을 통해서 토큰을 POST한다.
            if (!notificationPreference.isFcmTokenRegistered()) return@launch

            // fcm토큰 재등록
            reRegisterFcmTokenUseCase()
                //로그인 직후 백그라운드에서 조용히 실행되는 작업이므로
                //UI 개입을 최소화
                .onSuccess { Timber.tag("FCM").d("FCM 토큰 재등록 성공") }
                .onFailure { Timber.tag("FCM").w("FCM 토큰 재등록 실패(다음 로그인 때 재시도)") }
        }
    }

    /** 닉네임을 다시 조회합니다. 결과는 [MainState.nickname]에 반영되고, 실패하면 저장된 닉네임을 유지합니다. */
    private fun fetchNickname() {
        viewModelScope.launch {
            userRepository.loadSavedNickname()
            userRepository.getNickname()
        }
    }

    /**
     * 저장된 닉네임을 상태에 반영할 때까지 기다립니다.
     *
     * 기다리지 않고 바로 홈으로 이동하면 스켈레톤이 잠깐 보였다가 닉네임으로 바뀌는 깜빡임이 생깁니다.
     */
    suspend fun awaitCachedNickname() {
        userRepository.loadSavedNickname()
        updateState { copy(nickname = userRepository.nickname.value) }
    }

    // 디바이스 정보 초기화 비즈니스 로직 내포
    // TODO: 현재는 핸드폰만 지원하므로 기기 종류를 "PHONE"으로 고정함. 태블릿을 지원하게 되면
    //  smallestScreenWidthDp(600 이상이면 "TABLET") 기준으로 다시 판별해야 함.
    private fun initDeviceInfo() {
        viewModelScope.launch {
            val uniqueDeviceId = "android-${UUID.randomUUID()}"
            authPreference.initDeviceInfo(uniqueDeviceId, DEVICE_TYPE_PHONE)
        }
    }

    // 푸시 알림 권한 요청 다이얼로그를 최초 1회만 노출
    // 이미 요청된 적 있으면 아무 동작도 하지 않음
    // 다이얼로그 표시 전에 요청 여부를 true로 선저장하여 중복 노출을 방지
    private fun checkAndShowPushAlarmDialog() {
        viewModelScope.launch {
            if (!notificationPreference.isPushPermissionRequested()) {
                notificationPreference.setPushPermissionRequested(true)
                sendEvent(MainEvent.ShowPushAlarmDialog)
            }
        }
    }

    /**
     * 알림이 가리키는 화면으로 이동합니다. 아직 로그인을 확인하지 못했으면 확인할 때까지 보류합니다.
     *
     * @param notification 사용자가 누른 알림
     */
    private fun openNotification(notification: PendingNotification) {
        pendingNotification = notification
        if (!state.value.isAuthenticated) return

        consumePendingNotification()?.let { sendEvent(MainEvent.NavigateByNotification(it.type, it.targetId)) }
    }

    /**
     * 외부 앱이 공유한 텍스트에서 저장 가능한 URL을 찾고 앱 루트에 전달합니다.
     *
     * 공유 Intent 진입은 같은 포그라운드 전환에서 오래된 클립보드 URL보다 우선합니다. 새 공유 요청이
     * 들어오면 이전 미처리 공유 URL을 교체하여 가장 최근 요청만 저장 화면에 전달합니다.
     *
     * @param sharedText `Intent.EXTRA_TEXT`로 전달된 외부 앱의 공유 본문
     */
    private fun handleSharedText(sharedText: String?) {
        updateState { copy(isShareIntentEntry = true, pendingSharedUrl = null) }

        when (val result = parseSharedUrl(sharedText)) {
            is SharedUrlParseResult.Success -> {
                updateState { copy(pendingSharedUrl = result.url) }
            }

            SharedUrlParseResult.EmptyText,
            SharedUrlParseResult.NoSupportedUrl -> {
                sendEvent(MainEvent.ShowSharedUrlError(SharedUrlError.MISSING_URL))
            }

            SharedUrlParseResult.MultipleUrls -> {
                sendEvent(MainEvent.ShowSharedUrlError(SharedUrlError.MULTIPLE_URLS))
            }
        }
    }

    // 저장된 알림 목적지를 꺼내고 초기화 (1회용).
    // alarmId가 있으면 이 시점(인증 완료 후)에 readAlarm 호출 → 인증 전 콜드스타트에서도 안전하게 처리됨.
    fun consumePendingNotification(): PendingNotification? {
        val pending = pendingNotification.also { pendingNotification = null }
        pending?.alarmId?.let { id ->
            // 읽음 표시에 실패해도 누른 알림의 화면은 열어야 하므로 결과를 확인하지 않음
            viewModelScope.launch { alarmRepository.readAlarm(id) }
        }
        return pending
    }

    /**
     * 보관한 초대 토큰을 꺼냅니다. 한 번 꺼내면 비워집니다.
     *
     * @return 초대 토큰. 보관한 초대가 없으면 `null`
     */
    fun consumePendingInvitation(): String? =
        savedStateHandle.remove<String>(PENDING_INVITATION_KEY)

    /**
     * 파일 화면이 처음 열 위치를 꺼냅니다. 한 번 꺼내면 비워집니다.
     *
     * @return 처음 열 위치. 초대로 열지 않았으면 `null`
     */
    fun consumeFileInitialLocation(): FileInitialLocation? =
        fileInitialLocation.also { fileInitialLocation = null }

    // "안하기" 선택 시 서버 알림 설정이 활성화 상태라면 비활성화 API 호출
    private fun denyPushAlarm() {
        viewModelScope.launch {
            if (notificationPreference.isMasterNotificationEnabled()) {
                // 안내창을 이미 닫은 뒤라 실패를 알리지 않음
                alarmRepository.updateAlarmSetting(AlarmType.ALL)
            }
        }
    }

    private fun allowPushAlarm() {
        viewModelScope.launch {
            firstPushAlarmAllowedUseCase()
                .onSuccess {
                    sendEvent(MainEvent.ShowToast(UiText.StringResource(R.string.push_alarm_enabled)))
                }
                .onFailure {
                    notificationPreference.setPushPermissionRequested(false)
                    sendEvent(MainEvent.ShowToast(UiText.StringResource(R.string.push_alarm_failed)))
                }
        }
    }

    private companion object {
        /** 직전에 확인한 로그인 상태 */
        const val WAS_LOGGED_IN_KEY = "wasLoggedIn"

        /** 로그인한 뒤 처리할 초대 토큰 */
        const val PENDING_INVITATION_KEY = "pendingInvitationToken"
    }
}
