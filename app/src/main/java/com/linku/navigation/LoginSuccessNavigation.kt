package com.linku.navigation

import com.linku.MainAction
import com.linku.MainViewModel
import com.linku.core.navigation.key.InvitationKey

/**
 * 로그인을 확인한 뒤 처음 보일 화면을 엽니다. 로그인과 자동 로그인이 함께 씁니다.
 *
 * 홈을 채운 다음, 보류한 초대가 있으면 초대 화면을 다시 열어 처리하고 없으면 보류한 푸시 알림의 대상을 엽니다.
 * 로그인 모듈은 다른 모듈의 상태를 알 수 없으므로 앱 모듈이 이 흐름을 이어받습니다.
 *
 * @param appState 화면을 이동할 [AppState]
 * @param viewModel 인증 상태와 보류한 초대, 알림을 제공하는 [MainViewModel]
 */
internal suspend fun openMainAfterLogin(appState: AppState, viewModel: MainViewModel) {
    viewModel.onAction(MainAction.OnAuthenticated)
    // 캐시된 닉네임을 먼저 반영한 뒤 이동해야 스켈레톤이 잠깐 보였다가
    // 닉네임으로 바뀌는 깜빡임이 없음
    viewModel.awaitCachedNickname()

    // 닉네임을 기다리는 사이에 열린 초대는 홈을 열면서 닫히므로 이어서 처리할 토큰을 먼저 읽음
    val openedInvitation = (appState.navigation.currentKey as? InvitationKey)?.token?.ifBlank { null }
    val postponedInvitation = viewModel.consumePendingInvitation()

    appState.navigator.enterMain()

    val invitation = openedInvitation ?: postponedInvitation
    if (invitation != null) {
        appState.navigator.openInvitation(invitation)
    } else {
        openPendingNotification(appState, viewModel)
    }
}

/**
 * 로그인을 확인하기 전에 누른 알림이 있으면 그 대상을 엽니다.
 *
 * @param appState 화면을 이동할 [AppState]
 * @param viewModel 보류한 알림을 제공하는 [MainViewModel]
 */
internal fun openPendingNotification(appState: AppState, viewModel: MainViewModel) {
    viewModel.consumePendingNotification()?.let { notification ->
        appState.navigator.openNotificationTarget(notification.type, notification.targetId)
    }
}
