package com.linku.core.domain.result

/** 앱에서 다루는 모든 실패의 공통 타입입니다. 예외가 아니며, 던지지 않고 [AppResult.Failure]에 담아 반환합니다. */
interface AppError

/**
 * 예상된 실패를 타입으로 드러내는 결과입니다.
 *
 * @param D 성공했을 때의 값
 * @param E 이 요청에서 생길 수 있는 실패의 종류
 */
sealed interface AppResult<out D, out E : AppError> {

    /**
     * 요청이 성공했습니다.
     *
     * @property data 성공한 요청의 값
     */
    data class Success<out D>(val data: D) : AppResult<D, Nothing>

    /**
     * 요청이 실패했습니다.
     *
     * @property error 실패의 종류
     */
    data class Failure<out E : AppError>(val error: E) : AppResult<Nothing, E>
}

/** 성공했을 때 돌려줄 값이 없는 결과입니다. */
typealias EmptyResult<E> = AppResult<Unit, E>

/**
 * 성공한 값을 바꿉니다. 실패는 그대로 둡니다.
 *
 * @param transform 성공한 값을 새 값으로 바꾸는 동작
 * @return 바뀐 값을 담은 결과
 */
inline fun <D, E : AppError, R> AppResult<D, E>.map(transform: (D) -> R): AppResult<R, E> =
    when (this) {
        is AppResult.Success -> AppResult.Success(transform(data))
        is AppResult.Failure -> this
    }

/**
 * 실패의 종류를 바꿉니다. 성공은 그대로 둡니다.
 *
 * @param transform 실패를 다른 종류로 바꾸는 동작
 * @return 바뀐 실패를 담은 결과
 */
inline fun <D, E : AppError, F : AppError> AppResult<D, E>.mapError(
    transform: (E) -> F,
): AppResult<D, F> = when (this) {
    is AppResult.Success -> this
    is AppResult.Failure -> AppResult.Failure(transform(error))
}

/**
 * 성공했을 때만 [action]을 실행합니다.
 *
 * @param action 성공한 값을 받는 동작
 * @return 이어서 호출할 수 있는 원래 결과
 */
inline fun <D, E : AppError> AppResult<D, E>.onSuccess(action: (D) -> Unit): AppResult<D, E> {
    if (this is AppResult.Success) action(data)
    return this
}

/**
 * 실패했을 때만 [action]을 실행합니다.
 *
 * @param action 실패의 종류를 받는 동작
 * @return 이어서 호출할 수 있는 원래 결과
 */
inline fun <D, E : AppError> AppResult<D, E>.onFailure(action: (E) -> Unit): AppResult<D, E> {
    if (this is AppResult.Failure) action(error)
    return this
}

/**
 * 성공한 값을 꺼냅니다. 이어지는 요청은 `getOrElse { return AppResult.Failure(it) }`로 씁니다.
 *
 * @param onFailure 실패했을 때 대신 쓸 값을 정하거나 호출한 함수를 끝내는 동작
 * @return 성공한 값 또는 [onFailure]가 정한 값
 */
inline fun <D, E : AppError> AppResult<D, E>.getOrElse(onFailure: (E) -> D): D = when (this) {
    is AppResult.Success -> data
    is AppResult.Failure -> onFailure(error)
}
