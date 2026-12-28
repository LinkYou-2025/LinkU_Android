package com.linku.core.data.implementation.repository

import com.linku.core.data.api.AuthApi
import com.linku.core.data.api.dto.BaseResponse
import com.linku.core.data.api.dto.auth.login.email.LoginRequestDTO
import com.linku.core.data.api.dto.auth.login.social.SocialLoginRequestDTO
import com.linku.core.data.api.dto.auth.login.social.SocialLoginResponseDTO
import com.linku.core.data.api.dto.auth.refreshToken.ReissueRequestDTO
import com.linku.core.data.api.dto.auth.signup.email.EmailCodeRequestDTO
import com.linku.core.data.api.dto.auth.signup.email.EmailVerifyRequestDTO
import com.linku.core.data.api.dto.auth.signup.email.PasswordResetRequestDTO
import com.linku.core.data.api.dto.auth.signup.email.SignUpEmailRequestDTO
import com.linku.core.data.mapper.SocialProfileMapper
import com.linku.core.data.mapper.toEmailCodeError
import com.linku.core.data.mapper.toEmailVerifyError
import com.linku.core.data.mapper.toLoginError
import com.linku.core.data.mapper.toNicknameError
import com.linku.core.data.mapper.toPasswordResetError
import com.linku.core.data.mapper.toSignUpError
import com.linku.core.data.network.requireResult
import com.linku.core.data.network.requireSuccess
import com.linku.core.data.network.safeApiCall
import com.linku.core.data.network.safeLocalCall
import com.linku.core.domain.model.auth.LoginResult
import com.linku.core.domain.model.auth.TokenReissueResult
import com.linku.core.domain.model.auth.EmailCodeError
import com.linku.core.domain.model.auth.EmailVerifyError
import com.linku.core.domain.model.auth.Gender
import com.linku.core.domain.model.auth.Interest
import com.linku.core.domain.model.auth.Job
import com.linku.core.domain.model.auth.LoginError
import com.linku.core.domain.model.auth.LoginType
import com.linku.core.domain.model.auth.NicknameError
import com.linku.core.domain.model.auth.PasswordResetError
import com.linku.core.domain.model.auth.Purpose
import com.linku.core.domain.model.auth.SignUpEmailResult
import com.linku.core.domain.model.auth.SignUpError
import com.linku.core.domain.model.auth.UserSession
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.repository.AuthRepository
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.EmptyResult
import com.linku.core.domain.result.getOrElse
import com.linku.core.domain.result.onFailure
import kotlinx.coroutines.flow.Flow
import timber.log.Timber
import javax.inject.Inject

/**
 * 서버의 인증 API로 로그인과 가입을 처리하고 세션을 기기에 저장하는 [AuthRepository] 구현입니다.
 *
 * 세션을 저장하지 못하면 로그인되지 않은 것과 같으므로 서버 요청이 성공했어도 실패로 반환합니다.
 *
 * @property authApi 로그인, 가입, 이메일 인증 API
 * @property authPreference 기기에 저장된 인증 정보와 기기 정보
 */
class AuthRepositoryImpl @Inject constructor(
    private val authApi: AuthApi,
    private val authPreference: AuthPreference
) : AuthRepository {

    override val sessionState: Flow<UserSession>
        get() = authPreference.sessionState

    /** 닉네임 중복 확인 */
    override suspend fun checkNickname(nickname: String): EmptyResult<NicknameError> =
        safeApiCall(toError = { it.toNicknameError() }) {
            authApi.checkNickname(nickname).requireSuccess()
        }

    /** 이메일 로그인 */
    override suspend fun login(
        email: String,
        password: String
    ): AppResult<LoginResult, LoginError> {
        Timber.tag(TAG).d("[로그인 시도]")

        val device = readDevice().getOrElse { return AppResult.Failure(LoginError.Data(it)) }

        val response = safeApiCall(toError = { it.toLoginError() }) {
            authApi.signIn(
                LoginRequestDTO(
                    email = email,
                    password = password,
                    deviceId = device.id,
                    deviceType = device.type
                )
            ).requireResult()
        }.getOrElse { return AppResult.Failure(it) }

        val currentStatus = response.status.ifBlank { STATUS_ACTIVE }

        // 계정 비활성화 데이터 무결성 검증 규칙 유지
        if (currentStatus == STATUS_INACTIVE && response.inactiveDate == null) {
            Timber.tag(TAG).e("INACTIVE 상태인데 inactiveDate가 없습니다.")
            return AppResult.Failure(LoginError.Inactive)
        }

        safeLocalCall {
            if (currentStatus == STATUS_INACTIVE) {
                // 탈퇴 유예기간 계정. saveLoginSession()는 LOGGED_IN=true까지 세팅해 사용자가 복구 모달에서
                // 아직 아무 선택도 하지 않았는데도 정식 로그인 상태로 취급될 수 있음. 복구 API
                // (users/recover) 호출에 필요한 임시 토큰만 저장함. (소셜 로그인과 동일한 처리)
                authPreference.updateAccessToken(
                    accessToken = response.accessToken,
                    refreshToken = response.refreshToken
                )
            } else {
                authPreference.saveLoginSession(
                    accessToken = response.accessToken,
                    refreshToken = response.refreshToken,
                    userId = response.userId,
                    loginType = LoginType.EMAIL,
                    joinedYear = response.createdAt,
                )
            }
        }.onFailure { return AppResult.Failure(LoginError.Data(it)) }
        Timber.tag(TAG).d("[로그인 성공] status=$currentStatus")

        return AppResult.Success(
            LoginResult(
                userId = response.userId,
                accessToken = response.accessToken,
                refreshToken = response.refreshToken,
                status = currentStatus,
                inactiveDate = response.inactiveDate,
            )
        )
    }

    /** 3. 이메일 회원가입 */
    override suspend fun signUpWithEmail(
        nickname: String,
        email: String,
        password: String,
        gender: Gender,
        jobId: Int,
        purposeList: List<Purpose>,
        interestList: List<Interest>,
        termsMap: Map<String, Boolean>
    ): AppResult<SignUpEmailResult, SignUpError> {
        Timber.tag(TAG).d("[회원가입 시도]")

        // 서버가 받지 않는 요청이므로 보내지 않고 거절된 것으로 처리
        if (purposeList.isEmpty() || interestList.isEmpty()) {
            return AppResult.Failure(SignUpError.Data(DataError.Network.REJECTED))
        }

        val device = readDevice().getOrElse { return AppResult.Failure(SignUpError.Data(it)) }

        val response = safeApiCall(toError = { it.toSignUpError() }) {
            authApi.signUpWithEmail(
                SignUpEmailRequestDTO(
                    nickName = nickname,
                    email = email,
                    password = password,
                    gender = gender.name,
                    jobId = jobId,
                    purposeList = purposeList.map { it.serverKey },
                    interestList = interestList.map { it.serverKey },
                    termsMap = termsMap,
                    deviceId = device.id,
                    deviceType = device.type
                )
            ).requireResult()
        }.getOrElse { return AppResult.Failure(it) }

        // 회원가입 응답에 포함된 토큰으로 곧바로 로그인 세션을 저장(자동 로그인).
        safeLocalCall {
            authPreference.saveLoginSession(
                accessToken = response.tokenResponse.accessToken,
                refreshToken = response.tokenResponse.refreshToken,
                userId = response.userId,
                loginType = LoginType.EMAIL,
                joinedYear = response.createdAt
            )
        }.onFailure { return AppResult.Failure(SignUpError.Data(it)) }
        Timber.tag(TAG).d("[회원가입 후 자동 로그인 토큰 저장 완료]")

        return AppResult.Success(
            SignUpEmailResult(
                userId = response.userId,
                createdAt = response.createdAt.toString(),
                accessToken = response.tokenResponse.accessToken,
                refreshToken = response.tokenResponse.refreshToken
            )
        )
    }

    /* 이메일 인증 코드 전송 */
    override suspend fun sendEmailCode(email: String): EmptyResult<EmailCodeError> =
        safeApiCall(toError = { it.toEmailCodeError() }) {
            authApi.sendVerificationEmail(EmailCodeRequestDTO(email = email)).requireSuccess()
        }

    /* 이메일 인증 코드 검증  */
    override suspend fun verifyEmailCode(
        email: String,
        code: String
    ): EmptyResult<EmailVerifyError> =
        safeApiCall(toError = { it.toEmailVerifyError() }) {
            authApi.checkVerificationEmail(EmailVerifyRequestDTO(email = email, code = code))
                .requireSuccess()
        }

    /* 토큰 재발급 */
    override suspend fun reissue(refreshToken: String): AppResult<TokenReissueResult, DataError> {
        Timber.tag(TAG).d("[토큰 재발급 시도]")

        val device = readDevice().getOrElse { return AppResult.Failure(it) }

        val reissued = safeApiCall {
            val response = authApi.reissue(
                ReissueRequestDTO(refreshToken = refreshToken, deviceId = device.id)
            ).requireResult()
            TokenReissueResult(
                accessToken = response.accessToken,
                refreshToken = response.refreshToken
            )
        }.getOrElse { return AppResult.Failure(it) }

        return safeLocalCall {
            authPreference.updateAccessToken(
                accessToken = reissued.accessToken,
                refreshToken = reissued.refreshToken
            )
            reissued
        }
    }

    /* 소셜 로그인 후 프로필 완성 */
    override suspend fun completeSocialProfile(
        socialToken: String,
        nickName: String,
        gender: Gender,
        job: Job,
        purposes: List<Purpose>,
        interests: List<Interest>,
        termsMap: Map<String, Boolean>,
        loginType: LoginType
    ): EmptyResult<SignUpError> {
        Timber.tag(TAG).d("[소셜 프로필 완성 시도]")

        val device = readDevice().getOrElse { return AppResult.Failure(SignUpError.Data(it)) }

        val response = safeApiCall(toError = { it.toSignUpError() }) {
            authApi.completeSocialProfile(
                authorization = "Bearer $socialToken",
                body = SocialProfileMapper.toRequest(
                    nickName = nickName,
                    gender = gender,
                    job = job,
                    purposes = purposes,
                    interests = interests,
                    termsMap = termsMap,
                    deviceId = device.id,
                    deviceType = device.type
                )
            ).requireResult()
        }.getOrElse { return AppResult.Failure(it) }

        // 완성 응답에 포함된 토큰으로 곧바로 로그인 세션을 저장(자동 로그인).
        safeLocalCall {
            authPreference.saveLoginSession(
                accessToken = response.tokenResponse.accessToken,
                refreshToken = response.tokenResponse.refreshToken,
                userId = response.userId,
                loginType = loginType,
                joinedYear = response.createdAt,
            )
        }.onFailure { return AppResult.Failure(SignUpError.Data(it)) }
        Timber.tag(TAG).d("[소셜 프로필 완성 후 자동 로그인 토큰 저장 완료]")

        return AppResult.Success(Unit)
    }

    /* 카카오 소셜 로그인 */
    override suspend fun loginWithKakao(token: String): AppResult<LoginResult, DataError> =
        loginWithSocial(token, LoginType.KAKAO, authApi::kakaoLogin)

    // 구글로 로그인 api
    override suspend fun loginWithGoogle(token: String): AppResult<LoginResult, DataError> =
        loginWithSocial(token, LoginType.GOOGLE, authApi::googleLogin)

    override suspend fun sendPasswordResetEmail(email: String): EmptyResult<PasswordResetError> =
        safeApiCall(toError = { it.toPasswordResetError() }) {
            authApi.sendPasswordResetEmail(PasswordResetRequestDTO(email = email)).requireSuccess()
        }

    /**
     * 소셜 인증 토큰으로 로그인하고, 회원 상태에 맞는 토큰을 기기에 저장합니다.
     *
     * @param token 소셜 SDK에서 받은 토큰
     * @param loginType 세션에 남길 로그인 수단
     * @param request 공급자별 로그인 API
     */
    private suspend fun loginWithSocial(
        token: String,
        loginType: LoginType,
        request: suspend (SocialLoginRequestDTO) -> BaseResponse<SocialLoginResponseDTO>
    ): AppResult<LoginResult, DataError> {
        Timber.tag(TAG).d("[$loginType 로그인 시도]")

        val device = readDevice().getOrElse { return AppResult.Failure(it) }

        val response = safeApiCall {
            request(
                SocialLoginRequestDTO(
                    token = token,
                    deviceId = device.id,
                    deviceType = device.type
                )
            ).requireResult()
        }.getOrElse { return AppResult.Failure(it) }

        val currentStatus = response.status?.uppercase() ?: STATUS_ACTIVE

        safeLocalCall {
            when (currentStatus) {
                STATUS_ACTIVE -> authPreference.saveLoginSession(
                    accessToken = response.accessToken,
                    refreshToken = response.refreshToken,
                    userId = response.userId,
                    loginType = loginType,
                    joinedYear = response.createdAt,
                )

                // 탈퇴 유예기간 계정. saveLoginSession()는 LOGGED_IN=true까지 세팅해 사용자가 복구 모달에서
                // 아직 아무 선택도 하지 않았는데도 다음 실행 시 자동 로그인이 서버 재확인 없이 홈으로
                // 보내버릴 수 있음. 복구 API(users/recover) 호출에 필요한 토큰만 임시로 저장함.
                STATUS_INACTIVE -> authPreference.updateAccessToken(
                    accessToken = response.accessToken,
                    refreshToken = response.refreshToken
                )

                // TEMP 회원은 추가 정보를 입력한 뒤 세션을 저장함
                else -> Unit
            }
        }.onFailure { return AppResult.Failure(it) }
        Timber.tag(TAG).d("[$loginType 로그인 성공] status=$currentStatus")

        return AppResult.Success(
            LoginResult(
                userId = response.userId,
                accessToken = response.accessToken,
                refreshToken = response.refreshToken,
                status = currentStatus,
                inactiveDate = response.inactiveDate,
            )
        )
    }

    /** 인증 요청에 담을 기기 정보를 읽습니다. */
    private suspend fun readDevice(): AppResult<Device, DataError.Local> = safeLocalCall {
        Device(id = authPreference.getDeviceId(), type = authPreference.getDeviceType())
    }

    /**
     * 인증 요청에 담을 기기 정보입니다.
     *
     * @property id 기기를 구분하는 ID
     * @property type 서버에서 정한 기기 종류
     */
    private class Device(val id: String, val type: String)

    companion object {
        private const val TAG = "AuthRepository"

        /** 정상 회원의 로그인 응답 상태 */
        private const val STATUS_ACTIVE = "ACTIVE"

        /** 탈퇴 유예기간 회원의 로그인 응답 상태 */
        private const val STATUS_INACTIVE = "INACTIVE"
    }
}
