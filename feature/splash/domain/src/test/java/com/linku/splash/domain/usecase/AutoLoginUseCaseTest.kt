package com.linku.splash.domain.usecase

import com.linku.splash.domain.model.AutoLoginState
import com.linku.core.domain.usecase.FakeAuthPreference
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.coroutines.cancellation.CancellationException

/** 자동 로그인 유스케이스가 저장된 로그인 상태에 맞는 결과를 돌려주는지 검증합니다. */
class AutoLoginUseCaseTest {

    /** 이미 로그인된 상태이면 자동 로그인에 성공하는지 검증합니다. */
    @Test
    fun `auto login succeeds when already logged in`() = runTest {
        val useCase = AutoLoginUseCase(FakeAuthPreference(loggedIn = flowOf(true)))

        assertEquals(AutoLoginState.Success, useCase())
    }

    /** 로그인 상태가 아니면 자동 로그인에 실패하는지 검증합니다. */
    @Test
    fun `auto login fails when not logged in`() = runTest {
        val useCase = AutoLoginUseCase(FakeAuthPreference(loggedIn = flowOf(false)))

        assertEquals(AutoLoginState.Failed(), useCase())
    }

    /** 코루틴 취소는 삼키지 않고 그대로 다시 던지는지 검증합니다. */
    @Test
    fun `auto login rethrows cancellation`() = runTest {
        val preference = FakeAuthPreference(loggedIn = flow { throw CancellationException("cancelled") })

        assertThrows(CancellationException::class.java) {
            kotlinx.coroutines.runBlocking { AutoLoginUseCase(preference)() }
        }
    }

    /** 로그인 상태를 읽다 실패해도 세션을 지우지 않고 실패로만 처리하는지 검증합니다. */
    @Test
    fun `auto login fails without clearing when reading the login state fails`() = runTest {
        val preference = FakeAuthPreference(loggedIn = flow { throw IllegalStateException("network") })

        assertTrue(AutoLoginUseCase(preference)() is AutoLoginState.Failed)
        assertFalse(preference.cleared)
    }

    /** 로그인 상태를 읽다 예외가 나면 화면에서 기록할 수 있도록 원인을 그대로 담는지 검증합니다. */
    @Test
    fun `로그인 상태를 읽다 예외가 나면 원인을 담은 실패를 반환한다`() = runTest {
        val cause = IllegalStateException("network")
        val preference = FakeAuthPreference(loggedIn = flow { throw cause })

        val result = AutoLoginUseCase(preference)()

        assertEquals(AutoLoginState.Failed(cause = cause), result)
    }
}
