package com.linku.core.domain.result

/**
 * 페이징의 `LoadResult.Error`에 [AppError]를 담는 예외입니다.
 *
 * `LoadResult.Error`가 `Throwable`만 받으므로 `PagingSource`에서만 만듭니다. 화면은 `LoadState.Error`에서
 * 안전한 캐스팅으로 꺼냅니다.
 *
 * @property error 목록을 불러오지 못한 이유
 */
class AppErrorException(val error: AppError) : Exception()
