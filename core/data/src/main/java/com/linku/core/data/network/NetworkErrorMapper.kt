package com.linku.core.data.network

import com.linku.core.domain.result.DataError
import com.squareup.moshi.JsonClass
import com.squareup.moshi.JsonEncodingException
import com.squareup.moshi.Moshi
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

/** 서버가 요청을 받지 않았다는 코드. 앞에서 따로 분류한 코드는 제외함 */
private val rejectedCode = Regex("COMMON4\\d{2}|(AUTH|OAUTH|USERS)4\\d{3}")

private val errorCodeAdapter = Moshi.Builder().build().adapter(ErrorCodeDTO::class.java)

/**
 * 오류 본문에서 읽는 값입니다. 서버의 문구가 데이터 계층 밖으로 나가지 않도록 코드만 읽습니다.
 *
 * @property code 서버가 보낸 오류 코드. 본문에 없으면 `null`
 */
@JsonClass(generateAdapter = true)
internal data class ErrorCodeDTO(val code: String? = null)

/**
 * 요청 중에 생긴 예외를 [ApiFailure]로 바꿉니다.
 *
 * @receiver 취소를 제외한 모든 예외
 */
internal fun Throwable.toApiFailure(): ApiFailure = when (this) {
    is ServerRejectedException -> apiFailure(serverCode = code, httpStatus = null)
    is MissingResultException -> ApiFailure(DataError.Network.SERVER_ERROR)
    is HttpException -> apiFailure(serverCode = readServerCode(), httpStatus = code())
    is SocketTimeoutException -> ApiFailure(DataError.Network.TIMEOUT)
    // 깨진 JSON도 IOException이므로 네트워크 끊김보다 먼저 확인
    is JsonEncodingException -> ApiFailure(DataError.Network.UNKNOWN)
    is IOException -> ApiFailure(DataError.Network.NO_INTERNET)
    else -> ApiFailure(DataError.Network.UNKNOWN)
}

/**
 * 서버 코드와 HTTP 상태를 공통 분류로 바꿉니다. 분류표에 있는 서버 코드를 HTTP 상태보다 먼저 봅니다.
 *
 * @param serverCode 서버가 보낸 오류 코드. 없으면 `null`이나 빈 문자열
 * @param httpStatus HTTP 상태. 2xx 응답의 본문에서 실패를 알렸으면 `null`
 */
private fun apiFailure(serverCode: String?, httpStatus: Int?): ApiFailure {
    val code = serverCode?.takeIf { it.isNotBlank() }
    val reason = code?.let(::reasonOfServerCode)
        ?: reasonOfHttpStatus(httpStatus, hasServerCode = code != null)
    return ApiFailure(reason, code)
}

/** 분류표에 있는 서버 코드의 분류를 찾습니다. 표에 없으면 `null`을 반환합니다. */
private fun reasonOfServerCode(code: String): DataError.Network? = when (code) {
    "COMMON401", "AUTH4001", "AUTH4002", "AUTH4011" -> DataError.Network.UNAUTHORIZED
    "COMMON429" -> DataError.Network.TOO_MANY_REQUESTS
    "COMMON500", "OAUTH5001", "USERS5001" -> DataError.Network.SERVER_ERROR
    else -> if (rejectedCode.matches(code)) DataError.Network.REJECTED else null
}

/**
 * HTTP 상태의 분류를 찾습니다.
 *
 * @param httpStatus HTTP 상태. 알 수 없으면 `null`
 * @param hasServerCode 분류표에 없는 서버 코드가 함께 왔으면 `true`. 이때는 일시적인 실패만 상태로 나눔
 */
private fun reasonOfHttpStatus(httpStatus: Int?, hasServerCode: Boolean): DataError.Network = when {
    httpStatus == 408 -> DataError.Network.TIMEOUT
    httpStatus == 429 -> DataError.Network.TOO_MANY_REQUESTS
    httpStatus in 500..599 -> DataError.Network.SERVER_ERROR
    hasServerCode -> DataError.Network.UNKNOWN
    httpStatus == 401 -> DataError.Network.UNAUTHORIZED
    httpStatus == 400 || httpStatus == 403 || httpStatus == 404 -> DataError.Network.REJECTED
    else -> DataError.Network.UNKNOWN
}

/** 오류 본문에서 서버 코드를 읽습니다. 본문이 없거나 해석할 수 없으면 `null`을 반환합니다. */
private fun HttpException.readServerCode(): String? = try {
    response()?.errorBody()?.string()?.let(errorCodeAdapter::fromJson)?.code
} catch (_: Exception) {
    // 본문을 읽지 못해도 HTTP 상태로 분류할 수 있음
    null
}
