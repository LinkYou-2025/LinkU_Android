package com.linku.core.data.implementation.repository

import com.linku.core.data.api.UserApi
import com.linku.core.data.api.dto.BaseResponse
import com.linku.core.data.api.dto.user.DeleteUserRequestDTO
import com.linku.core.data.api.dto.user.DeleteUserResponseDTO
import com.linku.core.data.api.dto.user.Gender
import com.linku.core.data.api.dto.user.Job
import com.linku.core.data.api.dto.user.NicknameResponseDTO
import com.linku.core.data.api.dto.user.UpdateUserProfileRequestDTO
import com.linku.core.data.api.dto.user.UserInfoResponseDTO
import com.linku.core.data.session.UserSessionCache
import com.linku.core.domain.testing.unsupported
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.repository.SessionRepository
import com.linku.core.domain.session.SessionEndReason
import java.io.IOException
import java.time.OffsetDateTime
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** [UserRepositoryImpl]의 세션 종료 요청과, 세션이 바뀐 뒤 도착한 응답의 처리를 검증합니다. */
class UserRepositoryImplTest {

    private val cache = UserSessionCache()
    private val api = FakeUserApi()
    private val preference = FakeAuthPreference()
    private val endedReasons = mutableListOf<SessionEndReason>()
    private var endSessionError: Exception? = null

    private fun TestScope.repository() = UserRepositoryImpl(
        userApi = api,
        authPreference = preference,
        sessionRepository = object : SessionRepository {
            override suspend fun endSession(reason: SessionEndReason) {
                endSessionError?.let { throw it }
                endedReasons += reason
                cache.clear()
            }

            override fun consumeEndReason(): SessionEndReason? = null
        },
        userSessionCache = cache,
        applicationScope = backgroundScope,
    )

    // ===== 이전 세션의 늦은 응답 =====

    @Test
    fun `조회하는 사이 세션이 끝나면 늦게 온 사용자 정보를 보관하지 않는다`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val started = CompletableDeferred<Unit>()
        api.onGetUserInfo = {
            started.complete(Unit)
            gate.await()
            success(userInfo("이전 사용자"))
        }
        val repository = repository()

        val request = async { repository.getUserInfo(1L) }
        started.await()
        cache.clear()
        gate.complete(Unit)
        request.await()

        assertNull(repository.cachedUserInfo.value)
        assertNull(repository.nickname.value)
    }

    @Test
    fun `조회하는 사이 세션이 끝나면 늦게 온 닉네임을 화면과 기기에 남기지 않는다`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val started = CompletableDeferred<Unit>()
        api.onCheckNickname = {
            started.complete(Unit)
            gate.await()
            success(NicknameResponseDTO("이전 사용자"))
        }
        val repository = repository()

        val request = async { repository.getNickname() }
        started.await()
        cache.clear()
        gate.complete(Unit)
        request.await()

        assertNull(repository.nickname.value)
        assertNull(preference.nickname)
    }

    @Test
    fun `프로필을 저장하는 사이 세션이 끝나면 수정한 닉네임을 반영하지 않는다`() = runTest {
        api.onUpdateUserInfo = {
            cache.clear()
            success(null)
        }
        val repository = repository()

        repository.updateUserInfo("새 닉네임", 1L, emptyList(), emptyList())

        assertNull(repository.nickname.value)
        assertNull(preference.nickname)
    }

    @Test
    fun `프로필을 저장하면 닉네임을 바로 바꾸고 사용자 정보를 다시 조회한다`() = runTest {
        api.onUpdateUserInfo = { success(null) }
        api.onGetUserInfo = { success(userInfo("새 닉네임")) }
        val repository = repository()

        repository.updateUserInfo("새 닉네임", 1L, emptyList(), emptyList())

        assertEquals("새 닉네임", repository.nickname.value)
        assertEquals("새 닉네임", preference.nickname)
        assertEquals("새 닉네임", repository.cachedUserInfo.first { it != null }?.nickname)
    }

    // ===== 로그아웃과 탈퇴 =====

    @Test
    fun `로그아웃에 성공하면 로그아웃을 이유로 세션을 끝낸다`() = runTest {
        api.onLogout = { success(null) }

        assertTrue(repository().logout().isSuccess)
        assertEquals(listOf(SessionEndReason.LOGOUT), endedReasons)
    }

    @Test
    fun `로그아웃 요청에 실패하면 세션을 유지한다`() = runTest {
        api.onLogout = { throw IOException("offline") }

        assertTrue(repository().logout().isFailure)
        assertTrue(endedReasons.isEmpty())
    }

    @Test
    fun `서버가 이미 만료된 세션이라고 하면 로그아웃한 것으로 처리한다`() = runTest {
        api.onLogout = { BaseResponse(isSuccess = false, code = "AUTH4002", message = "만료", result = null) }

        assertTrue(repository().logout().isSuccess)
        assertEquals(listOf(SessionEndReason.LOGOUT), endedReasons)
    }

    @Test
    fun `탈퇴에 성공하면 탈퇴를 이유로 세션을 끝낸다`() = runTest {
        api.onDeleteUser = { success(DELETED_USER) }

        assertTrue(repository().deleteUser("이유").isSuccess)
        assertEquals(listOf(SessionEndReason.WITHDRAWAL), endedReasons)
    }

    @Test
    fun `탈퇴 요청에 실패하면 세션을 유지한다`() = runTest {
        api.onDeleteUser = { throw IOException("offline") }

        assertTrue(repository().deleteUser("이유").isFailure)
        assertTrue(endedReasons.isEmpty())
    }

    @Test
    fun `탈퇴한 뒤 세션을 끝내지 못하면 실패로 알린다`() = runTest {
        api.onDeleteUser = { success(DELETED_USER) }
        endSessionError = IOException("disk")

        assertTrue(repository().deleteUser("이유").isFailure)
    }

    @Test
    fun `탈퇴를 기다리던 화면이 사라져도 세션을 끝까지 정리한다`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val started = CompletableDeferred<Unit>()
        api.onDeleteUser = {
            started.complete(Unit)
            gate.await()
            success(DELETED_USER)
        }
        val repository = repository()

        val screen = launch { repository.deleteUser("이유") }
        started.await()
        screen.cancelAndJoin()
        gate.complete(Unit)
        runCurrent()

        assertEquals(listOf(SessionEndReason.WITHDRAWAL), endedReasons)
    }

    private class FakeUserApi : UserApi by unsupported() {
        var onGetUserInfo: suspend () -> BaseResponse<UserInfoResponseDTO> = { error("지정되지 않은 호출") }
        var onCheckNickname: suspend () -> BaseResponse<NicknameResponseDTO> = { error("지정되지 않은 호출") }
        var onUpdateUserInfo: suspend () -> BaseResponse<Map<String, Any?>?> = { error("지정되지 않은 호출") }
        var onLogout: suspend () -> BaseResponse<Map<String, Any?>?> = { error("지정되지 않은 호출") }
        var onDeleteUser: suspend () -> BaseResponse<DeleteUserResponseDTO> = { error("지정되지 않은 호출") }

        override suspend fun getUserInfo() = onGetUserInfo()
        override suspend fun checkNickname() = onCheckNickname()
        override suspend fun updateUserInfo(body: UpdateUserProfileRequestDTO) = onUpdateUserInfo()
        override suspend fun logout(deviceId: String) = onLogout()
        override suspend fun deleteUser(body: DeleteUserRequestDTO) = onDeleteUser()
    }

    /** 닉네임만 기억하는 [AuthPreference]입니다. */
    private class FakeAuthPreference : AuthPreference by unsupported() {
        var nickname: String? = null

        override suspend fun getDeviceId(): String = "device"
        override suspend fun getCachedNickname(): String? = nickname
        override suspend fun saveNickname(nickname: String) {
            this.nickname = nickname
        }
    }

    private companion object {
        fun <T> success(result: T) =
            BaseResponse(isSuccess = true, code = "COMMON200", message = "OK", result = result)

        fun userInfo(nickname: String) = UserInfoResponseDTO(
            nickName = nickname,
            email = "user@example.com",
            gender = Gender.FEMALE,
            job = Job(id = 1L, name = "직장인"),
            myLinku = 0L,
            myFolder = 0L,
            myAiLinku = 0L,
        )

        val DELETED_USER = DeleteUserResponseDTO(
            userId = 1L,
            nickname = "닉네임",
            createdAt = OffsetDateTime.MIN,
            status = "INACTIVE",
            inactiveDate = OffsetDateTime.MIN,
        )
    }
}
