package com.linku.core.domain.repository

import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.session.SessionEndReason

/**
 * 로그인 세션을 끝내고 이전 사용자의 정보를 지웁니다.
 *
 * 세션이 끝났다는 신호는 [AuthPreference.isLoggedIn]이 `false`로 바뀌는 것 하나입니다. 화면은 이 값을
 * 보고 로그인 화면으로 이동합니다.
 */
interface SessionRepository {

    /**
     * 기기에 남은 사용자 정보를 모두 지우고 세션을 끝냅니다. 지우는 범위는 이유와 관계없이 같습니다.
     *
     * 이미 끝난 세션에서 다시 호출해도 안전하며, 이때 먼저 보관한 이유는 바뀌지 않습니다.
     *
     * @param reason 세션이 끝난 이유
     */
    suspend fun endSession(reason: SessionEndReason)

    /**
     * 마지막으로 끝난 세션의 이유를 꺼냅니다. 한 번 꺼내면 비워집니다.
     *
     * @return 보관한 이유. 이미 꺼냈거나 앱이 다시 시작되어 남아 있지 않으면 `null`
     */
    fun consumeEndReason(): SessionEndReason?
}
