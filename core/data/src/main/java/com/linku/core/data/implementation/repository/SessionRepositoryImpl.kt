package com.linku.core.data.implementation.repository

import com.linku.core.data.session.UserSessionCache
import com.linku.core.database.ApiCacheDao
import com.linku.core.database.CurationHistoryDao
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.repository.SessionRepository
import com.linku.core.domain.session.SessionEndReason
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject

/**
 * 메모리, Room, 인증 정보를 차례로 지워 세션을 끝내는 [SessionRepository] 구현입니다.
 *
 * @property userSessionCache 메모리에 보관한 사용자 정보와 닉네임
 * @property curationHistoryDao 기기에 저장한 큐레이션 기록
 * @property apiCacheDao 기기에 저장한 서버 응답
 * @property authPreference 토큰과 로그인 상태
 */
class SessionRepositoryImpl @Inject constructor(
    private val userSessionCache: UserSessionCache,
    private val curationHistoryDao: CurationHistoryDao,
    private val apiCacheDao: ApiCacheDao,
    private val authPreference: AuthPreference,
) : SessionRepository {

    /** 로그아웃과 만료가 겹쳐도 차례로 처리하는 잠금 */
    private val mutex = Mutex()

    /** 화면이 아직 꺼내지 않은 종료 이유 */
    private val endReason = AtomicReference<SessionEndReason?>(null)

    override suspend fun endSession(reason: SessionEndReason) = mutex.withLock {
        userSessionCache.clear()

        clearCache("큐레이션 기록") { curationHistoryDao.clearAll() }
        clearCache("서버 응답") { apiCacheDao.clearAll() }

        // 이미 끝난 세션이면 먼저 보관한 이유를 유지
        if (authPreference.isLoggedIn.first()) endReason.set(reason)

        // 로그인 상태가 바뀌면 화면이 바로 이동하고 다음 로그인이 시작될 수 있으므로 마지막에 실행
        authPreference.clear()
    }

    override fun consumeEndReason(): SessionEndReason? = endReason.getAndSet(null)

    /**
     * 기기에 저장된 데이터를 지웁니다. 실패해도 나머지를 지우고 세션을 끝낼 수 있도록 기록만 남깁니다.
     *
     * @param name 실패 로그에 남길 데이터 이름
     * @param clear 데이터를 지우는 동작
     */
    private suspend fun clearCache(name: String, clear: suspend () -> Unit) {
        try {
            clear()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.tag("SessionRepository").e(e, "%s 삭제 실패", name)
        }
    }
}
