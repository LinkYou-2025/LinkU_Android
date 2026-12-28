package com.linku.navigation

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.SavedStateHandle
import androidx.navigation3.runtime.NavKey
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.MainAction
import com.linku.MainViewModel
import com.linku.core.domain.model.alarm.AlarmType
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.preference.FakeNotificationPreference
import com.linku.core.domain.repository.FakeAlarmRepository
import com.linku.core.domain.repository.FakeSessionRepository
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.session.SessionEndReason
import com.linku.core.domain.testing.unsupported
import com.linku.core.domain.usecase.FakeUserRepository
import com.linku.core.domain.usecase.FirstPushAlarmAllowedUseCase
import com.linku.core.domain.usecase.ReRegisterFcmTokenUseCase
import com.linku.core.navigation.AppNavigator
import com.linku.core.navigation.key.CurationKey
import com.linku.core.navigation.key.EmailLoginKey
import com.linku.core.navigation.key.HomeKey
import com.linku.core.navigation.key.InvitationKey
import com.linku.core.navigation.key.LinkDetailKey
import com.linku.core.navigation.key.LoginKey
import com.linku.core.navigation.key.SaveLinkKey
import com.linku.core.navigation.key.SignUpNicknameKey
import com.linku.core.navigation.key.SplashKey
import com.linku.network.NetworkMonitor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 로그인하기 전이나 화면이 복원될 때 들어온 공유, 초대, 알림을 언제 여는지 검증합니다.
 *
 * 화면은 비워 두고 [MainViewModel]과 화면 이동의 연결은 실제 구현을 씁니다.
 */
@RunWith(AndroidJUnit4::class)
class PendingRequestTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val restorationTester = StateRestorationTester(compose)
    private val screens = ScreenLog()
    private lateinit var appState: AppState

    /** 지금 [viewModel]이 읽는 로그인 상태. 되살아난 앱과 종료되기 전의 앱이 서로 영향을 주지 않도록 새로 만듦 */
    private var isLoggedIn = MutableStateFlow(false)
    private val sessionRepository = FakeSessionRepository()
    private var savedStateHandle = SavedStateHandle()
    private lateinit var viewModel: MainViewModel

    @Before
    fun setUp() {
        compose.runOnUiThread { viewModel = createViewModel() }
        restorationTester.setContent {
            // 복원할 때는 프로세스와 함께 새로 만든 ViewModel을 읽음
            val viewModel = viewModel
            appState = rememberAppState(SplashKey)
            RestoredSessionEffect(appState, viewModel)
            SharedUrlEffect(appState, viewModel)
            MainEventEffect(appState, viewModel, onShowPushAlarmDialog = {})
            BlankScreenHost(appState, screens)
        }
    }

    // ===== 가입하는 중에 들어온 요청 =====

    @Test
    fun 가입하는_중에_URL을_공유받으면_단계를_유지하고_로그인한_뒤_저장_화면을_연다() {
        openNicknameStep()
        val step = screens.current

        send(MainAction.OnSharedTextReceive("이 글 $SHARED_URL"))
        assertEquals(SignUpNicknameKey, currentKey())
        assertSame(step, screens.current)

        logIn()
        assertEquals(SaveLinkKey(SHARED_URL), currentKey())
        pressBack()
        assertEquals(HomeKey, currentKey())
    }

    @Test
    fun 가입하는_중에_초대_링크를_열면_단계로_돌아왔다가_로그인한_뒤_이어서_처리한다() {
        openNicknameStep()
        val step = screens.current
        val input = screens.parent

        move { openInvitation(TOKEN) }
        assertInvitationOpen()

        // 초대 화면은 로그인하지 않았으면 토큰을 맡기고 로그인으로 보냄
        send(MainAction.OnInvitationPostpone(TOKEN))
        move { openLogin() }
        assertEquals(SignUpNicknameKey, currentKey())
        assertSame(step, screens.current)
        assertSame(input, screens.parent)

        logIn()
        assertInvitationOpen()
        pressBack()
        assertEquals(HomeKey, currentKey())
    }

    @Test
    fun 로그인_화면에서_알림을_누르면_로그인한_뒤_알림의_대상을_연다() {
        move { openLogin() }

        send(MainAction.OnNotificationOpen(AlarmType.LINK, targetId = 7L, alarmId = null))
        assertEquals(LoginKey, currentKey())

        logIn()
        assertEquals(LinkDetailKey(7L), currentKey())
        pressBack()
        assertEquals(HomeKey, currentKey())
    }

    // ===== 로그인한 뒤에 들어온 요청 =====

    @Test
    fun 초대를_처리하는_동안_공유받은_URL은_초대가_끝난_뒤에_연다() {
        logIn()
        move { openInvitation(TOKEN) }

        send(MainAction.OnSharedTextReceive(SHARED_URL))
        assertInvitationOpen()

        move { goBack() }
        assertEquals(SaveLinkKey(SHARED_URL), currentKey())
    }

    @Test
    fun 만료된_세션으로_연_초대는_다시_로그인한_뒤_이어서_처리한다() {
        logIn()
        move { openInvitation(TOKEN) }

        endSession(SessionEndReason.EXPIRED)
        assertEquals(LoginKey, currentKey())

        logIn()
        assertInvitationOpen()
    }

    // ===== 복원 =====

    @Test
    fun 로그인한_채_복원되면_보던_화면에서_새로_누른_알림을_바로_연다() {
        logIn()
        move { selectTab(CurationKey) }

        restoreProcess(isStillLoggedIn = true)
        assertEquals(CurationKey, currentKey())
        assertTrue(compose.runOnIdle { viewModel.state.value.isAuthenticated })

        send(MainAction.OnNotificationOpen(AlarmType.LINK, targetId = 7L, alarmId = null))
        assertEquals(LinkDetailKey(7L), currentKey())
    }

    @Test
    fun 종료된_동안_세션이_끝났으면_복원된_화면_대신_로그인_화면만_보인다() {
        logIn()
        move { selectTab(CurationKey) }
        move { navigate(LinkDetailKey(1L)) }

        restoreProcess(isStillLoggedIn = false)

        assertEquals(LoginKey, currentKey())
        assertFalse(compose.runOnIdle { appState.navigation.hasTabs })
        assertFalse(compose.runOnIdle { viewModel.state.value.isAuthenticated })
    }

    // ===== 이동과 확인 =====

    private fun createViewModel(): MainViewModel {
        val alarmRepository = FakeAlarmRepository()
        return MainViewModel(
            savedStateHandle = savedStateHandle,
            notificationPreference = FakeNotificationPreference(),
            authPreference = object : AuthPreference by unsupported() {
                override val isLoggedIn = this@PendingRequestTest.isLoggedIn
                override suspend fun getUserId(): Long = 1L
            },
            userRepository = FakeUserRepository(onGetUserInfo = { AppResult.Failure(DataError.Network.UNKNOWN) }),
            sessionRepository = sessionRepository,
            firstPushAlarmAllowedUseCase = FirstPushAlarmAllowedUseCase(alarmRepository),
            reRegisterFcmTokenUseCase = ReRegisterFcmTokenUseCase(alarmRepository),
            alarmRepository = alarmRepository,
            networkMonitor = object : NetworkMonitor {
                override val isConnected = MutableStateFlow(true)
            },
        )
    }

    private fun openNicknameStep() {
        move { openLogin() }
        move { navigate(EmailLoginKey) }
        move { navigate(SignUpNicknameKey) }
    }

    /** 로그인이나 가입에 성공한 것처럼 세션을 저장하고 첫 화면을 엽니다. */
    private fun logIn() {
        compose.runOnIdle {
            isLoggedIn.value = true
            runBlocking { openMainAfterLogin(appState, viewModel) }
        }
        compose.waitForIdle()
    }

    private fun endSession(reason: SessionEndReason) {
        compose.runOnIdle {
            sessionRepository.pendingReason = reason
            isLoggedIn.value = false
        }
        compose.waitForIdle()
    }

    /**
     * 앱이 백그라운드에서 종료되었다가 저장된 상태로 되살아난 것처럼 화면과 ViewModel을 다시 만듭니다.
     *
     * @param isStillLoggedIn 종료된 동안에도 세션이 이어졌는지 여부
     */
    private fun restoreProcess(isStillLoggedIn: Boolean) {
        compose.runOnIdle {
            val saved = savedStateHandle.keys().associateWith { key -> savedStateHandle.get<Any>(key) }
            savedStateHandle = SavedStateHandle(saved)
            isLoggedIn = MutableStateFlow(isStillLoggedIn)
            viewModel = createViewModel()
        }
        restorationTester.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
    }

    private fun send(action: MainAction) {
        compose.runOnIdle { viewModel.onAction(action) }
        compose.waitForIdle()
    }

    private fun move(action: AppNavigator.() -> Unit) {
        compose.runOnIdle { appState.navigator.action() }
        compose.waitForIdle()
    }

    private fun pressBack() {
        Espresso.pressBack()
        compose.waitForIdle()
    }

    private fun currentKey(): NavKey = compose.runOnIdle { appState.navigation.currentKey }

    private fun assertInvitationOpen() = assertEquals(TOKEN, (currentKey() as? InvitationKey)?.token)

    private companion object {
        const val TOKEN = "invitation-token"
        const val SHARED_URL = "https://example.com/a"
    }
}
