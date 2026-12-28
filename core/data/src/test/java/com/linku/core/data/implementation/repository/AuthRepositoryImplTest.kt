package com.linku.core.data.implementation.repository

import com.linku.core.data.api.AuthApi
import com.linku.core.data.api.dto.BaseResponse
import com.linku.core.data.api.dto.auth.login.email.LoginRequestDTO
import com.linku.core.data.api.dto.auth.login.email.LoginResponseDTO
import com.linku.core.data.api.dto.auth.login.social.SocialLoginRequestDTO
import com.linku.core.data.api.dto.auth.login.social.SocialLoginResponseDTO
import com.linku.core.data.api.dto.auth.signup.email.SignUpEmailRequestDTO
import com.linku.core.data.api.dto.auth.signup.email.SignUpEmailResponseDTO
import com.linku.core.data.api.dto.auth.signup.email.TokenResponseDTO
import com.linku.core.data.api.dto.auth.signup.social.SocialProfileRequestDTO
import com.linku.core.data.api.dto.auth.signup.social.SocialProfileResponseDTO
import com.linku.core.data.api.dto.auth.signup.social.SocialProfileTokenResponseDTO
import com.linku.core.domain.model.auth.Gender
import com.linku.core.domain.model.auth.Interest
import com.linku.core.domain.model.auth.Job
import com.linku.core.domain.model.auth.LoginError
import com.linku.core.domain.model.auth.LoginType
import com.linku.core.domain.model.auth.Purpose
import com.linku.core.domain.model.auth.SignUpError
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.testing.unsupported
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/** [AuthRepositoryImpl]이 세션을 저장한 뒤에만 로그인과 가입을 성공으로 알리는지 검증합니다. */
class AuthRepositoryImplTest {

    private val api = FakeAuthApi()
    private val preference = FakeAuthPreference()
    private val repository = AuthRepositoryImpl(api, preference)

    // ===== 이메일 로그인 =====

    @Test
    fun `로그인에 성공하면 세션을 저장하고 결과를 돌려준다`() = runTest {
        val result = repository.login(EMAIL, PASSWORD)

        assertEquals(1L, (result as AppResult.Success).data.userId)
        assertEquals(listOf(LoginType.EMAIL), preference.savedSessions)
    }

    @Test
    fun `세션을 저장하지 못하면 로그인을 실패로 알린다`() = runTest {
        preference.saveError = IOException("disk")

        assertEquals(
            AppResult.Failure(LoginError.Data(DataError.Local.UNKNOWN)),
            repository.login(EMAIL, PASSWORD),
        )
    }

    @Test
    fun `기기 정보를 읽지 못하면 로그인을 요청하지 않는다`() = runTest {
        preference.deviceError = IOException("disk")

        assertEquals(
            AppResult.Failure(LoginError.Data(DataError.Local.UNKNOWN)),
            repository.login(EMAIL, PASSWORD),
        )
        assertEquals(0, api.requestCount)
    }

    @Test
    fun `로그인에 실패하면 세션을 저장하지 않는다`() = runTest {
        api.onSignIn = { failure("USERS4012") }

        assertEquals(AppResult.Failure(LoginError.InvalidCredentials), repository.login(EMAIL, PASSWORD))
        assertTrue(preference.savedSessions.isEmpty())
    }

    @Test
    fun `탈퇴 유예기간 계정은 토큰만 저장하고 세션을 만들지 않는다`() = runTest {
        api.onSignIn = {
            success(LoginResponseDTO(1L, "recover", null, status = "INACTIVE", inactiveDate = "2026-01-01"))
        }

        val result = repository.login(EMAIL, PASSWORD)

        assertEquals("INACTIVE", (result as AppResult.Success).data.status)
        assertEquals(listOf("recover"), preference.updatedTokens)
        assertTrue(preference.savedSessions.isEmpty())
    }

    // ===== 가입 =====

    @Test
    fun `세션을 저장하지 못하면 이메일 가입을 실패로 알린다`() = runTest {
        preference.saveError = IOException("disk")

        assertEquals(AppResult.Failure(SignUpError.Data(DataError.Local.UNKNOWN)), signUp())
    }

    @Test
    fun `이미 쓰는 이메일과 닉네임을 나누어 알린다`() = runTest {
        api.onSignUp = { failure("USERS4092") }
        assertEquals(AppResult.Failure(SignUpError.DuplicateEmail), signUp())

        api.onSignUp = { failure("USERS4091") }
        assertEquals(AppResult.Failure(SignUpError.DuplicateNickname), signUp())
    }

    @Test
    fun `목적이나 관심사가 비어 있으면 요청하지 않고 거절된 것으로 알린다`() = runTest {
        val rejected = AppResult.Failure(SignUpError.Data(DataError.Network.REJECTED))

        assertEquals(rejected, signUp(purposes = emptyList()))
        assertEquals(rejected, signUp(interests = emptyList()))
        assertEquals(0, api.requestCount)
    }

    @Test
    fun `소셜 프로필을 완성하면 소셜 로그인 세션을 저장한다`() = runTest {
        assertEquals(AppResult.Success(Unit), completeSocialProfile())
        assertEquals(listOf(LoginType.KAKAO), preference.savedSessions)
    }

    @Test
    fun `세션을 저장하지 못하면 소셜 가입을 실패로 알린다`() = runTest {
        preference.saveError = IOException("disk")

        assertEquals(AppResult.Failure(SignUpError.Data(DataError.Local.UNKNOWN)), completeSocialProfile())
    }

    // ===== 소셜 로그인 =====

    @Test
    fun `세션을 저장하지 못하면 소셜 로그인을 실패로 알린다`() = runTest {
        preference.saveError = IOException("disk")

        assertEquals(AppResult.Failure(DataError.Local.UNKNOWN), repository.loginWithKakao("token"))
        assertEquals(AppResult.Failure(DataError.Local.UNKNOWN), repository.loginWithGoogle("token"))
    }

    private suspend fun signUp(
        purposes: List<Purpose> = listOf(Purpose.entries.first()),
        interests: List<Interest> = listOf(Interest.entries.first()),
    ) = repository.signUpWithEmail(
        nickname = "닉네임",
        email = EMAIL,
        password = PASSWORD,
        gender = Gender.entries.first(),
        jobId = 1,
        purposeList = purposes,
        interestList = interests,
        termsMap = emptyMap(),
    )

    private suspend fun completeSocialProfile() = repository.completeSocialProfile(
        socialToken = "social",
        nickName = "닉네임",
        gender = Gender.entries.first(),
        job = Job.entries.first(),
        purposes = listOf(Purpose.entries.first()),
        interests = listOf(Interest.entries.first()),
        termsMap = emptyMap(),
        loginType = LoginType.KAKAO,
    )

    /** 요청한 횟수를 세고 정한 응답을 돌려주는 [AuthApi]입니다. 기본 응답은 모두 성공입니다. */
    private class FakeAuthApi : AuthApi by unsupported() {
        var requestCount = 0
        var onSignIn: () -> BaseResponse<LoginResponseDTO> =
            { success(LoginResponseDTO(1L, "access", "refresh", status = "ACTIVE")) }
        var onSignUp: () -> BaseResponse<SignUpEmailResponseDTO> =
            { success(SignUpEmailResponseDTO(1L, 2026, TokenResponseDTO("access", "refresh"))) }

        override suspend fun signIn(body: LoginRequestDTO): BaseResponse<LoginResponseDTO> {
            requestCount++
            return onSignIn()
        }

        override suspend fun signUpWithEmail(
            signUpEmailRequestDTO: SignUpEmailRequestDTO,
        ): BaseResponse<SignUpEmailResponseDTO> {
            requestCount++
            return onSignUp()
        }

        override suspend fun completeSocialProfile(authorization: String, body: SocialProfileRequestDTO) =
            success(SocialProfileResponseDTO(1L, 2026, SocialProfileTokenResponseDTO("access", "refresh")))

        override suspend fun kakaoLogin(request: SocialLoginRequestDTO) = socialLogin()
        override suspend fun googleLogin(request: SocialLoginRequestDTO) = socialLogin()

        private fun socialLogin() = success(SocialLoginResponseDTO(1L, "access", "refresh", status = "ACTIVE"))
    }

    /** 저장한 세션을 기록하고, 읽기와 저장의 실패를 재현하는 [AuthPreference]입니다. */
    private class FakeAuthPreference : AuthPreference by unsupported() {
        /** 저장한 세션의 로그인 수단입니다. */
        val savedSessions = mutableListOf<LoginType>()
        val updatedTokens = mutableListOf<String>()
        var saveError: Exception? = null
        var deviceError: Exception? = null

        override suspend fun getDeviceId(): String = deviceError?.let { throw it } ?: "device"
        override suspend fun getDeviceType(): String = "PHONE"

        override suspend fun saveLoginSession(
            accessToken: String,
            refreshToken: String?,
            userId: Long,
            loginType: LoginType,
            joinedYear: Int?,
        ) {
            saveError?.let { throw it }
            savedSessions += loginType
        }

        override suspend fun updateAccessToken(accessToken: String, refreshToken: String?) {
            updatedTokens += accessToken
        }
    }

    private companion object {
        const val EMAIL = "user@example.com"
        const val PASSWORD = "password"

        fun <T> success(result: T) =
            BaseResponse(isSuccess = true, code = "COMMON200", message = "OK", result = result)

        /** 서버가 [code]로 요청을 거절한 실패를 던집니다. */
        fun failure(code: String): Nothing = throw HttpException(
            Response.error<Any>(400, """{"code":"$code"}""".toResponseBody())
        )
    }
}
