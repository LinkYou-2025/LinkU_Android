package com.linku.mypage.presentation

import com.linku.core.domain.model.auth.UserSession
import com.linku.core.domain.model.user.UserInfo
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.testing.unsupported
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** 테스트에서 바꿔 볼 항목만 받아 사용자 정보를 만듭니다. */
internal fun userInfo(
    nickname: String = "링큐",
    jobId: Long = 1L,
    purposes: List<String> = emptyList(),
    interests: List<String> = emptyList(),
) = UserInfo(
    nickname = nickname,
    email = "user@example.com",
    gender = "FEMALE",
    jobId = jobId,
    jobName = "직업",
    myLinku = 0L,
    myFolder = 0L,
    myAiLinku = 0L,
    purposes = purposes,
    interests = interests,
)

/**
 * 마이페이지가 읽는 로그인 정보만 돌려주는 [AuthPreference]입니다.
 *
 * @property userId 로그인한 사용자의 ID. 로그인하지 않았으면 `null`
 * @property cachedNickname 기기에 저장된 닉네임
 * @param session 로그인 방식 등 기기에 저장된 로그인 정보
 */
internal class MyPageAuthPreference(
    private val userId: Long? = 1L,
    private val cachedNickname: String? = null,
    session: UserSession = UserSession(),
) : AuthPreference by unsupported() {
    override val sessionState: Flow<UserSession> = flowOf(session)
    override suspend fun getUserId(): Long? = userId
    override suspend fun getCachedNickname(): String? = cachedNickname
}

/** 네트워크에 연결하지 못한 실패 */
internal val offline = AppResult.Failure(DataError.Network.NO_INTERNET)
