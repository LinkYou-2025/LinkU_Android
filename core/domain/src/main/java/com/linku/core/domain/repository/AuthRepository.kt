package com.linku.core.domain.repository


import com.linku.core.domain.model.LoginResult
import com.linku.core.domain.model.TokenReissueResult
import com.linku.core.domain.model.auth.Gender
import com.linku.core.domain.model.auth.Interest
import com.linku.core.domain.model.auth.Job
import com.linku.core.domain.model.auth.LoginType
import com.linku.core.domain.model.auth.Purpose
import com.linku.core.domain.model.auth.SignUpEmailResult
import com.linku.core.domain.model.auth.UserSession
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val sessionState: Flow<UserSession>
    //레포지토리가 세션 상태 플로우 제공하도록 수정함.

    suspend fun checkNickname(nickname: String): Result<Unit>

    suspend fun login(
        email: String,
        password: String,
        deviceId: String,
        deviceType: String,
    ): Result<LoginResult>
    suspend fun signUpWithEmail(
        nickname: String,
        email: String,
        password: String,
        gender: Gender,
        jobId: Int,
        purposeList: List<Purpose>,
        interestList: List<Interest>,
        termsMap: Map<String, Boolean>
    ): Result<SignUpEmailResult>

    suspend fun sendEmailCode(email: String): Result<Unit>
    suspend fun verifyEmailCode(email: String, code: String): Result<Unit>

    suspend fun reissue(refreshToken: String): Result<TokenReissueResult>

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
    ): Result<Boolean>

    // 카카오로 로그인 하기
    suspend fun loginWithKakao(
        token: String
    ): Result<LoginResult>


    //구글로 로그인 하기
    suspend fun loginWithGoogle(
        token: String
    ): Result<LoginResult>

    // 비밀번호 재설정 링크 전송
    suspend fun sendPasswordResetEmail(
        email: String
    ): Result<Unit>


}