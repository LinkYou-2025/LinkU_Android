package com.linku.core.domain.usecase

import com.linku.core.domain.model.auth.EmailCodeError
import com.linku.core.domain.model.auth.EmailVerifyError
import com.linku.core.domain.model.auth.Gender
import com.linku.core.domain.model.auth.Interest
import com.linku.core.domain.model.auth.Job
import com.linku.core.domain.model.auth.LoginError
import com.linku.core.domain.model.auth.LoginResult
import com.linku.core.domain.model.auth.LoginType
import com.linku.core.domain.model.auth.NicknameError
import com.linku.core.domain.model.auth.PasswordResetError
import com.linku.core.domain.model.auth.Purpose
import com.linku.core.domain.model.auth.RecoverResult
import com.linku.core.domain.model.auth.SignUpEmailResult
import com.linku.core.domain.model.auth.SignUpError
import com.linku.core.domain.model.auth.TokenReissueResult
import com.linku.core.domain.model.auth.UserSession
import com.linku.core.domain.model.user.UserInfo
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.repository.AuthRepository
import com.linku.core.domain.repository.UserRepository
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.EmptyResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf

/** 저장소에 저장된 토큰 한 건을 기록하는 테스트용 값입니다. */
data class SavedTokens(
    val accessToken: String,
    val refreshToken: String?,
    val userId: Long,
    val loginType: LoginType,
)

/** 로그인 API로 전달된 요청 한 건을 기록하는 테스트용 값입니다. */
data class LoginRequest(
    val email: String,
    val password: String,
)

/** 프로필 수정 API로 전달된 요청 한 건을 기록하는 테스트용 값입니다. */
data class UpdateUserRequest(
    val nickname: String,
    val jobId: Long,
    val purposes: List<String>,
    val interests: List<String>,
)

/**
 * 호출을 기록하고 미리 정한 결과를 돌려주는 테스트용 [AuthRepository]입니다.
 *
 * @property loginResponse 이메일 로그인에 돌려줄 결과. `null`이면 호출할 때 실패함
 */
class FakeAuthRepository(
    private val loginResponse: AppResult<LoginResult, LoginError>? = null,
) : AuthRepository {
    val loginRequests = mutableListOf<LoginRequest>()

    /** `메서드명:인자` 형태로 기록한 호출 목록입니다. */
    val calls = mutableListOf<String>()

    var checkNicknameResult: EmptyResult<NicknameError> = AppResult.Success(Unit)
    var signUpResult: AppResult<SignUpEmailResult, SignUpError> =
        AppResult.Success(SignUpEmailResult(userId = 1L, createdAt = "now", accessToken = "a", refreshToken = "r"))
    var sendEmailCodeResult: EmptyResult<EmailCodeError> = AppResult.Success(Unit)
    var verifyEmailCodeResult: EmptyResult<EmailVerifyError> = AppResult.Success(Unit)
    var sendPasswordResetResult: EmptyResult<PasswordResetError> = AppResult.Success(Unit)

    /** 카카오 로그인에 돌려줄 결과입니다. `null`이면 호출할 때 실패합니다. */
    var kakaoResult: AppResult<LoginResult, DataError>? = null

    /** 구글 로그인에 돌려줄 결과입니다. `null`이면 호출할 때 실패합니다. */
    var googleResult: AppResult<LoginResult, DataError>? = null
    var completeProfileResult: EmptyResult<SignUpError> = AppResult.Success(Unit)

    override val sessionState: Flow<UserSession> = flowOf(UserSession())

    override suspend fun login(
        email: String,
        password: String,
    ): AppResult<LoginResult, LoginError> {
        loginRequests += LoginRequest(email, password)
        return loginResponse ?: unused()
    }

    override suspend fun checkNickname(nickname: String): EmptyResult<NicknameError> {
        calls += "checkNickname:$nickname"
        return checkNicknameResult
    }

    override suspend fun signUpWithEmail(
        nickname: String,
        email: String,
        password: String,
        gender: Gender,
        jobId: Int,
        purposeList: List<Purpose>,
        interestList: List<Interest>,
        termsMap: Map<String, Boolean>,
    ): AppResult<SignUpEmailResult, SignUpError> {
        calls += "signUp:$nickname,$email,$password,$gender,$jobId,${purposeList.size},${interestList.size},$termsMap"
        return signUpResult
    }

    override suspend fun sendEmailCode(email: String): EmptyResult<EmailCodeError> {
        calls += "sendEmailCode:$email"
        return sendEmailCodeResult
    }

    override suspend fun verifyEmailCode(email: String, code: String): EmptyResult<EmailVerifyError> {
        calls += "verifyEmailCode:$email,$code"
        return verifyEmailCodeResult
    }

    override suspend fun reissue(refreshToken: String): AppResult<TokenReissueResult, DataError> = unused()

    override suspend fun completeSocialProfile(
        socialToken: String,
        nickName: String,
        gender: Gender,
        job: Job,
        purposes: List<Purpose>,
        interests: List<Interest>,
        termsMap: Map<String, Boolean>,
        loginType: LoginType,
    ): EmptyResult<SignUpError> {
        calls += "completeSocialProfile:$socialToken,$nickName,$gender,$job,${purposes.size},${interests.size},$termsMap,$loginType"
        return completeProfileResult
    }

    override suspend fun loginWithKakao(token: String): AppResult<LoginResult, DataError> {
        calls += "kakao:$token"
        return kakaoResult ?: unused()
    }

    override suspend fun loginWithGoogle(token: String): AppResult<LoginResult, DataError> {
        calls += "google:$token"
        return googleResult ?: unused()
    }

    override suspend fun sendPasswordResetEmail(email: String): EmptyResult<PasswordResetError> {
        calls += "sendPasswordReset:$email"
        return sendPasswordResetResult
    }
}

/**
 * 미리 정한 결과를 돌려주는 테스트용 [UserRepository]입니다.
 *
 * @property recoverResponse 복구 API에 돌려줄 결과. `null`이면 호출할 때 실패함
 * @property onGetUserInfo 사용자 정보 조회에 돌려줄 결과를 만드는 동작. 기본값은 호출하면 실패함
 * @property onRecover 복구 API가 호출될 때 실행할 동작
 */
class FakeUserRepository(
    private val recoverResponse: AppResult<RecoverResult, DataError>? = null,
    private val onGetUserInfo: suspend (userId: Long) -> AppResult<UserInfo, DataError.Network> = { unused() },
    private val onRecover: () -> Unit = {},
) : UserRepository {
    override val cachedUserInfo = MutableStateFlow<UserInfo?>(null)
    override val nickname = MutableStateFlow<String?>(null)

    /** 사용자 정보를 조회한 횟수입니다. */
    var userInfoRequestCount = 0
    var nicknameRequestCount = 0

    var onDeleteUser: suspend (reason: String) -> EmptyResult<DataError> = { unused() }
    var onLogout: suspend () -> EmptyResult<DataError> = { unused() }
    var onUpdateUserInfo: suspend (UpdateUserRequest) -> EmptyResult<NicknameError> = { unused() }
    var onLoadSavedNickname: suspend () -> Unit = {}
    var onGetNickname: suspend () -> AppResult<String, DataError.Network> =
        { AppResult.Success(nickname.value.orEmpty()) }

    override suspend fun recoverUser(): AppResult<RecoverResult, DataError> {
        onRecover()
        return recoverResponse ?: unused()
    }

    override suspend fun deleteUser(reason: String): EmptyResult<DataError> = onDeleteUser(reason)
    override suspend fun getUserInfo(userId: Long): AppResult<UserInfo, DataError.Network> {
        userInfoRequestCount++
        return onGetUserInfo(userId)
    }

    override suspend fun updateUserInfo(
        nickname: String,
        jobId: Long,
        purposes: List<String>,
        interests: List<String>,
    ): EmptyResult<NicknameError> = onUpdateUserInfo(UpdateUserRequest(nickname, jobId, purposes, interests))

    override suspend fun logout(): EmptyResult<DataError> = onLogout()
    override suspend fun loadSavedNickname() = onLoadSavedNickname()
    override suspend fun getNickname(): AppResult<String, DataError.Network> {
        nicknameRequestCount++
        return onGetNickname()
    }

    override suspend fun updateMarketingTerms(): EmptyResult<DataError.Network> = unused()
    override suspend fun checkMarketingTermsAgreed(): AppResult<Boolean, DataError.Network> = unused()
}

/**
 * 토큰 저장과 정리를 기록하는 테스트용 [AuthPreference]입니다.
 *
 * @property deviceId 기기 ID
 * @property deviceType 기기 종류
 * @property recentLoginType 마지막 로그인 수단
 * @property onGetUserId 로그인한 사용자의 ID를 돌려주는 동작. 기본값은 호출하면 실패함
 */
class FakeAuthPreference(
    private val deviceId: String = "device",
    private val deviceType: String = "PHONE",
    private val recentLoginType: LoginType = LoginType.NONE,
    loggedIn: Flow<Boolean> = flowOf(false),
    private val onGetUserId: suspend () -> Long? = { unused() },
) : AuthPreference {
    val savedTokens = mutableListOf<SavedTokens>()
    val updatedAccessTokens = mutableListOf<Pair<String, String?>>()
    var cleared = false

    override val isLoggedIn: Flow<Boolean> = loggedIn
    override val sessionState: Flow<UserSession> = flowOf(UserSession())

    override suspend fun getDeviceId(): String = deviceId
    override suspend fun getDeviceType(): String = deviceType
    override suspend fun getLoginType(): LoginType = recentLoginType
    override suspend fun getJoinedYear(): Int? = savedJoinedYear
    override suspend fun saveLoginSession(
        accessToken: String,
        refreshToken: String?,
        userId: Long,
        loginType: LoginType,
        joinedYear: Int?,
    ) {
        savedTokens += SavedTokens(accessToken, refreshToken, userId, loginType)
        savedJoinedYear = joinedYear
    }

    var savedJoinedYear: Int? = null

    /** [saveJoinedYear]가 호출될 때마다 넘겨받은 연도를 순서대로 기록합니다. 저장 여부 검증용입니다. */
    val joinedYearSaves = mutableListOf<Int>()

    override suspend fun saveJoinedYear(joinedYear: Int) {
        savedJoinedYear = joinedYear
        joinedYearSaves += joinedYear
    }

    override suspend fun updateAccessToken(accessToken: String, refreshToken: String?) {
        updatedAccessTokens += accessToken to refreshToken
    }

    override suspend fun clear() {
        cleared = true
    }

    override suspend fun initDeviceInfo(deviceId: String, deviceType: String) = unused()
    override suspend fun getAccessToken(): String? = unused()
    override suspend fun getRefreshToken(): String? = unused()
    override suspend fun getUserId(): Long? = onGetUserId()
    override suspend fun updateLoginType(loginType: LoginType) = unused()
    override suspend fun getCachedNickname(): String? = unused()
    override suspend fun saveNickname(nickname: String) = unused()
    override suspend fun wasClipboardLinkPresented(url: String, copiedAtMillis: Long, userId: Long): Boolean = unused()
    override suspend fun savePresentedClipboardLink(url: String, copiedAtMillis: Long, userId: Long): Boolean = unused()
    override suspend fun wasLinkSavedAfterClipboardCopy(url: String, copiedAtMillis: Long, userId: Long): Boolean = unused()
    override suspend fun saveLastSavedLinkUrl(url: String, savedAtMillis: Long, userId: Long): Boolean = unused()
}

/** 이 테스트에서 사용하지 않아야 하는 호출입니다. */
fun unused(): Nothing = error("이 테스트에서 사용하지 않는 호출입니다.")
