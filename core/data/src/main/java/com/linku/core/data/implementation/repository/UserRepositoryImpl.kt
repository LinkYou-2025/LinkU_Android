package com.linku.core.data.implementation.repository

import com.linku.core.data.mapper.toNicknameError
import com.linku.core.data.network.requireResult
import com.linku.core.data.network.requireSuccess
import com.linku.core.data.network.safeApiCall
import com.linku.core.data.network.safeLocalCall
import com.linku.core.domain.model.user.UserInfo
import com.linku.core.domain.model.auth.Interest
import com.linku.core.domain.model.auth.NicknameError
import com.linku.core.domain.model.auth.Purpose
import com.linku.core.domain.model.auth.RecoverResult
import com.linku.core.domain.repository.UserRepository
import com.linku.core.data.api.UserApi
import com.linku.core.data.api.dto.auth.login.RecoverUserRequestDTO
import com.linku.core.data.api.dto.user.DeleteUserRequestDTO
import com.linku.core.data.api.dto.user.UpdateUserProfileRequestDTO
import com.linku.core.data.util.SingleFlight
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.data.session.UserSessionCache
import com.linku.core.domain.coroutine.ApplicationScope
import com.linku.core.domain.repository.SessionRepository
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.EmptyResult
import com.linku.core.domain.result.getOrElse
import com.linku.core.domain.result.onFailure
import com.linku.core.domain.result.onSuccess
import com.linku.core.domain.session.SessionEndReason
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import timber.log.Timber

/**
 * 서버의 회원 API로 사용자 정보를 조회하고 수정하는 [UserRepository] 구현입니다.
 *
 * @property userApi 회원 정보 API
 * @property authPreference 기기에 저장된 인증 정보와 닉네임
 * @property sessionRepository 로그아웃과 탈퇴 뒤 세션을 끝내는 저장소
 * @property userSessionCache 조회한 사용자 정보와 닉네임을 메모리에 보관하는 곳
 * @property applicationScope 화면이 사라져도 끝까지 실행해야 하는 요청의 스코프
 */
class UserRepositoryImpl @Inject constructor(
    private val userApi: UserApi,
    private val authPreference: AuthPreference,
    private val sessionRepository: SessionRepository,
    private val userSessionCache: UserSessionCache,
    @param:ApplicationScope private val applicationScope: CoroutineScope,
) : UserRepository {

    override val cachedUserInfo: StateFlow<UserInfo?> = userSessionCache.userInfo

    override val nickname: StateFlow<String?> = userSessionCache.nickname

    /**
     * 로그인 직후처럼 같은 순간에 여러 곳에서 부르는 `GET /users/me`를 한 번의 요청으로 합칩니다.
     * 이미 진행 중인 요청이 있을 때만 결과를 공유하고, 끝난 뒤의 호출은 항상 새로 조회합니다.
     * (다른 기기에서 바꾼 정보를 화면 진입마다 반영해야 하므로 결과를 시간으로 캐시하지 않습니다.)
     * 세션이 끝나거나 프로필을 수정하면 세션 번호가 바뀌어, 그 전에 출발한 요청과 합쳐지지 않습니다.
     */
    private val userInfoFlight = SingleFlight<AppResult<UserInfo, DataError.Network>>()

    /** `GET /auth/nickname`의 동시 중복 호출을 합칩니다. 동작 원칙은 [userInfoFlight]와 같습니다. */
    private val nicknameFlight = SingleFlight<AppResult<String, DataError.Network>>()

    override suspend fun getUserInfo(userId: Long): AppResult<UserInfo, DataError.Network> {
        Timber.tag(TAG).d("[유저 정보 가져오기 시도] userId=$userId")
        return fetchUserInfo()
    }

    /** 사용자 정보를 조회해 보관합니다. 조회하는 동안 세션이 끝났거나 프로필이 바뀌었으면 보관하지 않습니다. */
    private suspend fun fetchUserInfo(): AppResult<UserInfo, DataError.Network> {
        val sessionNumber = userSessionCache.sessionNumber
        return userInfoFlight.run(key = sessionNumber) { requestUserInfo(sessionNumber) }
    }

    /**
     * 사용자 정보를 서버에서 조회합니다.
     *
     * @param sessionNumber 조회를 시작할 때의 세션 번호
     */
    private suspend fun requestUserInfo(
        sessionNumber: Int,
    ): AppResult<UserInfo, DataError.Network> =
        safeApiCall {
            val dto = userApi.getUserInfo().requireResult()
            UserInfo(
                nickname = dto.nickName.orEmpty(),
                email = dto.email,
                gender = dto.gender.value,
                jobId = dto.job.id,
                jobName = dto.job.name,
                myLinku = dto.myLinku,
                myFolder = dto.myFolder,
                myAiLinku = dto.myAiLinku,
                purposes = dto.purposes.mapNotNull { Purpose.fromServerKey(it)?.displayName ?: it },
                interests = dto.interests.mapNotNull {
                    Interest.fromServerKey(it)?.displayName ?: it
                }
            )
        }.onSuccess { info ->
            userSessionCache.saveUserInfo(info, requestedAt = sessionNumber)
        }

    override suspend fun updateUserInfo(
        nickname: String,
        jobId: Long,
        purposes: List<String>,
        interests: List<String>
    ): EmptyResult<NicknameError> {

        val dto = UpdateUserProfileRequestDTO(
            nickname = nickname,
            jobId = jobId,
            purposes = purposes.mapNotNull { Purpose.fromDisplayName(it)?.serverKey },
            interests = interests.mapNotNull { Interest.fromDisplayName(it)?.serverKey }
        )

        val sessionNumber = userSessionCache.sessionNumber

        return safeApiCall(toError = { it.toNicknameError() }) {
            userApi.updateUserInfo(dto).requireSuccess()
        }.onSuccess {
            // 수정하는 사이 세션이 끝났으면 다음 사용자에게 반영하지 않음
            if (userSessionCache.applyEditedNickname(nickname, requestedAt = sessionNumber)) {
                saveNicknameToDevice(nickname)
                // 수정한 화면이 닫혀도 직업과 관심사까지 최신 값이 되도록 앱 전역 스코프에서 다시 조회
                applicationScope.launch { fetchUserInfo() }
            }
        }
    }

    /**
     * 회원 탈퇴를 요청합니다.
     *
     * 요청한 화면이 사라져도 서버와 기기의 상태가 어긋나지 않도록 앱 전역 스코프에서 끝까지 처리하고,
     * 호출한 쪽은 결과만 기다립니다.
     */
    override suspend fun deleteUser(reason: String): EmptyResult<DataError> =
        applicationScope.async { requestDeleteUser(reason) }.await()

    private suspend fun requestDeleteUser(reason: String): EmptyResult<DataError> {
        safeApiCall { userApi.deleteUser(DeleteUserRequestDTO(reason)).requireSuccess() }
            .onFailure { return AppResult.Failure(it) }

        // 탈퇴 성공 시에만 로컬 세션 제거. 실패하면 계정은 그대로라 로그인 상태를 유지해야 함.
        return safeLocalCall { sessionRepository.endSession(SessionEndReason.WITHDRAWAL) }
    }

    override suspend fun recoverUser(): AppResult<RecoverResult, DataError> {
        Timber.tag(TAG).d("[계정 복구 시도]")

        val request = safeLocalCall {
            RecoverUserRequestDTO(
                deviceId = authPreference.getDeviceId(),
                deviceType = authPreference.getDeviceType()
            )
        }.getOrElse { return AppResult.Failure(it) }

        val recovered = safeApiCall {
            val dto = userApi.recoverUser(request).requireResult()
            RecoverResult(
                accessToken = dto.accessToken,
                refreshToken = dto.refreshToken
            )
        }.getOrElse { return AppResult.Failure(it) }

        // 정식 토큰을 저장하지 못하면 이어지는 요청이 복구 전용 토큰으로 나가므로 실패로 처리
        return safeLocalCall {
            authPreference.updateAccessToken(
                accessToken = recovered.accessToken,
                refreshToken = recovered.refreshToken
            )
            recovered
        }
    }

    override suspend fun loadSavedNickname() {
        val sessionNumber = userSessionCache.sessionNumber
        val savedNickname = readSavedNickname() ?: return
        userSessionCache.saveFallbackNickname(savedNickname, requestedAt = sessionNumber)
    }

    // 닉네임 조회
    override suspend fun getNickname(): AppResult<String, DataError.Network> {
        val sessionNumber = userSessionCache.sessionNumber
        return nicknameFlight.run(key = sessionNumber) { requestNickname(sessionNumber) }
    }

    /**
     * 닉네임을 서버에서 조회합니다. 실패하면 기기에 저장된 닉네임을 대신 사용합니다.
     *
     * @param sessionNumber 조회를 시작할 때의 세션 번호
     */
    private suspend fun requestNickname(sessionNumber: Int): AppResult<String, DataError.Network> {
        Timber.tag(TAG).d("닉네임 api 호출 시도중")
        val nickname = safeApiCall { userApi.checkNickname().requireResult().nickname }
            .getOrElse { error ->
                // 서버 조회에 실패하면 마지막으로 받은 닉네임을 대신 사용
                readSavedNickname() ?: run {
                    // 화면이 계속 로딩으로 보이지 않도록 알 수 없다는 뜻의 빈 값으로 표시
                    userSessionCache.saveFallbackNickname("", requestedAt = sessionNumber)
                    return AppResult.Failure(error)
                }
            }

        if (nickname.isBlank()) {
            // 서버가 빈 닉네임을 보낸 경우도 알 수 없는 것으로 표시
            userSessionCache.saveFallbackNickname("", requestedAt = sessionNumber)
        } else if (userSessionCache.saveNickname(nickname, requestedAt = sessionNumber)) {
            // 오프라인 대비. 온라인에서 받을 때마다 갱신되므로 닉네임 변경도 반영됨
            saveNicknameToDevice(nickname)
        }
        return AppResult.Success(nickname)
    }

    /** 기기에 저장된 닉네임을 읽습니다. 없거나 읽지 못하면 `null`을 반환합니다. */
    private suspend fun readSavedNickname(): String? =
        safeLocalCall { authPreference.getCachedNickname() }
            .getOrElse { null }
            ?.takeIf { it.isNotBlank() }

    /** 닉네임을 기기에 저장합니다. 화면에는 이미 반영되어 있으므로 저장하지 못해도 결과를 버립니다. */
    private suspend fun saveNicknameToDevice(nickname: String) {
        safeLocalCall { authPreference.saveNickname(nickname) }
    }

    // logout. deleteUser()와 동일하게 서버 호출이 성공했을 때만 로컬 세션을 지움.
    // 단, 서버가 이미 세션을 무효로 보는 인증 에러(만료된/무효한 토큰)는 "이미 로그아웃된 상태"와
    // 동치이므로 예외적으로 로컬 세션을 지운다 - 그렇지 않으면 만료된 세션에서는 로그아웃 버튼이
    // 영원히 동작하지 않게 된다(서버 호출이 항상 인증 에러로 실패하므로).
    override suspend fun logout(): EmptyResult<DataError> {
        val deviceId = safeLocalCall { authPreference.getDeviceId() }
            .getOrElse { return AppResult.Failure(it) }
        Timber.tag(TAG).d("[로그아웃 시도]")

        safeApiCall { userApi.logout(deviceId).requireSuccess() }.onFailure { error ->
            if (error != DataError.Network.UNAUTHORIZED) return AppResult.Failure(error)
        }

        return safeLocalCall { sessionRepository.endSession(SessionEndReason.LOGOUT) }
    }

    override suspend fun updateMarketingTerms(): EmptyResult<DataError.Network> =
        safeApiCall { userApi.updateMarketingTerms().requireSuccess() }

    override suspend fun checkMarketingTermsAgreed(): AppResult<Boolean, DataError.Network> =
        safeApiCall { userApi.checkTermsStatus().requireResult().termsStatus.marketing }

    companion object {
        private const val TAG = "UserRepository"
    }
}
