package com.linku.core.domain.repository

import com.linku.core.domain.model.UserInfo
import com.linku.core.domain.model.auth.RecoverResult
import kotlinx.coroutines.flow.StateFlow


interface UserRepository {

    // 가장 최근에 성공한 getUserInfo() 응답을 담아두는 인메모리 캐시.
    // 로그인 직후 미리 채워두면 마이페이지 진입 시 API 응답을 기다리지 않고 헤더를 바로 그릴 수 있음.
    val cachedUserInfo: StateFlow<UserInfo?>

    /**
     * 화면에 보일 닉네임. 기기에 저장된 값, 조회 결과, 수정 결과를 차례로 반영하며 세션이 끝나면 비웁니다.
     *
     * 아직 알 수 없으면 `null`, 조회에 실패해 알 수 없으면 빈 문자열입니다.
     */
    val nickname: StateFlow<String?>

    /** 기기에 저장된 닉네임이 있으면 서버 응답을 기다리지 않고 [nickname]에 먼저 반영합니다. */
    suspend fun loadSavedNickname()

    suspend fun deleteUser(reason: String): Result<Unit>

    // 회원 탈퇴 복구 (탈퇴 유예기간 14일 이내 재로그인 시). 성공(서버 호출 성공)했을 때만 true.
    suspend fun recoverUser(): Result<RecoverResult>
//
//    // 닉네임 전용 메서드 추가
//    suspend fun getNickname(userId: Long): String?

    // 마이페이지 조회
    suspend fun getUserInfo(userId: Long): Result<UserInfo>

    // 마이페이지 계정 수정. 성공하면 nickname을 바로 바꾸고 cachedUserInfo를 다시 조회함
    suspend fun updateUserInfo(
        nickname: String,
        jobId: Long,
        purposes: List<String>,
        interests: List<String>
    ): Result<Unit>

    // 로그아웃. 성공(서버 호출 + 로컬 세션 정리)했을 때만 Success.
    suspend fun logout(): Result<Unit>

    // 닉네임만 호출
    suspend fun getNickname(): Result<String>

    suspend fun updateMarketingTerms(): Result<Unit>

    suspend fun checkMarketingTermsAgreed(): Result<Boolean>

}