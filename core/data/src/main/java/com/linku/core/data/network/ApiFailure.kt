package com.linku.core.data.network

import com.linku.core.domain.result.DataError

/**
 * 서버 요청이 실패한 이유입니다. 기능별 오류로 바꾸는 데만 쓰고 저장소 밖으로 내보내지 않습니다.
 *
 * @property reason 공통 분류로 바꾼 실패
 * @property serverCode 서버가 보낸 오류 코드. 응답을 받지 못했거나 코드가 없으면 `null`
 */
data class ApiFailure(
    val reason: DataError.Network,
    val serverCode: String? = null,
)

/**
 * 서버가 2xx 응답의 본문에서 실패를 알렸다는 예외입니다. `safeApiCall` 안에서만 다룹니다.
 *
 * @property code 서버가 보낸 오류 코드
 */
internal class ServerRejectedException(val code: String) : Exception()

/** 성공한 응답에 필요한 값이 없다는 예외입니다. `safeApiCall` 안에서만 다룹니다. */
internal class MissingResultException : Exception("성공 응답에 result가 없습니다.")
