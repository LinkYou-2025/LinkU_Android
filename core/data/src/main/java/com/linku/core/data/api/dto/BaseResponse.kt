package com.linku.core.data.api.dto


import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class BaseResponse<T>(
    val isSuccess: Boolean,
    val code: String,
    val message: String,
    // 실패한 응답은 결과가 null일 수 있음. 여기서 막으면 서버 코드를 읽기 전에 해석 오류로 끝남
    val result: T?
)
