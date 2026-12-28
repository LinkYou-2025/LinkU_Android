package com.linku

import androidx.lifecycle.SavedStateHandle
import com.linku.core.domain.model.alarm.AlarmSetting
import com.linku.core.domain.model.alarm.AlarmType
import com.linku.core.domain.model.user.UserInfo
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.preference.FakeNotificationPreference
import com.linku.core.domain.repository.FakeAlarmRepository
import com.linku.core.domain.repository.FakeSessionRepository
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.session.SessionEndReason
import com.linku.core.domain.testing.MainDispatcherRule
import com.linku.core.domain.testing.unsupported
import com.linku.core.domain.usecase.FakeUserRepository
import com.linku.core.domain.usecase.FirstPushAlarmAllowedUseCase
import com.linku.core.domain.usecase.ReRegisterFcmTokenUseCase
import com.linku.core.presentation.text.UiText
import com.linku.file.presentation.navigation.FileInitialLocation
import com.linku.network.NetworkMonitor
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** [MainViewModel]의 세션 종료 알림과, 밖에서 들어온 요청의 보류를 검증합니다. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val isLoggedIn = MutableStateFlow(true)
    private var savedStateHandle = SavedStateHandle()
    private val sessionRepository = FakeSessionRepository()
    private val alarmRepository = FakeAlarmRepository()
    private val notificationPreference = FakeNotificationPreference()
    private val isConnected = MutableStateFlow(true)
    private var userInfoResult: AppResult<UserInfo, DataError.Network> =
        AppResult.Failure(DataError.Network.UNKNOWN)
    private val userRepository = FakeUserRepository(onGetUserInfo = { userInfoResult })

    /** ViewModel을 만들고 처음 읽은 로그인 상태까지 반영합니다. */
    private fun TestScope.createViewModel() = MainViewModel(
        savedStateHandle = savedStateHandle,
        notificationPreference = notificationPreference,
        authPreference = object : AuthPreference by unsupported() {
            override val isLoggedIn = this@MainViewModelTest.isLoggedIn
            override suspend fun getUserId(): Long = 1L
        },
        userRepository = userRepository,
        sessionRepository = sessionRepository,
        firstPushAlarmAllowedUseCase = FirstPushAlarmAllowedUseCase(alarmRepository),
        reRegisterFcmTokenUseCase = ReRegisterFcmTokenUseCase(alarmRepository),
        alarmRepository = alarmRepository,
        networkMonitor = object : NetworkMonitor {
            override val isConnected = this@MainViewModelTest.isConnected
        },
    ).also { runCurrent() }

    /** 프로세스가 종료된 뒤 저장된 값만 남은 상태를 재현합니다. 다음에 만드는 ViewModel부터 사용합니다. */
    private fun restoreSavedState() {
        val saved = savedStateHandle.keys().associateWith { key -> savedStateHandle.get<Any>(key) }
        savedStateHandle = SavedStateHandle(saved)
    }

    /** 테스트가 끝날 때까지 받은 이벤트를 순서대로 모읍니다. */
    private fun TestScope.collectEvents(viewModel: MainViewModel): List<MainEvent> {
        val events = mutableListOf<MainEvent>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    // ===== 세션 종료 =====

    @Test
    fun `세션이 끝나면 이유와 함께 한 번만 알린다`() = runTest {
        val viewModel = createViewModel()
        val events = collectEvents(viewModel)
        sessionRepository.pendingReason = SessionEndReason.LOGOUT

        isLoggedIn.value = false
        runCurrent()

        assertEquals(listOf(MainEvent.SessionEnded(SessionEndReason.LOGOUT)), events)
    }

    @Test
    fun `다시 로그인한 뒤 끝난 세션도 따로 알린다`() = runTest {
        val events = collectEvents(createViewModel())
        sessionRepository.pendingReason = SessionEndReason.LOGOUT

        isLoggedIn.value = false
        runCurrent()
        isLoggedIn.value = true
        runCurrent()
        sessionRepository.pendingReason = SessionEndReason.WITHDRAWAL
        isLoggedIn.value = false
        runCurrent()

        assertEquals(
            listOf(
                MainEvent.SessionEnded(SessionEndReason.LOGOUT),
                MainEvent.SessionEnded(SessionEndReason.WITHDRAWAL),
            ),
            events,
        )
    }

    @Test
    fun `처음부터 로그인하지 않은 상태면 알리지 않는다`() = runTest {
        isLoggedIn.value = false

        val events = collectEvents(createViewModel())

        assertTrue(events.isEmpty())
    }

    @Test
    fun `프로세스가 다시 만들어지는 사이 끝난 세션은 만료로 알린다`() = runTest {
        createViewModel()

        // 이유는 메모리에만 있으므로 다시 만들어지면 남지 않음
        restoreSavedState()
        isLoggedIn.value = false
        val events = collectEvents(createViewModel())

        assertEquals(listOf(MainEvent.SessionEnded(SessionEndReason.EXPIRED)), events)
    }

    @Test
    fun `세션이 끝나면 인증 상태와 파일의 첫 위치를 비운다`() = runTest {
        val viewModel = createViewModel()
        viewModel.onAction(MainAction.OnAuthenticated)
        viewModel.onAction(MainAction.OnInvitationAccept(FileInitialLocation.SharedFolderGroups))
        runCurrent()
        assertTrue(viewModel.state.value.isAuthenticated)

        isLoggedIn.value = false
        runCurrent()

        assertFalse(viewModel.state.value.isAuthenticated)
        assertNull(viewModel.consumeFileInitialLocation())
    }

    // ===== 복원 =====

    @Test
    fun `로그인한 화면이 복원되면 인증을 다시 표시하고 그동안 누른 알림을 연다`() = runTest {
        val viewModel = createViewModel()
        val events = collectEvents(viewModel)
        viewModel.onAction(MainAction.OnNotificationOpen(AlarmType.LINK, targetId = 3L, alarmId = null))

        viewModel.onAction(MainAction.OnSessionRestore)
        runCurrent()

        assertTrue(viewModel.state.value.isAuthenticated)
        assertEquals(listOf(MainEvent.NavigateByNotification(AlarmType.LINK, 3L)), events)
    }

    @Test
    fun `종료된 동안 세션이 끝났으면 화면이 복원되어도 인증을 표시하지 않는다`() = runTest {
        createViewModel()
        restoreSavedState()
        isLoggedIn.value = false
        val viewModel = createViewModel()
        val events = collectEvents(viewModel)
        viewModel.onAction(MainAction.OnNotificationOpen(AlarmType.LINK, targetId = 3L, alarmId = null))

        viewModel.onAction(MainAction.OnSessionRestore)
        runCurrent()

        assertFalse(viewModel.state.value.isAuthenticated)
        assertEquals(listOf(MainEvent.SessionEnded(SessionEndReason.EXPIRED)), events)
        // 다시 로그인한 뒤 열 수 있도록 남아 있어야 함
        assertEquals(3L, viewModel.consumePendingNotification()?.targetId)
    }

    // ===== 초대 토큰 =====

    @Test
    fun `로그아웃과 탈퇴에서는 보류한 초대를 지운다`() = runTest {
        listOf(SessionEndReason.LOGOUT, SessionEndReason.WITHDRAWAL).forEach { reason ->
            isLoggedIn.value = true
            val viewModel = createViewModel()
            viewModel.onAction(MainAction.OnInvitationPostpone("token"))
            sessionRepository.pendingReason = reason

            isLoggedIn.value = false
            runCurrent()

            assertNull("$reason", viewModel.consumePendingInvitation())
        }
    }

    @Test
    fun `만료에서는 보류한 초대를 남긴다`() = runTest {
        val viewModel = createViewModel()
        viewModel.onAction(MainAction.OnInvitationPostpone("token"))
        sessionRepository.pendingReason = SessionEndReason.EXPIRED

        isLoggedIn.value = false
        runCurrent()

        assertEquals("token", viewModel.consumePendingInvitation())
    }

    @Test
    fun `보류한 초대는 프로세스가 다시 만들어져도 남고 한 번만 꺼낼 수 있다`() = runTest {
        isLoggedIn.value = false
        createViewModel().onAction(MainAction.OnInvitationPostpone("token"))
        restoreSavedState()

        val restored = createViewModel()

        assertEquals("token", restored.consumePendingInvitation())
        assertNull(restored.consumePendingInvitation())
    }

    // ===== 파일의 첫 위치 =====

    @Test
    fun `파일의 첫 위치는 한 번만 꺼낼 수 있다`() = runTest {
        val location = FileInitialLocation.SharedFolder(
            ownerUserId = 1L,
            ownerNickname = "공유자",
            folderId = 2L,
            folderName = "폴더",
        )
        val viewModel = createViewModel()
        assertNull(viewModel.consumeFileInitialLocation())

        viewModel.onAction(MainAction.OnInvitationAccept(location))

        assertEquals(location, viewModel.consumeFileInitialLocation())
        assertNull(viewModel.consumeFileInitialLocation())
    }

    // ===== 공유 URL =====

    @Test
    fun `공유받은 URL은 저장 화면을 열 때까지 보류한다`() = runTest {
        val viewModel = createViewModel()

        viewModel.onAction(MainAction.OnSharedTextReceive("이 글 https://example.com/a"))

        assertEquals("https://example.com/a", viewModel.state.value.pendingSharedUrl)
        assertTrue(viewModel.state.value.isShareIntentEntry)

        viewModel.onAction(MainAction.OnSharedUrlOpen)
        viewModel.onAction(MainAction.OnShareEntryHandle)

        assertNull(viewModel.state.value.pendingSharedUrl)
        assertFalse(viewModel.state.value.isShareIntentEntry)
    }

    @Test
    fun `새 URL을 공유받으면 보류하던 URL을 바꾼다`() = runTest {
        val viewModel = createViewModel()

        viewModel.onAction(MainAction.OnSharedTextReceive("https://example.com/a"))
        viewModel.onAction(MainAction.OnSharedTextReceive("https://example.com/b"))

        assertEquals("https://example.com/b", viewModel.state.value.pendingSharedUrl)
    }

    @Test
    fun `쓸 수 없는 공유 본문은 원인을 알리고 이전 URL도 버린다`() = runTest {
        val viewModel = createViewModel()
        val events = collectEvents(viewModel)
        viewModel.onAction(MainAction.OnSharedTextReceive("https://example.com/a"))

        viewModel.onAction(MainAction.OnSharedTextReceive(null))
        assertNull(viewModel.state.value.pendingSharedUrl)
        viewModel.onAction(MainAction.OnSharedTextReceive("링크 없음"))
        viewModel.onAction(MainAction.OnSharedTextReceive("https://example.com/a https://example.com/b"))
        runCurrent()

        assertEquals(
            listOf(
                MainEvent.ShowSharedUrlError(SharedUrlError.MISSING_URL),
                MainEvent.ShowSharedUrlError(SharedUrlError.MISSING_URL),
                MainEvent.ShowSharedUrlError(SharedUrlError.MULTIPLE_URLS),
            ),
            events,
        )
    }

    // ===== 푸시 알림 =====

    @Test
    fun `인증 전에 누른 알림은 보류했다가 한 번만 꺼내며 읽음으로 바꾼다`() = runTest {
        val viewModel = createViewModel()
        val events = collectEvents(viewModel)

        viewModel.onAction(MainAction.OnNotificationOpen(AlarmType.LINK, targetId = 3L, alarmId = 9L))
        runCurrent()

        assertTrue(events.isEmpty())
        assertTrue(alarmRepository.readRequests.isEmpty())

        assertEquals(
            PendingNotification(AlarmType.LINK, targetId = 3L, alarmId = 9L),
            viewModel.consumePendingNotification(),
        )
        assertNull(viewModel.consumePendingNotification())
        runCurrent()
        assertEquals(listOf(9L), alarmRepository.readRequests)
    }

    @Test
    fun `인증한 뒤 누른 알림은 바로 이동을 알리고 보류하지 않는다`() = runTest {
        val viewModel = createViewModel()
        val events = collectEvents(viewModel)
        viewModel.onAction(MainAction.OnAuthenticated)

        viewModel.onAction(MainAction.OnNotificationOpen(AlarmType.CURATION, targetId = 3L, alarmId = null))
        runCurrent()

        assertEquals(listOf(MainEvent.NavigateByNotification(AlarmType.CURATION, 3L)), events)
        assertNull(viewModel.consumePendingNotification())
        assertTrue(alarmRepository.readRequests.isEmpty())
    }

    @Test
    fun `푸시 알림 안내창은 처음 홈에 들어올 때만 띄운다`() = runTest {
        val viewModel = createViewModel()
        val events = collectEvents(viewModel)

        viewModel.onAction(MainAction.OnHomeEnter)
        runCurrent()
        viewModel.onAction(MainAction.OnHomeEnter)
        runCurrent()

        assertEquals(listOf(MainEvent.ShowPushAlarmDialog), events)
    }

    @Test
    fun `푸시 알림을 허용하지 못하면 다음에 다시 안내한다`() = runTest {
        notificationPreference.pushPermissionRequested = true
        alarmRepository.registerResult = AppResult.Failure(DataError.Network.NO_INTERNET)
        val viewModel = createViewModel()
        val events = collectEvents(viewModel)

        viewModel.onAction(MainAction.OnPushAlarmAllow)
        runCurrent()

        assertEquals(listOf(MainEvent.ShowToast(UiText.StringResource(R.string.push_alarm_failed))), events)
        assertFalse(notificationPreference.pushPermissionRequested)
    }

    @Test
    fun `푸시 알림을 허용하면 토큰을 등록하고 알린다`() = runTest {
        alarmRepository.setting = AlarmSetting(isAllEnabled = true)
        val viewModel = createViewModel()
        val events = collectEvents(viewModel)

        viewModel.onAction(MainAction.OnPushAlarmAllow)
        runCurrent()

        assertEquals(listOf("fcm-token"), alarmRepository.registeredTokens)
        assertEquals(listOf(MainEvent.ShowToast(UiText.StringResource(R.string.push_alarm_enabled))), events)
    }

    @Test
    fun `푸시 알림을 거절하면 켜져 있던 서버 설정만 끈다`() = runTest {
        val viewModel = createViewModel()

        notificationPreference.masterNotificationEnabled.value = false
        viewModel.onAction(MainAction.OnPushAlarmDeny)
        runCurrent()
        assertTrue(alarmRepository.settingRequests.isEmpty())

        notificationPreference.masterNotificationEnabled.value = true
        viewModel.onAction(MainAction.OnPushAlarmDeny)
        runCurrent()
        assertEquals(listOf(AlarmType.ALL), alarmRepository.settingRequests)
    }

    // ===== 인증과 닉네임 =====

    @Test
    fun `인증을 여러 번 알려도 미리 조회하는 요청은 한 번만 보낸다`() = runTest {
        notificationPreference.fcmTokenRegistered = true
        val viewModel = createViewModel()

        viewModel.onAction(MainAction.OnAuthenticated)
        viewModel.onAction(MainAction.OnAuthenticated)
        runCurrent()

        assertEquals(1, userRepository.userInfoRequestCount)
        assertEquals(1, userRepository.nicknameRequestCount)
        assertEquals(listOf("fcm-token"), alarmRepository.registeredTokens)
    }

    @Test
    fun `닉네임은 저장소의 값을 따라 바뀐다`() = runTest {
        val viewModel = createViewModel()
        assertNull(viewModel.state.value.nickname)

        userRepository.nickname.value = "링큐"
        runCurrent()
        assertEquals("링큐", viewModel.state.value.nickname)

        userRepository.nickname.value = null
        runCurrent()
        assertNull(viewModel.state.value.nickname)
    }

    @Test
    fun `저장된 닉네임을 기다리면 바로 상태에 반영된다`() = runTest {
        val viewModel = createViewModel()
        userRepository.onLoadSavedNickname = { userRepository.nickname.value = "저장된 닉네임" }

        viewModel.awaitCachedNickname()

        assertEquals("저장된 닉네임", viewModel.state.value.nickname)
    }

    @Test
    fun `네트워크 연결은 화면이 보는 동안 감지한 값을 따른다`() = runTest {
        val viewModel = createViewModel()
        isConnected.value = false
        assertTrue(viewModel.isConnected.value)

        backgroundScope.launch { viewModel.isConnected.collect {} }
        runCurrent()

        assertFalse(viewModel.isConnected.value)
    }
}
