package com.linku.core.data.network

import com.linku.core.data.api.dto.BaseResponse
import com.linku.core.domain.result.AppError
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.mapError
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import timber.log.Timber

private const val TAG = "SafeCall"

/**
 * 서버를 호출하고 실패를 공통 오류로 바꿉니다.
 *
 * DTO 변환도 [block] 안에서 해야 필수 값이 빠진 응답이 실패로 바뀝니다. 기기 저장은 [safeLocalCall]로 따로
 * 감쌉니다. 여기에 넣으면 저장소의 `IOException`이 네트워크 끊김으로 분류됩니다.
 *
 * @param block 서버 호출과 DTO 변환
 * @return [block]의 값 또는 공통 오류. 취소는 실패로 바꾸지 않고 다시 던짐
 */
suspend fun <T> safeApiCall(block: suspend () -> T): AppResult<T, DataError.Network> =
    callApi(block).mapError { it.failure.reason }

/**
 * 서버를 호출하고 실패를 기능별 오류로 바꿉니다.
 *
 * @param toError 실패를 기능별 오류로 바꾸는 동작. 서버 코드는 이 안에서만 사용
 * @param block 서버 호출과 DTO 변환
 * @return [block]의 값 또는 기능별 오류. 취소는 실패로 바꾸지 않고 다시 던짐
 */
suspend fun <T, E : AppError> safeApiCall(
    toError: (ApiFailure) -> E,
    block: suspend () -> T,
): AppResult<T, E> = callApi(block).mapError { toError(it.failure) }

/**
 * 기기 저장소를 읽거나 쓰고 실패를 공통 오류로 바꿉니다.
 *
 * @param block 기기 저장소를 다루는 동작
 * @return [block]의 값 또는 [DataError.Local]. 취소는 실패로 바꾸지 않고 다시 던짐
 */
suspend fun <T> safeLocalCall(block: suspend () -> T): AppResult<T, DataError.Local> = try {
    AppResult.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Timber.tag(TAG).e(e, "기기 저장소 사용 실패")
    AppResult.Failure(DataError.Local.UNKNOWN)
}

/**
 * 성공한 응답의 값을 꺼냅니다. [safeApiCall]의 블록 안에서만 호출합니다.
 *
 * @return 응답의 `result`
 */
fun <T : Any> BaseResponse<out T?>.requireResult(): T {
    requireSuccess()
    return result ?: throw MissingResultException()
}

/** 값이 필요 없는 응답의 성공 여부만 확인합니다. [safeApiCall]의 블록 안에서만 호출합니다. */
fun BaseResponse<*>.requireSuccess() {
    if (!isSuccess) throw ServerRejectedException(code)
}

/** [ApiFailure]를 [AppResult]에 담기 위한 내부 타입입니다. */
private class CallError(val failure: ApiFailure) : AppError

/** 두 `safeApiCall`이 함께 쓰는 호출입니다. 실패의 원인은 여기에서 한 번만 기록합니다. */
private suspend fun <T> callApi(block: suspend () -> T): AppResult<T, CallError> = try {
    AppResult.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    val failure = e.toApiFailure()
    logFailure(e, failure)
    AppResult.Failure(CallError(failure))
}

/** 실패의 원인을 기록합니다. 서버의 문구는 개인 정보를 담을 수 있어 HTTP 상태와 코드만 남깁니다. */
private fun logFailure(cause: Exception, failure: ApiFailure) {
    when (cause) {
        is HttpException ->
            Timber.tag(TAG).e("서버가 요청을 거절함: HTTP %d, %s", cause.code(), failure.serverCode)

        is ServerRejectedException ->
            Timber.tag(TAG).e("서버가 요청을 거절함: HTTP 2xx, %s", failure.serverCode)

        else -> Timber.tag(TAG).e(cause, "서버 요청 실패: %s", failure.reason)
    }
}
