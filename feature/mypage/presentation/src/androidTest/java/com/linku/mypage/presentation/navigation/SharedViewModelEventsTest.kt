package com.linku.mypage.presentation.navigation

import androidx.activity.ComponentActivity
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.domain.model.auth.Interest
import com.linku.core.domain.model.auth.NicknameError
import com.linku.core.domain.model.auth.Purpose
import com.linku.core.domain.model.auth.UserSession
import com.linku.core.domain.model.user.UserInfo
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.repository.FakeAlarmRepository
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.EmptyResult
import com.linku.core.domain.testing.unsupported
import com.linku.core.domain.usecase.FakeUserRepository
import com.linku.core.navigation.AppNavigator
import com.linku.core.navigation.LocalSharedViewModelStoreOwner
import com.linku.core.navigation.key.InterestSelectionKey
import com.linku.core.navigation.key.MyPageKey
import com.linku.core.navigation.key.PurposeSelectionKey
import com.linku.core.navigation.key.ServiceQuitKey
import com.linku.core.navigation.rememberNavigationEntries
import com.linku.core.navigation.rememberNavigationState
import com.linku.core.presentation.mvi.ObserveAsEvents
import com.linku.core.presentation.text.toUiText
import com.linku.mypage.domain.usecase.LogoutUseCase
import com.linku.mypage.presentation.CustomInfoEvent
import com.linku.mypage.presentation.MyPageEvent
import com.linku.mypage.presentation.SharedCustomInfoViewModel
import com.linku.mypage.presentation.SharedMyPageViewModel
import com.linku.mypage.presentation.action.CustomInfoAction
import com.linku.mypage.presentation.action.MyPageAction
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 겹쳐 쌓인 두 화면이 ViewModel을 함께 쓸 때, 보이는 화면만 이벤트를 한 번 처리하는지 검증합니다.
 *
 * 화면은 비워 두고 ViewModel과 이벤트 수집, 화면의 부모와 백스택은 실제 구현을 씁니다.
 */
@RunWith(AndroidJUnit4::class)
class SharedViewModelEventsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** 이벤트를 받은 화면의 키와 받은 이벤트를 순서대로 기록한 목록 */
    private val received = mutableListOf<Pair<NavKey, Any>>()

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val userRepository = FakeUserRepository(onGetUserInfo = { AppResult.Success(savedInfo) })
    private val viewModelFactory = viewModelFactory {
        initializer { SharedCustomInfoViewModel(userRepository, LoggedInPreference()) }
        initializer {
            val alarmRepository = FakeAlarmRepository()
            SharedMyPageViewModel(
                userRepository = userRepository,
                alarmRepository = alarmRepository,
                authPreference = LoggedInPreference(),
                logoutUseCase = LogoutUseCase(userRepository, alarmRepository, applicationScope),
            )
        }
    }

    private lateinit var navigator: AppNavigator
    private lateinit var myPageViewModel: SharedMyPageViewModel
    private lateinit var customInfoViewModel: SharedCustomInfoViewModel

    @Before
    fun setUp() = compose.setContent {
        val navigation = rememberNavigationState(MyPageKey)
        navigator = remember(navigation) { AppNavigator(navigation) }
        val registered = remember(navigator) {
            entryProvider<NavKey> { myPageEntries(navigator) }
        }

        NavDisplay(
            // 화면의 구분자와 부모는 등록된 값을 그대로 쓰고 내용만 이벤트 수집으로 바꿈
            entries = rememberNavigationEntries(navigation) { key ->
                val entry = registered(key)
                NavEntry(key, contentKey = entry.contentKey, metadata = entry.metadata) {
                    EventCollector(key)
                }
            },
            transitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
            popTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
            onBack = { navigator.goBack() },
        )
    }

    @After
    fun tearDown() = applicationScope.cancel()

    @Test
    fun 단계별_저장_결과는_저장을_요청한_화면만_한_번_받는다() {
        userRepository.onUpdateUserInfo = { AppResult.Success(Unit) }
        open(PurposeSelectionKey)

        send(CustomInfoAction.OnPurposesSubmit(setOf(Purpose.WORK)))
        val purposesSaved = PurposeSelectionKey to CustomInfoEvent.PurposesSaved
        assertReceived(purposesSaved)

        // 새로 열린 화면이 앞 단계의 결과를 다시 받지 않아야 함
        open(InterestSelectionKey)
        assertReceived(purposesSaved)

        send(CustomInfoAction.OnInterestsSubmit(setOf(Interest.DESIGN)))
        val interestsSaved = InterestSelectionKey to CustomInfoEvent.InterestsSaved
        assertReceived(purposesSaved, interestsSaved)

        // 아래에 가려졌던 화면도 돌아온 뒤 뒤늦게 받지 않아야 함
        goBack()
        assertReceived(purposesSaved, interestsSaved)
    }

    @Test
    fun 저장이_끝나기_전에_이전_화면으로_돌아가면_이전_화면이_실패를_한_번_알린다() {
        val response = CompletableDeferred<EmptyResult<NicknameError>>()
        userRepository.onUpdateUserInfo = { response.await() }
        open(PurposeSelectionKey)
        open(InterestSelectionKey)

        send(CustomInfoAction.OnInterestsSubmit(setOf(Interest.DESIGN)))
        goBack()
        assertTrue(received.isEmpty())

        compose.runOnIdle { response.complete(AppResult.Failure(NicknameError.Duplicated)) }
        assertReceived(PurposeSelectionKey to CustomInfoEvent.SaveFailed(NicknameError.Duplicated.toUiText()))
    }

    @Test
    fun 로그아웃과_탈퇴의_실패는_요청한_화면만_한_번_받는다() {
        userRepository.onLogout = { AppResult.Failure(DataError.Network.NO_INTERNET) }
        userRepository.onDeleteUser = { AppResult.Failure(DataError.Network.NO_INTERNET) }

        compose.runOnIdle { myPageViewModel.onAction(MyPageAction.OnLogoutConfirm) }
        compose.waitForIdle()
        assertEquals(listOf<NavKey>(MyPageKey), received.map { it.first })
        assertTrue(received.last().second is MyPageEvent.LogoutFailed)

        open(ServiceQuitKey)
        compose.runOnIdle { myPageViewModel.onAction(MyPageAction.OnWithdrawalConfirm("사유")) }
        compose.waitForIdle()
        assertEquals(listOf(MyPageKey, ServiceQuitKey), received.map { it.first })
        assertTrue(received.last().second is MyPageEvent.WithdrawalFailed)

        goBack()
        assertEquals(2, received.size)
    }

    // ===== 이동과 확인 =====

    /**
     * 화면마다 앱과 같은 ViewModel을 얻어, 받은 이벤트만 기록하는 빈 화면입니다.
     *
     * @param key 그릴 화면의 키
     */
    @Composable
    private fun EventCollector(key: NavKey) {
        when (key) {
            // 첫 화면은 자기 ViewModel을, 위에 쌓인 화면은 부모의 ViewModel을 씀
            MyPageKey, ServiceQuitKey -> {
                myPageViewModel = sharedProvider(ownsViewModel = key == MyPageKey)[SharedMyPageViewModel::class.java]
                ObserveAsEvents(myPageViewModel.events) { received += key to it }
            }

            else -> {
                customInfoViewModel =
                    sharedProvider(ownsViewModel = key == PurposeSelectionKey)[SharedCustomInfoViewModel::class.java]
                ObserveAsEvents(customInfoViewModel.events) { received += key to it }
            }
        }
    }

    @Composable
    private fun sharedProvider(ownsViewModel: Boolean): ViewModelProvider {
        val owner: ViewModelStoreOwner = if (ownsViewModel) {
            checkNotNull(LocalViewModelStoreOwner.current)
        } else {
            LocalSharedViewModelStoreOwner.current
        }
        return remember(owner) { ViewModelProvider(owner, viewModelFactory) }
    }

    private fun open(key: NavKey) {
        compose.runOnIdle { navigator.navigate(key) }
        compose.waitForIdle()
    }

    private fun goBack() {
        compose.runOnIdle { navigator.goBack() }
        compose.waitForIdle()
    }

    private fun send(action: CustomInfoAction) {
        compose.runOnIdle { customInfoViewModel.onAction(action) }
        compose.waitForIdle()
    }

    private fun assertReceived(vararg expected: Pair<NavKey, Any>) =
        compose.runOnIdle { assertEquals(expected.toList(), received) }

    /** 로그인한 사용자의 정보만 돌려주는 [AuthPreference]입니다. */
    private class LoggedInPreference : AuthPreference by unsupported() {
        override val sessionState: Flow<UserSession> = flowOf(UserSession())
        override suspend fun getUserId(): Long? = 1L
        override suspend fun getCachedNickname(): String? = null
    }

    private companion object {
        val savedInfo = UserInfo(
            nickname = "링큐",
            email = "user@example.com",
            gender = "FEMALE",
            jobId = 1L,
            jobName = "직업",
            myLinku = 0L,
            myFolder = 0L,
            myAiLinku = 0L,
            purposes = listOf(Purpose.STUDY.displayName),
            interests = listOf(Interest.IT.displayName),
        )
    }
}
