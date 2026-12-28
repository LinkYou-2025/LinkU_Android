package com.linku.core.domain.repository

import com.linku.core.domain.session.SessionEndReason

/** 세션을 끝낸 이유를 기록하는 테스트용 [SessionRepository]입니다. */
class FakeSessionRepository : SessionRepository {
    /** [endSession]으로 전달된 이유를 순서대로 기록한 목록입니다. */
    val endedReasons = mutableListOf<SessionEndReason>()

    /** [consumeEndReason]이 한 번 돌려줄 이유입니다. */
    var pendingReason: SessionEndReason? = null

    override suspend fun endSession(reason: SessionEndReason) {
        endedReasons += reason
    }

    override fun consumeEndReason(): SessionEndReason? = pendingReason.also { pendingReason = null }
}
