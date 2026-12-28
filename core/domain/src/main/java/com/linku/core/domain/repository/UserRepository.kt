package com.linku.core.domain.repository

import com.linku.core.domain.model.auth.NicknameError
import com.linku.core.domain.model.auth.RecoverResult
import com.linku.core.domain.model.user.UserInfo
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.EmptyResult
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

    /** 회원 탈퇴. 서버 요청과 기기의 세션 정리를 모두 마쳤을 때만 성공 */
    suspend fun deleteUser(reason: String): EmptyResult<DataError>

    // 회원 탈퇴 복구 (탈퇴 유예기간 14일 이내 재로그인 시). 새 토큰까지 저장했을 때만 성공.
    suspend fun recoverUser(): AppResult<RecoverResult, DataError>
//
//    // 닉네임 전용 메서드 추가
//    suspend fun getNickname(userId: Long): String?

    // 마이페이지 조회
    suspend fun getUserInfo(userId: Long): AppResult<UserInfo, DataError.Network>

    // 마이페이지 계정 수정. 성공하면 nickname을 바로 바꾸고 cachedUserInfo를 다시 조회함
    suspend fun updateUserInfo(
        nickname: String,
        jobId: Long,
        purposes: List<String>,
        interests: List<String>
    ): EmptyResult<NicknameError>

    // 로그아웃. 성공(서버 호출 + 로컬 세션 정리)했을 때만 Success. 서버에서 이미 끝난 세션이면 기기만 정리함.
    suspend fun logout(): EmptyResult<DataError>

    // 닉네임만 호출. 서버에서 받지 못하면 기기에 저장된 닉네임을 대신 반환함.
    suspend fun getNickname(): AppResult<String, DataError.Network>

    suspend fun updateMarketingTerms(): EmptyResult<DataError.Network>

    suspend fun checkMarketingTermsAgreed(): AppResult<Boolean, DataError.Network>

}