package com.linku.splash.presentation

import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.preference.FakeNotificationPreference
import com.linku.core.domain.testing.MainDispatcherRule
import com.linku.core.domain.testing.collectValues
import com.linku.core.domain.testing.unsupported
import com.linku.splash.domain.usecase.AutoLoginUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** [SplashViewModel]의 알림 권한 요청 여부와 자동 로그인 결과에 따른 이동을 확인합니다. */
@OptIn(ExperimentalCoroutinesApi::class)
class SplashViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val notificationPreference = FakeNotificationPreference()

    /** 스플래시를 띄웁니다. 기본값은 로그인한 적이 있는 사용자입니다. */
    private fun createViewModel(
        refreshToken: String? = "refresh",
        isLoggedIn: Flow<Boolean> = flowOf(true),
    ): SplashViewModel {
        val authPreference = object : AuthPreference by unsupported() {
            override val isLoggedIn = isLoggedIn
            override suspend fun getRefreshToken(): String? = refreshToken
        }
        return SplashViewModel(notificationPreference, authPreference, AutoLoginUseCase(authPreference))
    }

    // ===== 알림 권한 =====

    @Test
    fun `알림 권한을 물은 적이 없으면 한 번만 묻고 창이 닫힌 뒤 애니메이션을 시작한다`() = runTest {
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)

        // 권한 창이 열린 동안 화면이 다시 만들어지는 경우를 함께 확인
        repeat(2) { viewModel.onAction(SplashAction.OnPermissionCheck(isPermissionRequired = true)) }
        runCurrent()
        assertEquals(listOf<SplashEvent>(SplashEvent.RequestNotificationPermission), events)
        assertTrue(notificationPreference.systemPermissionRequested)
        assertFalse(viewModel.state.value.isPermissionChecked)

        viewModel.onAction(SplashAction.OnPermissionResult)
        assertTrue(viewModel.state.value.isPermissionChecked)
    }

    @Test
    fun `이미 물었거나 권한이 필요 없는 기기면 묻지 않고 애니메이션을 시작한다`() = runTest {
        val notRequired = createViewModel()
        val notRequiredEvents = collectValues(notRequired.events)
        notRequired.onAction(SplashAction.OnPermissionCheck(isPermissionRequired = false))
        runCurrent()
        assertTrue(notRequired.state.value.isPermissionChecked)
        assertTrue(notRequiredEvents.isEmpty())
        assertFalse(notificationPreference.systemPermissionRequested)

        notificationPreference.systemPermissionRequested = true
        val alreadyAsked = createViewModel()
        val alreadyAskedEvents = collectValues(alreadyAsked.events)
        alreadyAsked.onAction(SplashAction.OnPermissionCheck(isPermissionRequired = true))
        runCurrent()
        assertTrue(alreadyAsked.state.value.isPermissionChecked)
        assertTrue(alreadyAskedEvents.isEmpty())
    }

    // ===== 자동 로그인 =====

    @Test
    fun `자동 로그인에 성공하면 홈으로 이동한다`() = runTest {
        assertEquals(listOf<SplashEvent>(SplashEvent.NavigateToHome), finishAnimation(createViewModel()))
    }

    @Test
    fun `로그인한 적이 없거나 확인하지 못하면 로그인 화면으로 이동한다`() = runTest {
        val viewModels = listOf(
            createViewModel(refreshToken = null),
            createViewModel(refreshToken = " "),
            createViewModel(isLoggedIn = flowOf(false)),
            createViewModel(isLoggedIn = flow { throw IllegalStateException("읽기 실패") }),
        )

        viewModels.forEach { viewModel ->
            assertEquals(listOf<SplashEvent>(SplashEvent.NavigateToLogin), finishAnimation(viewModel))
        }
    }

    @Test
    fun `자동 로그인하는 중에 다시 요청해도 한 번만 이동한다`() = runTest {
        val loginResult = CompletableDeferred<Boolean>()
        val viewModel = createViewModel(isLoggedIn = flow { emit(loginResult.await()) })
        val events = collectValues(viewModel.events)

        viewModel.onAction(SplashAction.OnAnimationFinish)
        runCurrent()
        viewModel.onAction(SplashAction.OnAnimationFinish)
        runCurrent()
        assertTrue(events.isEmpty())

        loginResult.complete(true)
        runCurrent()
        assertEquals(listOf<SplashEvent>(SplashEvent.NavigateToHome), events)
    }

    /** 애니메이션을 끝내고 그 결과로 받은 이벤트를 반환합니다. */
    private fun TestScope.finishAnimation(viewModel: SplashViewModel): List<SplashEvent> {
        val events = collectValues(viewModel.events)
        viewModel.onAction(SplashAction.OnAnimationFinish)
        runCurrent()
        return events
    }
}
