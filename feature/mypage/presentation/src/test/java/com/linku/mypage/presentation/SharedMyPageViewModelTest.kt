package com.linku.mypage.presentation

import com.linku.core.domain.model.UserInfo
import com.linku.core.domain.model.auth.LoginType
import com.linku.core.domain.model.auth.UserSession
import com.linku.core.domain.repository.FakeAlarmRepository
import com.linku.core.domain.testing.MainDispatcherRule
import com.linku.core.domain.testing.collectValues
import com.linku.core.domain.usecase.FakeUserRepository
import com.linku.mypage.domain.usecase.LogoutUseCase
import com.linku.mypage.presentation.action.MyPageAction
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** [SharedMyPageViewModel]의 사용자 정보 조회와 로그아웃, 탈퇴의 실패 안내를 확인합니다. */
@OptIn(ExperimentalCoroutinesApi::class)
class SharedMyPageViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    /** 사용자 정보 조회가 돌려줄 결과 */
    private var onGetUserInfo: suspend () -> Result<UserInfo> = { Result.success(userInfo()) }
    private val userRepository = FakeUserRepository(onGetUserInfo = { onGetUserInfo() })
    private val alarmRepository = FakeAlarmRepository()

    private fun TestScope.createViewModel(
        authPreference: MyPageAuthPreference = MyPageAuthPreference(),
    ) = SharedMyPageViewModel(
        userRepository = userRepository,
        alarmRepository = alarmRepository,
        authPreference = authPreference,
        logoutUseCase = LogoutUseCase(userRepository, alarmRepository, applicationScope = backgroundScope),
    ).also { runCurrent() }

    // ===== 조회 =====

    @Test
    fun `첫 화면에 들어오면 사용자 정보와 읽지 않은 알림을 조회한다`() = runTest {
        val response = CompletableDeferred<Unit>()
        onGetUserInfo = { response.await(); Result.success(userInfo("링큐")) }
        alarmRepository.unreadResult = Result.success(true)
        val viewModel = createViewModel()

        viewModel.onAction(MyPageAction.OnEnter)
        runCurrent()
        assertTrue(viewModel.state.value.isLoading)
        assertTrue(viewModel.state.value.isUnreadAlarmExists)

        response.complete(Unit)
        runCurrent()
        assertFalse(viewModel.state.value.isLoading)
        assertEquals("링큐", viewModel.state.value.userInfo?.nickname)
    }

    @Test
    fun `다시 조회하지 못하면 이전 정보를 두고 이유를 남긴다`() = runTest {
        val viewModel = createViewModel()
        viewModel.onAction(MyPageAction.OnEnter)
        runCurrent()
        onGetUserInfo = { Result.failure(IllegalStateException("조회 실패")) }

        viewModel.onAction(MyPageAction.OnEnter)
        runCurrent()

        assertEquals(userInfo(), viewModel.state.value.userInfo)
        assertEquals("조회 실패", viewModel.state.value.error)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun `로그인하지 않았으면 조회하지 않고 이유만 남긴다`() = runTest {
        val viewModel = createViewModel(MyPageAuthPreference(userId = null))

        viewModel.onAction(MyPageAction.OnEnter)
        runCurrent()

        assertEquals("로그인이 필요합니다.", viewModel.state.value.error)
        assertEquals(0, userRepository.userInfoRequestCount)
    }

    @Test
    fun `하위 화면에서는 조회한 정보가 없을 때만 조회한다`() = runTest {
        val viewModel = createViewModel()

        viewModel.onAction(MyPageAction.OnSubScreenEnter)
        runCurrent()
        assertEquals(userInfo(), viewModel.state.value.userInfo)
        assertEquals(1, userRepository.userInfoRequestCount)

        viewModel.onAction(MyPageAction.OnSubScreenEnter)
        runCurrent()
        assertEquals(1, userRepository.userInfoRequestCount)
    }

    @Test
    fun `저장된 로그인 정보와 닉네임, 미리 조회한 사용자 정보를 바로 보인다`() = runTest {
        val session = UserSession(isLoggedIn = true, loginType = LoginType.KAKAO)
        userRepository.cachedUserInfo.value = userInfo("미리 조회한 닉네임")
        val viewModel = createViewModel(
            MyPageAuthPreference(cachedNickname = "저장된 닉네임", session = session),
        )

        assertEquals(session, viewModel.state.value.session)
        assertEquals("저장된 닉네임", viewModel.state.value.cachedNickname)
        assertEquals("미리 조회한 닉네임", viewModel.state.value.userInfo?.nickname)

        // 하위 화면에서 프로필을 바꾸면 저장소가 다시 조회한 정보를 이어서 반영
        userRepository.cachedUserInfo.value = userInfo("바꾼 닉네임")
        runCurrent()
        assertEquals("바꾼 닉네임", viewModel.state.value.userInfo?.nickname)
    }

    @Test
    fun `저장된 닉네임이 비어 있으면 표시하지 않는다`() = runTest {
        assertNull(createViewModel(MyPageAuthPreference(cachedNickname = " ")).state.value.cachedNickname)
    }

    // ===== 로그아웃과 탈퇴 =====

    @Test
    fun `로그아웃에 실패하면 한 번 알리고 성공하면 알리지 않는다`() = runTest {
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)

        userRepository.onLogout = { Result.failure(IllegalStateException()) }
        viewModel.onAction(MyPageAction.OnLogoutConfirm)
        runCurrent()
        assertEquals(listOf(MyPageEvent.LogoutFailed("로그아웃에 실패했습니다.")), events)

        userRepository.onLogout = { Result.success(Unit) }
        viewModel.onAction(MyPageAction.OnLogoutConfirm)
        runCurrent()
        assertEquals(1, events.size)
    }

    @Test
    fun `탈퇴 사유를 보내고 실패하면 이유와 함께 알린다`() = runTest {
        val reasons = mutableListOf<String>()
        userRepository.onDeleteUser = { reason ->
            reasons += reason
            Result.failure(IllegalStateException("서버 오류"))
        }
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)

        viewModel.onAction(MyPageAction.OnWithdrawalConfirm("자주 쓰지 않아요"))
        runCurrent()
        assertEquals(listOf("자주 쓰지 않아요"), reasons)
        assertEquals(
            listOf(MyPageEvent.WithdrawalFailed("회원 탈퇴에 실패했습니다: 서버 오류")),
            events,
        )

        userRepository.onDeleteUser = { Result.success(Unit) }
        viewModel.onAction(MyPageAction.OnWithdrawalConfirm("자주 쓰지 않아요"))
        runCurrent()
        assertEquals(1, events.size)
    }
}
