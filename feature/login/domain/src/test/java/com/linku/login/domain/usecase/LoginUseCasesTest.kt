package com.linku.login.domain.usecase

import com.linku.core.domain.model.auth.LoginError
import com.linku.core.domain.model.auth.LoginResult
import com.linku.core.domain.model.auth.LoginType
import com.linku.core.domain.model.auth.RecoverResult
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.usecase.FakeAuthPreference
import com.linku.core.domain.usecase.FakeAuthRepository
import com.linku.core.domain.usecase.FakeUserRepository
import com.linku.core.domain.usecase.LoginRequest
import com.linku.core.domain.usecase.SavedTokens
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 이메일 로그인, 계정 복구, 인증 정보 정리 유스케이스가 기존 로그인 화면의 동작과 같은
 * 저장 규칙을 지키는지 검증합니다.
 */
class LoginUseCasesTest {

    /** 정상 로그인 응답이면 [EmailLoginOutcome.Authenticated]를 돌려주는지 검증합니다. */
    @Test
    fun `active account returns authenticated`() = runTest {
        val result = loginResult(status = "ACTIVE")
        val useCase = LoginWithEmailUseCase(FakeAuthRepository(AppResult.Success(result)))

        val outcome = useCase("a@b.com", "pw")

        assertEquals(AppResult.Success(EmailLoginOutcome.Authenticated(result)), outcome)
    }

    /** 탈퇴 유예기간 계정이면 [EmailLoginOutcome.RecoveryRequired]를 돌려주는지 검증합니다. */
    @Test
    fun `inactive account returns recovery required`() = runTest {
        val result = loginResult(status = "INACTIVE")
        val useCase = LoginWithEmailUseCase(FakeAuthRepository(AppResult.Success(result)))

        val outcome = useCase("a@b.com", "pw")

        assertEquals(AppResult.Success(EmailLoginOutcome.RecoveryRequired(result)), outcome)
    }

    /** 입력한 이메일과 비밀번호를 그대로 저장소에 전달하는지 검증합니다. */
    @Test
    fun `login sends the entered email and password`() = runTest {
        val repository = FakeAuthRepository(AppResult.Success(loginResult(status = "ACTIVE")))

        LoginWithEmailUseCase(repository)("a@b.com", "pw")

        assertEquals(listOf(LoginRequest("a@b.com", "pw")), repository.loginRequests)
    }

    /** 로그인하지 못하면 저장소가 알린 이유를 그대로 돌려주는지 검증합니다. */
    @Test
    fun `로그인에 실패하면 이유를 그대로 반환한다`() = runTest {
        listOf(
            LoginError.InvalidCredentials,
            LoginError.Inactive,
            LoginError.Data(DataError.Network.NO_INTERNET),
        ).forEach { error ->
            val useCase = LoginWithEmailUseCase(FakeAuthRepository(AppResult.Failure(error)))

            assertEquals(AppResult.Failure(error), useCase("a@b.com", "wrong"))
        }
    }

    /** 복구에 성공하면 복구 API가 내려준 새 토큰과 로그인 응답의 사용자 ID로 정식 세션을 저장하는지 검증합니다. */
    @Test
    fun `recover success saves the new tokens with the pending user id`() = runTest {
        val preference = FakeAuthPreference()
        val useCase = RecoverAccountUseCase(
            FakeUserRepository(AppResult.Success(RecoverResult("new-access", "new-refresh"))),
            preference,
        )

        val outcome = useCase { 42L }

        assertEquals(AppResult.Success(RecoverAccountOutcome.Recovered), outcome)
        assertEquals(listOf(SavedTokens("new-access", "new-refresh", 42L, LoginType.EMAIL)), preference.savedTokens)
        assertFalse(preference.cleared)
    }

    /** 복구 응답을 기다리는 동안 모달이 닫혀 이어서 처리할 정보가 없으면 아무것도 저장하지 않는지 검증합니다. */
    @Test
    fun `recover success without a pending login is ignored`() = runTest {
        val preference = FakeAuthPreference()
        val useCase = RecoverAccountUseCase(
            FakeUserRepository(AppResult.Success(RecoverResult("new-access", "new-refresh"))),
            preference,
        )

        val outcome = useCase { null }

        assertEquals(AppResult.Success(RecoverAccountOutcome.Ignored), outcome)
        assertTrue(preference.savedTokens.isEmpty())
        assertFalse(preference.cleared)
    }

    /** 복구에 실패하면 임시 저장된 토큰을 정리하고 실패 원인을 돌려주는지 검증합니다. */
    @Test
    fun `recover failure clears the temporary tokens`() = runTest {
        val preference = FakeAuthPreference()
        val error = DataError.Network.REJECTED
        val useCase = RecoverAccountUseCase(FakeUserRepository(AppResult.Failure(error)), preference)

        val outcome = useCase { 42L }

        assertEquals(AppResult.Failure(error), outcome)
        assertTrue(preference.cleared)
        assertTrue(preference.savedTokens.isEmpty())
    }

    /** 복구 응답이 도착한 뒤에 보류 정보를 꺼내는지(응답 전에 꺼내지 않는지) 검증합니다. */
    @Test
    fun `pending user id is consumed after the recover call returns`() = runTest {
        val events = mutableListOf<String>()
        val useCase = RecoverAccountUseCase(
            FakeUserRepository(AppResult.Success(RecoverResult("a", "r"))) { events += "recover" },
            FakeAuthPreference(),
        )

        useCase {
            events += "consume"
            1L
        }

        assertEquals(listOf("recover", "consume"), events)
    }

    /** 인증 정보 정리 유스케이스가 저장소를 비우는지 검증합니다. */
    @Test
    fun `clear auth session clears the preference`() = runTest {
        val preference = FakeAuthPreference()

        ClearAuthSessionUseCase(preference)()

        assertTrue(preference.cleared)
    }

    private fun loginResult(status: String) = LoginResult(
        userId = 7L,
        accessToken = "access",
        refreshToken = "refresh",
        status = status,
        inactiveDate = null,
    )
}
