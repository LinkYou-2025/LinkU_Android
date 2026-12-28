package com.linku.core.data.implementation.repository

import com.linku.core.data.session.UserSessionCache
import com.linku.core.domain.testing.unsupported
import com.linku.core.database.ApiCacheDao
import com.linku.core.database.CurationHistoryDao
import com.linku.core.domain.model.user.UserInfo
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.session.SessionEndReason
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/** [SessionRepositoryImpl]이 세션을 끝낼 때 지우는 범위와 순서, 보관하는 이유를 검증합니다. */
class SessionRepositoryImplTest {

    /** 정리한 항목을 실행한 순서대로 기록합니다. */
    private val cleared = mutableListOf<String>()

    private val isLoggedIn = MutableStateFlow(true)
    private val cache = UserSessionCache()
    private var historyError: Exception? = null
    private var apiCacheError: Exception? = null

    private val repository = SessionRepositoryImpl(
        userSessionCache = cache,
        curationHistoryDao = object : CurationHistoryDao by unsupported() {
            override suspend fun clearAll() {
                cleared += "history"
                historyError?.let { throw it }
            }
        },
        apiCacheDao = object : ApiCacheDao by unsupported() {
            override suspend fun clearAll() {
                cleared += "apiCache"
                apiCacheError?.let { throw it }
            }
        },
        authPreference = object : AuthPreference by unsupported() {
            override val isLoggedIn = this@SessionRepositoryImplTest.isLoggedIn
            override suspend fun clear() {
                // 로그인 상태가 바뀌는 순간에는 이전 사용자의 정보가 남아 있지 않아야 함
                assertNull(cache.userInfo.value)
                assertNull(cache.nickname.value)
                cleared += "auth"
                this@SessionRepositoryImplTest.isLoggedIn.value = false
            }
        },
    )

    @Test
    fun `세 이유 모두 같은 범위를 지우고 로그인 상태를 마지막에 바꾼다`() = runTest {
        SessionEndReason.entries.forEach { reason ->
            cleared.clear()
            isLoggedIn.value = true
            cache.saveUserInfo(USER, requestedAt = cache.sessionNumber)

            repository.endSession(reason)

            assertEquals(listOf("history", "apiCache", "auth"), cleared)
            assertFalse(isLoggedIn.value)
            assertEquals(reason, repository.consumeEndReason())
        }
    }

    @Test
    fun `기기 캐시를 지우지 못해도 나머지를 지우고 세션을 끝낸다`() = runTest {
        historyError = IllegalStateException("disk")
        apiCacheError = IllegalStateException("disk")

        repository.endSession(SessionEndReason.LOGOUT)

        assertEquals(listOf("history", "apiCache", "auth"), cleared)
        assertEquals(SessionEndReason.LOGOUT, repository.consumeEndReason())
    }

    @Test
    fun `이미 끝난 세션을 다시 끝내도 먼저 보관한 이유를 바꾸지 않는다`() = runTest {
        repository.endSession(SessionEndReason.LOGOUT)
        repository.endSession(SessionEndReason.EXPIRED)

        assertEquals(SessionEndReason.LOGOUT, repository.consumeEndReason())
    }

    @Test
    fun `로그인하지 않은 상태에서 끝내면 이유를 남기지 않는다`() = runTest {
        isLoggedIn.value = false

        repository.endSession(SessionEndReason.EXPIRED)

        assertNull(repository.consumeEndReason())
    }

    @Test
    fun `이유는 한 번만 꺼낼 수 있다`() = runTest {
        repository.endSession(SessionEndReason.WITHDRAWAL)

        assertEquals(SessionEndReason.WITHDRAWAL, repository.consumeEndReason())
        assertNull(repository.consumeEndReason())
    }

    private companion object {
        val USER = UserInfo(
            nickname = "닉네임",
            email = "user@example.com",
            gender = "FEMALE",
            jobId = 1L,
            jobName = "직장인",
            myLinku = 0L,
            myFolder = 0L,
            myAiLinku = 0L,
            purposes = emptyList(),
            interests = emptyList(),
        )
    }
}
