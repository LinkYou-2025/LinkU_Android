package com.linku.core.domain.session

/** 로그인 세션이 끝난 이유입니다. 완료 안내와 보관한 초대의 처리 방법을 정할 때 사용합니다. */
enum class SessionEndReason {
    /** 사용자가 로그아웃함 */
    LOGOUT,

    /** 사용자가 탈퇴함 */
    WITHDRAWAL,

    /** 서버가 세션 연장을 거절함 */
    EXPIRED,
}
