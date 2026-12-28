package com.linku.mypage.domain.usecase

import com.linku.core.domain.coroutine.ApplicationScope
import com.linku.core.domain.repository.AlarmRepository
import com.linku.core.domain.repository.UserRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import javax.inject.Inject

/**
 * 로그아웃 처리를 담당하는 UseCase입니다.
 *
 * 이 UseCase는 다음 과정을 수행합니다:
 * 1. 현재 기기의 FCM 토큰을 조회하여 서버에서 삭제합니다. (실패하더라도 로그아웃 프로세스는 계속 진행됩니다.)
 * 2. 서버에 로그아웃 요청을 보내고, 로컬에 저장된 사용자 세션 및 인증 정보를 초기화합니다.
 *
 * 요청한 화면이 사라져도 서버와 기기의 상태가 어긋나지 않도록 앱 전역 스코프에서 끝까지 처리하고, 호출한 쪽은
 * 결과만 기다립니다.
 *
 * @property userRepository 사용자 정보 및 세션 관리를 위한 레포지토리
 * @property alarmRepository 알림 및 FCM 토큰 관리를 위한 레포지토리
 * @property applicationScope 로그아웃을 끝까지 실행할 앱 전역 스코프
 */
class LogoutUseCase @Inject constructor(
    private val userRepository: UserRepository,
    private val alarmRepository: AlarmRepository,
    @param:ApplicationScope private val applicationScope: CoroutineScope,
) {
    /** @return 로그아웃을 마쳤으면 성공. 서버 요청이 실패하면 로그인 상태를 유지하고 실패를 반환 */
    suspend operator fun invoke(): Result<Unit> = applicationScope.async { logout() }.await()

    private suspend fun logout(): Result<Unit> = runCatching {
        // FCM 토큰 조회 후 서버에서 삭제 (실패해도 로그아웃은 계속 진행)
        val token = alarmRepository.getFCMTokenFromFCM()
            .getOrNull()

        if (token != null) {
            alarmRepository.deleteFcmToken(token)
        }

        // 로그아웃 API 호출 + 로컬 세션 정리
        userRepository.logout()
            .getOrThrow()

    }.onFailure {
        // 취소는 실패가 아니므로 Result로 감싸지 않고 그대로 전파
        if (it is CancellationException) throw it
    }
}
