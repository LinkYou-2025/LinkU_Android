package com.linku.core.data.api

import com.linku.core.domain.repository.FakeSessionRepository
import com.linku.core.domain.testing.unsupported
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.data.api.dto.BaseResponse
import com.linku.core.data.api.dto.auth.refreshToken.ReissueRequestDTO
import com.linku.core.data.api.dto.auth.refreshToken.RefreshTokenResponseDTO
import com.linku.core.domain.session.SessionEndReason
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import java.io.IOException
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.JsonEncodingException
import java.net.SocketTimeoutException

/**
 * [TokenAuthenticator]의 토큰 재발급 실패 분류를 검증합니다.
 *
 * 핵심 규칙: 네트워크/서버 장애는 토큰을 유지하고, 서버가 재발급을 거절했을 때만 세션을 지웁니다.
 */
class TokenAuthenticatorTest {

    private val preference = FakeAuthPreference()
    private val sessionRepository = FakeSessionRepository()

    private fun authenticatorWith(reissue: suspend () -> BaseResponse<RefreshTokenResponseDTO>) =
        TokenAuthenticator(preference, FakeAuthApi(reissue), sessionRepository)

    @Test
    fun `재발급 중 네트워크 오류가 나면 세션을 지우지 않고 null을 반환한다`() {
        val authenticator = authenticatorWith { throw IOException("offline") }

        val result = authenticator.authenticate(null, unauthorizedResponse(OLD_ACCESS))

        assertNull(result)
        assertTrue(sessionRepository.endedReasons.isEmpty())
    }

    @Test
    fun `재발급 서버가 408이면 세션을 지우지 않고 null을 반환한다`() {
        val authenticator = authenticatorWith { throw httpException(408) }

        val result = authenticator.authenticate(null, unauthorizedResponse(OLD_ACCESS))

        assertNull(result)
        assertTrue(sessionRepository.endedReasons.isEmpty())
    }

    @Test
    fun `재발급 서버가 429이면 세션을 지우지 않고 null을 반환한다`() {
        val authenticator = authenticatorWith { throw httpException(429) }

        val result = authenticator.authenticate(null, unauthorizedResponse(OLD_ACCESS))

        assertNull(result)
        assertTrue(sessionRepository.endedReasons.isEmpty())
    }

    @Test
    fun `재발급 서버가 5xx이면 세션을 지우지 않고 null을 반환한다`() {
        val authenticator = authenticatorWith { throw httpException(503) }

        val result = authenticator.authenticate(null, unauthorizedResponse(OLD_ACCESS))

        assertNull(result)
        assertTrue(sessionRepository.endedReasons.isEmpty())
    }

    @Test
    fun `재발급 서버가 4xx로 거절하면 세션을 지우고 null을 반환한다`() {
        val authenticator = authenticatorWith { throw httpException(401) }

        val result = authenticator.authenticate(null, unauthorizedResponse(OLD_ACCESS))

        assertNull(result)
        assertEquals(listOf(SessionEndReason.EXPIRED), sessionRepository.endedReasons)
    }

    @Test
    fun `재발급 응답이 isSuccess=false이면 세션을 지우고 null을 반환한다`() {
        val authenticator = authenticatorWith {
            BaseResponse(
                isSuccess = false,
                code = "AUTH4002",
                message = "만료된 토큰",
                result = RefreshTokenResponseDTO(accessToken = "", refreshToken = ""),
            )
        }

        val result = authenticator.authenticate(null, unauthorizedResponse(OLD_ACCESS))

        assertNull(result)
        assertEquals(listOf(SessionEndReason.EXPIRED), sessionRepository.endedReasons)
    }

    @Test
    fun `서버가 재발급을 거절하는 코드를 보내면 세션을 지운다`() {
        listOf("COMMON401", "COMMON404", "AUTH4001", "AUTH4011", "OAUTH4001", "USERS4041").forEach { code ->
            assertSessionEnded("2xx $code") { rejectedResponse(code) }
            assertSessionEnded("HTTP 401 $code") { throw httpException(401, code) }
        }
    }

    @Test
    fun `서버 코드가 없는 400, 401, 403, 404이면 세션을 지운다`() {
        listOf(400, 401, 403, 404).forEach { status ->
            assertSessionEnded("HTTP $status") { throw httpException(status) }
        }
    }

    @Test
    fun `서버의 일시적인 문제를 알리는 코드이면 세션을 지우지 않는다`() {
        listOf("OAUTH5001", "USERS5001", "COMMON500", "COMMON429").forEach { code ->
            assertSessionKept("2xx $code") { rejectedResponse(code) }
            assertSessionKept("HTTP 500 $code") { throw httpException(500, code) }
        }
    }

    @Test
    fun `응답을 기다리다 끝나면 세션을 지우지 않는다`() {
        assertSessionKept("시간 초과") { throw SocketTimeoutException("timeout") }
    }

    @Test
    fun `거절인지 알 수 없는 응답이면 세션을 지우지 않는다`() {
        assertSessionKept("표에 없는 코드") { rejectedResponse("NEW_CODE") }
        assertSessionKept("표에 없는 코드와 401") { throw httpException(401, "NEW_CODE") }
        assertSessionKept("깨진 JSON") { throw JsonEncodingException("malformed") }
        assertSessionKept("필드가 빠진 JSON") { throw JsonDataException("missing") }
        assertSessionKept("코드가 없는 409") { throw httpException(409) }
    }

    @Test
    fun `재발급에 성공하면 새 토큰을 저장하고 새 Bearer 헤더로 재시도한다`() {
        val authenticator = authenticatorWith {
            BaseResponse(
                isSuccess = true,
                code = "COMMON200",
                message = "OK",
                result = RefreshTokenResponseDTO(NEW_ACCESS, NEW_REFRESH),
            )
        }

        val result = authenticator.authenticate(null, unauthorizedResponse(OLD_ACCESS))

        assertNotNull(result)
        assertEquals("Bearer $NEW_ACCESS", result!!.header("Authorization"))
        assertEquals(NEW_ACCESS to NEW_REFRESH, preference.savedTokens)
        assertTrue(sessionRepository.endedReasons.isEmpty())
    }

    @Test
    fun `다른 요청이 이미 토큰을 갱신했다면 재발급 없이 저장된 토큰으로 재시도한다`() {
        var reissueCalled = false
        val authenticator = authenticatorWith {
            reissueCalled = true
            error("재발급을 호출하면 안 됨")
        }

        // 실패한 요청은 옛 토큰을 썼지만, 저장소에는 이미 다른(새) 토큰이 들어 있는 상황.
        val result = authenticator.authenticate(null, unauthorizedResponse("stale-access"))

        assertFalse(reissueCalled)
        assertEquals("Bearer $OLD_ACCESS", result!!.header("Authorization"))
        assertTrue(sessionRepository.endedReasons.isEmpty())
    }

    /** 재발급 결과가 [reissue]일 때 재시도하지 않고 세션을 만료로 끝내는지 확인합니다. */
    private fun assertSessionEnded(case: String, reissue: suspend () -> BaseResponse<RefreshTokenResponseDTO>) {
        assertEquals(case, listOf(SessionEndReason.EXPIRED), endedReasonsAfter(reissue))
    }

    /** 재발급 결과가 [reissue]일 때 재시도하지 않고 세션을 그대로 두는지 확인합니다. */
    private fun assertSessionKept(case: String, reissue: suspend () -> BaseResponse<RefreshTokenResponseDTO>) {
        assertEquals(case, emptyList<SessionEndReason>(), endedReasonsAfter(reissue))
    }

    /** 새 세션에서 재발급에 실패시키고 세션을 끝낸 이유를 모읍니다. */
    private fun endedReasonsAfter(
        reissue: suspend () -> BaseResponse<RefreshTokenResponseDTO>,
    ): List<SessionEndReason> {
        val session = FakeSessionRepository()
        val authenticator = TokenAuthenticator(preference, FakeAuthApi(reissue), session)

        assertNull(authenticator.authenticate(null, unauthorizedResponse(OLD_ACCESS)))
        return session.endedReasons
    }

    /** 2xx 응답의 본문에서 재발급 실패를 알리는 응답을 만듭니다. */
    private fun rejectedResponse(code: String) = BaseResponse(
        isSuccess = false,
        code = code,
        message = "재발급 실패",
        result = RefreshTokenResponseDTO(accessToken = "", refreshToken = ""),
    )

    /** 저장된 토큰(OLD_ACCESS)과 같은 헤더로 401을 받은 상황을 만듭니다. */
    private fun unauthorizedResponse(headerToken: String): Response {
        val request = Request.Builder()
            .url("https://example.com/test")
            .header("Authorization", "Bearer $headerToken")
            .build()
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(401)
            .message("Unauthorized")
            .build()
    }

    /** HTTP 실패를 만듭니다. [serverCode]가 `null`이면 본문이 비어 있습니다. */
    private fun httpException(code: Int, serverCode: String? = null): HttpException {
        val body = serverCode?.let { """{"isSuccess":false,"code":"$it"}""" }.orEmpty()
        return HttpException(retrofit2.Response.error<Any>(code, body.toResponseBody()))
    }

    /** reissue만 구현하고 나머지 호출은 실패시키는 가짜 [AuthApi]. */
    private class FakeAuthApi(
        private val onReissue: suspend () -> BaseResponse<RefreshTokenResponseDTO>,
    ) : AuthApi by unsupported() {
        override suspend fun reissue(body: ReissueRequestDTO) = onReissue()
    }

    /** 토큰을 들고 있고, updateAccessToken() 호출을 기록하는 가짜 [AuthPreference]. */
    private class FakeAuthPreference : AuthPreference by unsupported() {
        var savedTokens: Pair<String, String?>? = null

        override suspend fun getAccessToken(): String? = OLD_ACCESS
        override suspend fun getRefreshToken(): String? = "old-refresh"
        override suspend fun getDeviceId(): String = "device-1"

        override suspend fun updateAccessToken(accessToken: String, refreshToken: String?) {
            savedTokens = accessToken to refreshToken
        }
    }

    private companion object {
        const val OLD_ACCESS = "old-access"
        const val NEW_ACCESS = "new-access"
        const val NEW_REFRESH = "new-refresh"
    }
}
