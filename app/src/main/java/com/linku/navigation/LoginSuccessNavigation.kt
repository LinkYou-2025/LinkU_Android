package com.linku.navigation

import androidx.navigation.NavHostController
import com.linku.MainAction
import com.linku.MainViewModel
import com.linku.core.domain.model.alarm.AlarmType
import com.linku.core.navigation.LinkuRoute
import com.linku.file.presentation.deeplink.InvitationRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * 로그인에 성공한 뒤 처음 보일 화면을 엽니다.
 *
 * 보류한 초대가 있으면 초대 화면을 다시 열어 처리하고, 없으면 보류한 푸시 알림의 대상, 그것도 없으면 홈을
 * 엽니다. 로그인 모듈은 다른 모듈의 상태를 알 수 없으므로 앱 모듈이 이 흐름을 이어받습니다.
 *
 * @param scope 이동을 실행할 로그인 목적지의 [CoroutineScope]
 * @param navigator 화면 전환에 사용할 내비게이션 컨트롤러
 * @param viewModel 인증 상태와 보류한 초대, 알림을 제공하는 [MainViewModel]
 * @param navigateByNotification 보류한 푸시 알림의 대상으로 이동하는 함수
 */
internal fun handleLoginSuccess(
    scope: CoroutineScope,
    navigator: NavHostController,
    viewModel: MainViewModel,
    navigateByNotification: (type: AlarmType, targetId: Long) -> Unit,
) {
    viewModel.onAction(MainAction.OnAuthenticated)

    scope.launch {
        // 캐시된 닉네임을 먼저 반영한 뒤 이동해야 스켈레톤이 잠깐 보였다가
        // 닉네임으로 바뀌는 깜빡임이 없음
        viewModel.awaitCachedNickname()

        val pendingInvitation = viewModel.consumePendingInvitation()
        if (pendingInvitation != null) {
            navigator.navigate(InvitationRoute.create(pendingInvitation)) {
                popUpTo(LinkuRoute.LOGIN) { inclusive = true }
            }
            return@launch
        }

        navigator.navigate(LinkuRoute.HOME) {
            popUpTo(LinkuRoute.LOGIN) { inclusive = true }
            launchSingleTop = true
        }
        viewModel.consumePendingNotification()?.let { notification ->
            navigateByNotification(notification.type, notification.targetId)
        }
    }
}
