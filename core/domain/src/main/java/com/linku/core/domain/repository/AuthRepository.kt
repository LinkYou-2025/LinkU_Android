package com.linku.core.domain.repository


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
import com.linku.core.domain.model.auth.SignUpEmailResult
import com.linku.core.domain.model.auth.SignUpError
import com.linku.core.domain.model.auth.TokenReissueResult
import com.linku.core.domain.model.auth.UserSession
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.EmptyResult
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val sessionState: Flow<UserSession>
    //레포지토리가 세션 상태 플로우 제공하도록 수정함.

    // 닉네임 중복 확인. 쓸 수 있으면 성공
    suspend fun checkNickname(nickname: String): EmptyResult<NicknameError>

    // 이메일 로그인. 세션이나 복구용 토큰을 기기에 저장했을 때만 성공
    suspend fun login(
        email: String,
        password: String,
    ): AppResult<LoginResult, LoginError>

    // 이메일 회원가입. 응답 토큰으로 로그인 세션을 저장(자동 로그인)했을 때만 성공
    suspend fun signUpWithEmail(
        nickname: String,
        email: String,
        password: String,
        gender: Gender,
        jobId: Int,
        purposeList: List<Purpose>,
        interestList: List<Interest>,
        termsMap: Map<String, Boolean>
    ): AppResult<SignUpEmailResult, SignUpError>

    suspend fun sendEmailCode(email: String): EmptyResult<EmailCodeError>
    suspend fun verifyEmailCode(email: String, code: String): EmptyResult<EmailVerifyError>

    suspend fun reissue(refreshToken: String): AppResult<TokenReissueResult, DataError>

    //소셜 로그인 이후 사용자 정보 받음. 응답 토큰으로 곧바로 로그인 세션을 저장(자동 로그인)하기 위해 loginType이 필요함.
    suspend fun completeSocialProfile(
        socialToken: String,
        nickName: String,
        gender: Gender,
        job: Job,
        purposes: List<Purpose>,
        interests: List<Interest>,
        termsMap: Map<String, Boolean>,
        loginType: LoginType
    ): EmptyResult<SignUpError>

    // 카카오로 로그인 하기
    suspend fun loginWithKakao(
        token: String
    ): AppResult<LoginResult, DataError>


    //구글로 로그인 하기
    suspend fun loginWithGoogle(
        token: String
    ): AppResult<LoginResult, DataError>

    // 비밀번호 재설정 링크 전송
    suspend fun sendPasswordResetEmail(
        email: String
    ): EmptyResult<PasswordResetError>


}