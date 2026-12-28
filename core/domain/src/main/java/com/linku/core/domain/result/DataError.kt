package com.linku.core.domain.result

/** 여러 기능이 함께 쓰는 실패입니다. 앱이 다르게 행동하는 경우만 나눕니다. */
sealed interface DataError : AppError {

    /** 서버 요청의 실패입니다. */
    enum class Network : DataError {
        /** 네트워크에 연결할 수 없음 */
        NO_INTERNET,

        /** 제한 시간 안에 응답을 받지 못함 */
        TIMEOUT,

        /** 토큰이 만료되었거나 잘못됨 */
        UNAUTHORIZED,

        /** 짧은 시간에 요청을 너무 많이 보냄 */
        TOO_MANY_REQUESTS,

        /** 서버의 내부 오류 */
        SERVER_ERROR,

        /** 서버가 요청을 받지 않음 */
        REJECTED,

        /** 원인을 알 수 없거나 응답을 해석할 수 없음 */
        UNKNOWN,
    }

    /** 기기 저장소의 실패입니다. */
    enum class Local : DataError {
        /** 기기에 저장하거나 읽지 못함 */
        UNKNOWN,
    }
}
