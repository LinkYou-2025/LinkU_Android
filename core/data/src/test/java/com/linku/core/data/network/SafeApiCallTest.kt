package com.linku.core.data.network

import com.linku.core.data.api.dto.BaseResponse
import com.linku.core.domain.result.AppError
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.JsonEncodingException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import timber.log.Timber
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/** [safeApiCall]과 [safeLocalCall]이 예외를 공통 오류로 분류하는지 검증합니다. */
class SafeApiCallTest {

    private val logs = RecordingTree()

    @Before
    fun setUp() = Timber.plant(logs)

    @After
    fun tearDown() = Timber.uproot(logs)

    // ===== 통신 실패 =====

    @Test
    fun `서버에 닿지 못하면 네트워크 끊김으로 분류한다`() = runTest {
        assertReason(DataError.Network.NO_INTERNET) { throw IOException("offline") }
        assertReason(DataError.Network.NO_INTERNET) { throw UnknownHostException("host") }
    }

    @Test
    fun `응답을 기다리다 끝나면 시간 초과로 분류한다`() = runTest {
        assertReason(DataError.Network.TIMEOUT) { throw SocketTimeoutException("timeout") }
        assertReason(DataError.Network.TIMEOUT) { throw httpException(408) }
        assertReason(DataError.Network.TIMEOUT) { throw httpException(408, code = "NEW408") }
    }

    // ===== 서버 코드 =====

    @Test
    fun `분류표에 있는 서버 코드는 HTTP 상태와 관계없이 코드로 분류한다`() = runTest {
        val expectedReasons = mapOf(
            DataError.Network.UNAUTHORIZED to listOf("COMMON401", "AUTH4001", "AUTH4002", "AUTH4011"),
            DataError.Network.TOO_MANY_REQUESTS to listOf("COMMON429"),
            DataError.Network.SERVER_ERROR to listOf("COMMON500", "OAUTH5001", "USERS5001"),
            DataError.Network.REJECTED to listOf(
                "COMMON400", "COMMON403", "COMMON404", "AUTH4003", "OAUTH4001", "USERS4041",
            ),
        )

        expectedReasons.forEach { (reason, codes) ->
            codes.forEach { code ->
                // 2xx 본문의 실패, 다른 분류의 HTTP 상태와 함께 온 실패
                assertReason(reason, code) { failureResponse(code).requireSuccess() }
                assertReason(reason, code) { throw httpException(400, code) }
                assertReason(reason, code) { throw httpException(503, code) }
            }
        }
    }

    @Test
    fun `분류표에 없는 서버 코드는 알 수 없는 오류로 분류한다`() = runTest {
        listOf("LINKU4041", "NEW_CODE", "COMMON40", "XAUTH4001", "AUTH40010").forEach { code ->
            assertReason(DataError.Network.UNKNOWN, code) { failureResponse(code).requireSuccess() }
            listOf(400, 401, 403, 404, 409).forEach { status ->
                assertReason(DataError.Network.UNKNOWN, code) { throw httpException(status, code) }
            }
        }
    }

    @Test
    fun `분류표에 없는 서버 코드도 일시적인 HTTP 상태이면 상태로 분류한다`() = runTest {
        assertReason(DataError.Network.TOO_MANY_REQUESTS) { throw httpException(429, code = "NEW429") }
        assertReason(DataError.Network.SERVER_ERROR) { throw httpException(503, code = "GEMINI5021") }
    }

    // ===== 코드가 없는 HTTP 실패 =====

    @Test
    fun `서버 코드가 없으면 HTTP 상태로 분류한다`() = runTest {
        val expectedReasons = mapOf(
            400 to DataError.Network.REJECTED,
            401 to DataError.Network.UNAUTHORIZED,
            403 to DataError.Network.REJECTED,
            404 to DataError.Network.REJECTED,
            409 to DataError.Network.UNKNOWN,
            429 to DataError.Network.TOO_MANY_REQUESTS,
            500 to DataError.Network.SERVER_ERROR,
            599 to DataError.Network.SERVER_ERROR,
        )

        expectedReasons.forEach { (status, reason) ->
            assertReason(reason) { throw httpException(status) }
            assertReason(reason) { throw HttpException(Response.error<Any>(status, "<html>".toResponseBody())) }
            assertReason(reason) { throw httpException(status, code = " ") }
        }
    }

    // ===== 해석할 수 없는 응답 =====

    @Test
    fun `깨진 JSON 응답은 네트워크 끊김이 아니라 알 수 없는 오류로 분류한다`() = runTest {
        assertReason(DataError.Network.UNKNOWN) { throw JsonEncodingException("malformed") }
        assertReason(DataError.Network.UNKNOWN) { throw JsonDataException("missing field") }
    }

    @Test
    fun `성공 응답에 결과가 없으면 서버 오류로 분류한다`() = runTest {
        assertReason(DataError.Network.SERVER_ERROR) { successResponse<String?>(null).requireResult() }
    }

    @Test
    fun `응답을 바꾸는 중에 생긴 예외도 실패로 바꾼다`() = runTest {
        assertReason(DataError.Network.UNKNOWN) {
            val id: Long? = null
            requireNotNull(successResponse("본문").requireResult().let { id })
        }
    }

    // ===== 성공과 취소 =====

    @Test
    fun `성공하면 블록의 값을 돌려준다`() = runTest {
        assertEquals(
            AppResult.Success("본문"),
            safeApiCall { successResponse("본문").requireResult() },
        )
        // 결과를 쓰지 않는 요청은 결과가 없어도 성공
        assertEquals(
            AppResult.Success(Unit),
            safeApiCall { successResponse<String?>(null).requireSuccess() },
        )
    }

    @Test
    fun `취소는 실패로 바꾸지 않고 다시 던진다`() = runTest {
        val cancellation = CancellationException("화면을 나감")

        assertSame(cancellation, thrownBy { safeApiCall { throw cancellation } })
        assertSame(cancellation, thrownBy { safeLocalCall { throw cancellation } })
        assertTrue(logs.entries.isEmpty())
    }

    // ===== 기기 저장소 =====

    @Test
    fun `기기 저장소의 IOException은 네트워크 오류로 바꾸지 않는다`() = runTest {
        assertEquals(
            AppResult.Failure(DataError.Local.UNKNOWN),
            safeLocalCall { throw IOException("disk") },
        )
        assertEquals(AppResult.Success(1), safeLocalCall { 1 })
    }

    // ===== 로그 =====

    @Test
    fun `로그에는 서버 코드만 남기고 서버의 문구를 남기지 않는다`() = runTest {
        safeApiCall { failureResponse("USERS4041").requireSuccess() }
        safeApiCall { throw httpException(400, "USERS4091") }

        assertEquals(2, logs.entries.size)
        assertTrue(logs.entries[0].contains("USERS4041"))
        assertTrue(logs.entries[1].contains("USERS4091"))
        logs.entries.forEach { assertFalse(it, it.contains(SERVER_MESSAGE)) }
    }

    /** [block]의 실패가 [reason]으로 분류되고, 기능별 오류를 만들 때 [serverCode]를 받는지 확인합니다. */
    private suspend fun assertReason(
        reason: DataError.Network,
        serverCode: String? = null,
        block: suspend () -> Unit,
    ) {
        assertEquals(AppResult.Failure(reason), safeApiCall(block))

        val result = safeApiCall(toError = ::CapturedError, block = block)
        val failure = (result as AppResult.Failure).error.failure
        assertEquals(reason, failure.reason)
        if (serverCode != null) assertEquals(serverCode, failure.serverCode)
    }

    /** [block]이 던진 예외를 돌려줍니다. 던지지 않으면 테스트가 실패합니다. */
    private suspend fun thrownBy(block: suspend () -> Unit): Throwable {
        try {
            block()
        } catch (e: Throwable) {
            return e
        }
        fail("예외를 던져야 합니다.")
        error("도달하지 않음")
    }

    private fun <T> successResponse(result: T) =
        BaseResponse(isSuccess = true, code = "COMMON200", message = "OK", result = result)

    private fun failureResponse(code: String) =
        BaseResponse(isSuccess = false, code = code, message = SERVER_MESSAGE, result = null)

    /** 서버의 오류 본문을 담은 HTTP 실패를 만듭니다. [code]가 `null`이면 본문이 비어 있습니다. */
    private fun httpException(status: Int, code: String? = null): HttpException {
        val body = code
            ?.let { """{"isSuccess":false,"code":"$it","message":"$SERVER_MESSAGE"}""" }
            .orEmpty()
        return HttpException(Response.error<Any>(status, body.toResponseBody()))
    }

    /** 기능별 오류로 바꿀 때 받은 [failure]를 그대로 담습니다. */
    private class CapturedError(val failure: ApiFailure) : AppError

    /** 남긴 로그의 문구와 예외를 모읍니다. */
    private class RecordingTree : Timber.Tree() {
        val entries = mutableListOf<String>()

        override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
            entries += "$message ${t?.stackTraceToString().orEmpty()}"
        }
    }

    private companion object {
        const val SERVER_MESSAGE = "user@example.com은 가입하지 않은 이메일입니다."
    }
}
