package com.linku.mypage.presentation.navigation

import androidx.activity.ComponentActivity
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.testing.TestNavHostController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.domain.model.UserInfo
import com.linku.core.domain.model.auth.Interest
import com.linku.core.domain.model.auth.Purpose
import com.linku.core.domain.model.auth.UserSession
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.repository.FakeAlarmRepository
import com.linku.core.domain.testing.unsupported
import com.linku.core.domain.usecase.FakeUserRepository
import com.linku.core.navigation.LinkuRoute
import com.linku.core.presentation.mvi.ObserveAsEvents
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
 * 화면은 비워 두고 ViewModel과 이벤트 수집, 백스택은 실제 구현을 씁니다.
 */
@RunWith(AndroidJUnit4::class)
class SharedViewModelEventsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** 이벤트를 받은 화면의 경로와 받은 이벤트를 순서대로 기록한 목록 */
    private val received = mutableListOf<Pair<String, Any>>()

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val userRepository = FakeUserRepository(onGetUserInfo = { Result.success(savedInfo) })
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

    private lateinit var navigator: TestNavHostController

    @Before
    fun setUp() {
        compose.runOnUiThread {
            navigator = TestNavHostController(compose.activity).apply {
                navigatorProvider.addNavigator(ComposeNavigator())
            }
        }
        compose.setContent {
            NavHost(
                navController = navigator,
                startDestination = LinkuRoute.MY_PAGE,
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
            ) {
                // 두 화면 모두 아래쪽 화면의 백스택 항목에서 ViewModel을 얻음
                listOf(LinkuRoute.MY_PAGE, MyPageRoute.QUIT).forEach { route ->
                    composable(route) {
                        ObserveAsEvents(myPageViewModel().events) { received += route to it }
                    }
                }
                listOf(MyPageRoute.PURPOSE_SELECTION, MyPageRoute.INTEREST_SELECTION).forEach { route ->
                    composable(route) {
                        ObserveAsEvents(customInfoViewModel().events) { received += route to it }
                    }
                }
            }
        }
    }

    @After
    fun tearDown() = applicationScope.cancel()

    @Test
    fun 단계별_저장_결과는_저장을_요청한_화면만_한_번_받는다() {
        userRepository.onUpdateUserInfo = { Result.success(Unit) }
        open(MyPageRoute.PURPOSE_SELECTION)

        send(CustomInfoAction.OnPurposesSubmit(setOf(Purpose.WORK)))
        val purposesSaved = MyPageRoute.PURPOSE_SELECTION to CustomInfoEvent.PurposesSaved
        assertReceived(purposesSaved)

        // 새로 열린 화면이 앞 단계의 결과를 다시 받지 않아야 함
        open(MyPageRoute.INTEREST_SELECTION)
        assertReceived(purposesSaved)

        send(CustomInfoAction.OnInterestsSubmit(setOf(Interest.DESIGN)))
        val interestsSaved = MyPageRoute.INTEREST_SELECTION to CustomInfoEvent.InterestsSaved
        assertReceived(purposesSaved, interestsSaved)

        // 아래에 가려졌던 화면도 돌아온 뒤 뒤늦게 받지 않아야 함
        goBack()
        assertReceived(purposesSaved, interestsSaved)
    }

    @Test
    fun 저장이_끝나기_전에_이전_화면으로_돌아가면_이전_화면이_실패를_한_번_알린다() {
        val response = CompletableDeferred<Result<Unit>>()
        userRepository.onUpdateUserInfo = { response.await() }
        open(MyPageRoute.PURPOSE_SELECTION)
        open(MyPageRoute.INTEREST_SELECTION)

        send(CustomInfoAction.OnInterestsSubmit(setOf(Interest.DESIGN)))
        goBack()
        assertTrue(received.isEmpty())

        compose.runOnIdle { response.complete(Result.failure(IllegalStateException("저장 실패"))) }
        assertReceived(MyPageRoute.PURPOSE_SELECTION to CustomInfoEvent.SaveFailed("저장 실패"))
    }

    @Test
    fun 로그아웃과_탈퇴의_실패는_요청한_화면만_한_번_받는다() {
        userRepository.onLogout = { Result.failure(IllegalStateException("로그아웃 실패")) }
        userRepository.onDeleteUser = { Result.failure(IllegalStateException("탈퇴 실패")) }

        compose.runOnIdle { myPageViewModel().onAction(MyPageAction.OnLogoutConfirm) }
        compose.waitForIdle()
        assertEquals(listOf(LinkuRoute.MY_PAGE), received.map { it.first })
        assertTrue(received.last().second is MyPageEvent.LogoutFailed)

        open(MyPageRoute.QUIT)
        compose.runOnIdle { myPageViewModel().onAction(MyPageAction.OnWithdrawalConfirm("사유")) }
        compose.waitForIdle()
        assertEquals(listOf(LinkuRoute.MY_PAGE, MyPageRoute.QUIT), received.map { it.first })
        assertTrue(received.last().second is MyPageEvent.WithdrawalFailed)

        goBack()
        assertEquals(2, received.size)
    }

    // ===== 이동과 확인 =====

    private fun customInfoViewModel(): SharedCustomInfoViewModel =
        sharedProvider(MyPageRoute.PURPOSE_SELECTION)[SharedCustomInfoViewModel::class.java]

    private fun myPageViewModel(): SharedMyPageViewModel =
        sharedProvider(LinkuRoute.MY_PAGE)[SharedMyPageViewModel::class.java]

    private fun sharedProvider(route: String) =
        ViewModelProvider(navigator.getBackStackEntry(route), viewModelFactory)

    private fun open(route: String) {
        compose.runOnIdle { navigator.navigate(route) }
        compose.waitForIdle()
    }

    private fun goBack() {
        compose.runOnIdle { navigator.popBackStack() }
        compose.waitForIdle()
    }

    private fun send(action: CustomInfoAction) {
        compose.runOnIdle { customInfoViewModel().onAction(action) }
        compose.waitForIdle()
    }

    private fun assertReceived(vararg expected: Pair<String, Any>) =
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
