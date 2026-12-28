package com.linku.core.data.implementation.repository

import com.linku.core.domain.error.ApiError
import com.linku.core.domain.model.UserInfo
import com.linku.core.domain.model.auth.Interest
import com.linku.core.domain.model.auth.Purpose
import com.linku.core.domain.model.auth.RecoverResult
import com.linku.core.domain.repository.UserRepository
import com.linku.core.data.api.UserApi
import com.linku.core.data.api.dto.auth.login.RecoverUserRequestDTO
import com.linku.core.data.api.dto.user.DeleteUserRequestDTO
import com.linku.core.data.api.dto.user.UpdateUserProfileRequestDTO
import com.linku.core.data.api.safeApiCall
import com.linku.core.data.api.safeApiCallUnit
import com.linku.core.data.util.SingleFlight
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.data.session.UserSessionCache
import com.linku.core.domain.coroutine.ApplicationScope
import com.linku.core.domain.repository.SessionRepository
import com.linku.core.domain.session.SessionEndReason
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.onSuccess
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
    private val userInfoFlight = SingleFlight<Result<UserInfo>>()

    /** `GET /auth/nickname`의 동시 중복 호출을 합칩니다. 동작 원칙은 [userInfoFlight]와 같습니다. */
    private val nicknameFlight = SingleFlight<Result<String>>()

    override suspend fun getUserInfo(userId: Long): Result<UserInfo> {
        Timber.tag(TAG).d("[유저 정보 가져오기 시도] userId=$userId")
        return fetchUserInfo()
    }

    /** 사용자 정보를 조회해 보관합니다. 조회하는 동안 세션이 끝났거나 프로필이 바뀌었으면 보관하지 않습니다. */
    private suspend fun fetchUserInfo(): Result<UserInfo> {
        val sessionNumber = userSessionCache.sessionNumber
        return userInfoFlight.run(key = sessionNumber) { requestUserInfo(sessionNumber) }
    }

    /**
     * 사용자 정보를 서버에서 조회합니다.
     *
     * @param sessionNumber 조회를 시작할 때의 세션 번호
     */
    private suspend fun requestUserInfo(sessionNumber: Int): Result<UserInfo> =
        safeApiCall(
            apiCall = { userApi.getUserInfo() }
        ).map { dto ->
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
    ): Result<Unit> {

        val dto = UpdateUserProfileRequestDTO(
            nickname = nickname,
            jobId = jobId,
            purposes = purposes.mapNotNull { Purpose.fromDisplayName(it)?.serverKey },
            interests = interests.mapNotNull { Interest.fromDisplayName(it)?.serverKey }
        )

        val sessionNumber = userSessionCache.sessionNumber

        return safeApiCallUnit {
            userApi.updateUserInfo(dto)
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
    override suspend fun deleteUser(reason: String): Result<Unit> =
        applicationScope.async { requestDeleteUser(reason) }.await()

    private suspend fun requestDeleteUser(reason: String): Result<Unit> {
        val result = safeApiCallUnit { userApi.deleteUser(DeleteUserRequestDTO(reason)) }
        if (result.isFailure) {
            Timber.tag(TAG).e(result.exceptionOrNull(), "[회원 탈퇴 실패]")
            return result
        }

        // 탈퇴 성공 시에만 로컬 세션 제거. 실패하면 계정은 그대로라 로그인 상태를 유지해야 함.
        // DataStore I/O 예외가 여기서 나면 Result 계약 밖으로 새지 않도록 잡아서 failure로 변환함.
        return try {
            sessionRepository.endSession(SessionEndReason.WITHDRAWAL)
            result
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "[회원 탈퇴 세션 정리 실패]")
            Result.failure(e)
        }
    }

    override suspend fun recoverUser(): Result<RecoverResult> {
        Timber.tag(TAG).d("[계정 복구 시도]")

        val savedDeviceId = authPreference.getDeviceId()
        val savedDeviceType = authPreference.getDeviceType()

        return safeApiCall {
            userApi.recoverUser(
                RecoverUserRequestDTO(
                    deviceId = savedDeviceId,
                    deviceType = savedDeviceType
                )
            )

        }.map { dto ->
            RecoverResult(
                accessToken = dto.accessToken,
                refreshToken = dto.refreshToken
            )
        }.onSuccess { result ->
            Timber.tag(TAG).d("[계정 복구 성공] 정식 토큰 저장")
            authPreference.updateAccessToken(
                accessToken = result.accessToken,
                refreshToken = result.refreshToken
            )
        }
    }

    override suspend fun loadSavedNickname() {
        val sessionNumber = userSessionCache.sessionNumber
        val savedNickname = readSavedNickname() ?: return
        userSessionCache.saveFallbackNickname(savedNickname, requestedAt = sessionNumber)
    }

    // 닉네임 조회
    override suspend fun getNickname(): Result<String> {
        val sessionNumber = userSessionCache.sessionNumber
        return nicknameFlight.run(key = sessionNumber) { requestNickname(sessionNumber) }
    }

    /**
     * 닉네임을 서버에서 조회합니다. 실패하면 기기에 저장된 닉네임을 대신 사용합니다.
     *
     * @param sessionNumber 조회를 시작할 때의 세션 번호
     */
    private suspend fun requestNickname(sessionNumber: Int): Result<String> {
        Timber.tag(TAG).d("닉네임 api 호출 시도중")
        val result = safeApiCall {
            userApi.checkNickname()
        }.map { dto ->
            dto.nickname
        }.onFailure {
            Timber.tag(TAG).e(it, "[닉네임 조회 실패]")
        }.recoverCatching { error ->
            // 서버 조회에 실패하면 마지막으로 받은 닉네임을 대신 사용
            readSavedNickname() ?: throw error
        }

        val nickname = result.getOrNull().orEmpty()
        if (nickname.isBlank()) {
            // 화면이 계속 로딩으로 보이지 않도록 알 수 없다는 뜻의 빈 값으로 표시
            userSessionCache.saveFallbackNickname("", requestedAt = sessionNumber)
        } else if (userSessionCache.saveNickname(nickname, requestedAt = sessionNumber)) {
            // 오프라인 대비. 온라인에서 받을 때마다 갱신되므로 닉네임 변경도 반영됨
            saveNicknameToDevice(nickname)
        }
        return result
    }

    /** 기기에 저장된 닉네임을 읽습니다. 없거나 읽지 못하면 `null`을 반환합니다. */
    private suspend fun readSavedNickname(): String? = try {
        authPreference.getCachedNickname()?.takeIf { it.isNotBlank() }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Timber.tag(TAG).e(e, "[저장된 닉네임 읽기 실패]")
        null
    }

    /** 닉네임을 기기에 저장합니다. 실패해도 화면에는 이미 반영되어 있으므로 기록만 남깁니다. */
    private suspend fun saveNicknameToDevice(nickname: String) {
        try {
            authPreference.saveNickname(nickname)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "[닉네임 저장 실패]")
        }
    }

    // logout. deleteUser()와 동일하게 서버 호출이 성공했을 때만 로컬 세션을 지움.
    // 단, 서버가 이미 세션을 무효로 보는 인증 에러(만료된/무효한 토큰)는 "이미 로그아웃된 상태"와
    // 동치이므로 예외적으로 로컬 세션을 지운다 - 그렇지 않으면 만료된 세션에서는 로그아웃 버튼이
    // 영원히 동작하지 않게 된다(서버 호출이 항상 인증 에러로 실패하므로).
    override suspend fun logout(): Result<Unit> {
        return try {
            val deviceId = authPreference.getDeviceId()
            Timber.tag(TAG).d("[로그아웃 시도] deviceId=$deviceId")

            val result = safeApiCallUnit { userApi.logout(deviceId) }
            val error = result.exceptionOrNull()
            if (result.isFailure && !isSessionAlreadyInvalid(error)) {
                throw error ?: IllegalStateException("로그아웃 실패")
            }

            sessionRepository.endSession(SessionEndReason.LOGOUT)
            Timber.tag(TAG).d("로그아웃 완료")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "[로그아웃 실패]")
            Result.failure(e)
        }
    }

    private fun isSessionAlreadyInvalid(error: Throwable?): Boolean {
        return error is ApiError.Common.Unauthorized ||
            error is ApiError.Auth.Unauthorized ||
            error is ApiError.Auth.TokenExpired ||
            error is ApiError.Auth.InvalidToken
    }

    override suspend fun updateMarketingTerms(): Result<Unit> {
        return safeApiCallUnit { userApi.updateMarketingTerms() }
            .onSuccess {
                Timber.tag(TAG).d("[마케팅 업데이트 성공]")
            }.onFailure {
                Timber.tag(TAG).d("[마케팅 업데이트 실패]")
            }
    }

    override suspend fun checkMarketingTermsAgreed(): Result<Boolean> {
        return safeApiCall { userApi.checkTermsStatus() }
            .map { dto ->
                dto.termsStatus.marketing
            }
            .onSuccess {
                Timber.tag(TAG).d("약관 상태 조회 성공")
            }.onFailure {
                Timber.tag(TAG).d("약관 상태 조회 실패")
            }
    }

    companion object {
        private const val TAG = "UserRepository"
    }
}
