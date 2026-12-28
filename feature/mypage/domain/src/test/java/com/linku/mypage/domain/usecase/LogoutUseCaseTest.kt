package com.linku.mypage.domain.usecase

import com.linku.core.domain.repository.FakeAlarmRepository
import com.linku.core.domain.usecase.FakeUserRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** [LogoutUseCase]가 FCM 토큰을 지우고, 요청한 화면과 관계없이 로그아웃을 끝까지 처리하는지 검증합니다. */
@OptIn(ExperimentalCoroutinesApi::class)
class LogoutUseCaseTest {

    private val userRepository = FakeUserRepository()
    private val alarmRepository = FakeAlarmRepository()

    private fun TestScope.logoutUseCase() =
        LogoutUseCase(userRepository, alarmRepository, applicationScope = backgroundScope)

    @Test
    fun `FCM 토큰을 서버에서 지우고 로그아웃한다`() = runTest {
        userRepository.onLogout = { Result.success(Unit) }

        assertTrue(logoutUseCase()().isSuccess)
        assertEquals(listOf("fcm-token"), alarmRepository.deletedTokens)
    }

    @Test
    fun `FCM 토큰을 읽지 못해도 로그아웃한다`() = runTest {
        alarmRepository.fcmTokenResult = Result.failure(IllegalStateException())
        userRepository.onLogout = { Result.success(Unit) }

        assertTrue(logoutUseCase()().isSuccess)
        assertTrue(alarmRepository.deletedTokens.isEmpty())
    }

    @Test
    fun `로그아웃 요청에 실패하면 원인을 돌려준다`() = runTest {
        val cause = IllegalStateException("offline")
        userRepository.onLogout = { Result.failure(cause) }

        assertEquals(cause, logoutUseCase()().exceptionOrNull())
    }

    @Test
    fun `기다리던 화면이 사라져도 로그아웃을 끝까지 처리한다`() = runTest {
        val gate = CompletableDeferred<Unit>()
        var isFinished = false
        userRepository.onLogout = {
            gate.await()
            isFinished = true
            Result.success(Unit)
        }
        val logout = logoutUseCase()

        val screen = launch { logout() }
        runCurrent()
        screen.cancelAndJoin()
        gate.complete(Unit)
        runCurrent()

        assertTrue(isFinished)
    }
}
