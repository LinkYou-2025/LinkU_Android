package com.linku.login.domain.usecase

import com.linku.core.domain.model.auth.LoginType
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.repository.UserRepository
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.getOrElse
import javax.inject.Inject

/**
 * 탈퇴 유예기간 계정의 복구 API가 성공한 뒤의 처리 결과입니다.
 */
sealed interface RecoverAccountOutcome {

    /** 복구에 성공해 정식 세션이 저장되었습니다. */
    data object Recovered : RecoverAccountOutcome

    /** 복구 API는 성공했지만, 그 사이 복구 모달이 닫혀 이어서 처리할 로그인 정보가 없어 아무것도 저장하지 않았습니다. */
    data object Ignored : RecoverAccountOutcome
}

/**
 * 탈퇴 유예기간 계정을 복구하고, 성공하면 정식 세션으로 저장하는 UseCase입니다.
 *
 * 로그인 응답으로 이미 저장된 복구 전용 토큰으로 `users/recover`를 호출합니다. 복구가 확정된 시점에만 복구
 * API가 새로 내려준 정식 토큰을 저장합니다.
 *
 * @property userRepository 복구 API를 호출하는 레포지토리
 * @property authPreference 인증 토큰을 저장하고 정리하는 저장소
 */
class RecoverAccountUseCase @Inject constructor(
    private val userRepository: UserRepository,
    private val authPreference: AuthPreference,
) {

    /**
     * 계정 복구를 수행합니다.
     *
     * 복구 응답이 도착한 뒤에 [consumePendingUserId]를 호출해 이어서 처리할 사용자 ID를 가져옵니다. 응답을
     * 기다리는 동안 복구 모달이 닫힌 경우를 구분하기 위해서입니다.
     *
     * @param loginType 정식 세션으로 저장할 로그인 수단. 이메일 로그인이 기본값입니다.
     * @param consumePendingUserId 이어서 처리할 로그인 응답의 사용자 ID를 꺼내고 보류 상태를 해제하는 함수.
     * 없으면 `null`을 돌려줍니다.
     * @return 복구 결과를 나타내는 [RecoverAccountOutcome]. 복구하지 못했으면 임시 저장된 토큰을 정리하고 실패를 반환
     */
    suspend operator fun invoke(
        loginType: LoginType = LoginType.EMAIL,
        consumePendingUserId: () -> Long?,
    ): AppResult<RecoverAccountOutcome, DataError> {
        val recoverResult = userRepository.recoverUser()
        val pendingUserId = consumePendingUserId()

        val recovered = recoverResult.getOrElse { error ->
            // 복구 실패 시 계정은 여전히 비활성 상태이므로 임시 저장된 토큰을 정리함.
            authPreference.clear()
            return AppResult.Failure(error)
        }
        if (pendingUserId == null) return AppResult.Success(RecoverAccountOutcome.Ignored)

        // 복구가 확정된 시점에만 정식 세션(LOGGED_IN=true)으로 저장함.
        // recover API가 새로 내려준 정식 토큰을 씀 (로그인 때 받은 복구 전용 토큰이 아님).
        authPreference.saveLoginSession(
            accessToken = recovered.accessToken,
            refreshToken = recovered.refreshToken,
            userId = pendingUserId,
            loginType = loginType
        )
        return AppResult.Success(RecoverAccountOutcome.Recovered)
    }
}
